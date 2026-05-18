package com.itsabugnotafeature.planttracker.ui.healthcheck

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.ai.DiagnosisResult
import com.itsabugnotafeature.planttracker.ai.GeminiNanoHelper
import com.itsabugnotafeature.planttracker.ai.NanoAvailability
import com.itsabugnotafeature.planttracker.ai.PlantDiagnosisService
import com.itsabugnotafeature.planttracker.data.entity.AiDiagnosisLog
import com.itsabugnotafeature.planttracker.data.entity.PlantWithPhotos
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DiagnosisState {
    IDLE,
    CHECKING_MODEL,
    DOWNLOADING_MODEL,
    RUNNING_PASS1,
    RUNNING_PASS2,
    DONE,
    ERROR,
    MODEL_UNAVAILABLE
}

private const val TAG = "HealthCheck"

class HealthCheckViewModel(
    application: Application,
    private val repository: PlantRepository,
    private val plantId: Long
) : AndroidViewModel(application) {

    var diagnosisState by mutableStateOf(DiagnosisState.IDLE)
        private set

    var result by mutableStateOf<DiagnosisResult?>(null)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var capturedPhoto by mutableStateOf<Bitmap?>(null)

    val plantWithPhotos: StateFlow<PlantWithPhotos?> = repository.getPlantWithPhotos(plantId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun checkModelAvailability() {
        viewModelScope.launch {
            diagnosisState = DiagnosisState.CHECKING_MODEL
            val availability = GeminiNanoHelper.checkAvailability()
            Log.d(TAG, "Gemini Nano availability: $availability")
            when (availability) {
                NanoAvailability.AVAILABLE -> diagnosisState = DiagnosisState.IDLE
                NanoAvailability.DOWNLOADABLE -> {
                    diagnosisState = DiagnosisState.DOWNLOADING_MODEL
                    val downloaded = GeminiNanoHelper.downloadIfNeeded()
                    Log.d(TAG, "Model download result: $downloaded")
                    diagnosisState = if (downloaded) DiagnosisState.IDLE
                    else DiagnosisState.MODEL_UNAVAILABLE
                }
                NanoAvailability.DOWNLOADING -> diagnosisState = DiagnosisState.DOWNLOADING_MODEL
                NanoAvailability.UNAVAILABLE -> diagnosisState = DiagnosisState.MODEL_UNAVAILABLE
            }
        }
    }

    fun runDiagnosis() {
        val pw = plantWithPhotos.value ?: return
        viewModelScope.launch {
            try {
                diagnosisState = DiagnosisState.RUNNING_PASS1

                val sevenDaysAgo = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000L
                val recentMeasurements = repository.getRecentMeasurements(plantId, sevenDaysAgo)
                val recentWateringEvents = repository.getRecentWateringEvents(plantId, sevenDaysAgo)
                val nextWatering = repository.getNextWateringEstimate(plantId)
                val locations = repository.getLocations().first()
                val locationName = locations.find { it.id == pw.plant.locationId }?.displayName

                val pass1Prompt = PlantDiagnosisService.buildPass1Prompt(
                    pw, recentMeasurements, recentWateringEvents, nextWatering, locationName
                )
                Log.d(TAG, "Pass 1 prompt length: ${pass1Prompt.length} chars")
                val summary = GeminiNanoHelper.generateText(pass1Prompt)
                if (summary == null) {
                    Log.e(TAG, "Pass 1 (summarize) returned null")
                    diagnosisState = DiagnosisState.ERROR
                    errorMessage = "Failed to summarize plant data. The model may need more time to initialize."
                    return@launch
                }
                Log.d(TAG, "Pass 1 summary: ${summary.take(200)}...")

                diagnosisState = DiagnosisState.RUNNING_PASS2

                val photo = capturedPhoto
                val pass2Prompt = PlantDiagnosisService.buildPass2Prompt(
                    pw.species, summary, photo != null
                )
                Log.d(TAG, "Pass 2 prompt length: ${pass2Prompt.length} chars, hasImage=${photo != null}")
                val diagnosis = if (photo != null) {
                    GeminiNanoHelper.generateWithImage(pass2Prompt, photo)
                } else {
                    GeminiNanoHelper.generateText(pass2Prompt)
                }

                if (diagnosis == null) {
                    Log.e(TAG, "Pass 2 (diagnose) returned null")
                    diagnosisState = DiagnosisState.ERROR
                    errorMessage = "Failed to generate diagnosis."
                    return@launch
                }
                Log.d(TAG, "Pass 2 diagnosis: ${diagnosis.take(200)}...")

                val diagnosisResult = DiagnosisResult(
                    summary = summary,
                    diagnosis = diagnosis,
                    pass2Prompt = pass2Prompt,
                    hadImage = photo != null
                )

                repository.insertDiagnosisLog(
                    AiDiagnosisLog(
                        plantId = plantId,
                        prompt = pass2Prompt,
                        response = diagnosis,
                        hadImage = photo != null
                    )
                )

                result = diagnosisResult
                diagnosisState = DiagnosisState.DONE
            } catch (e: Exception) {
                Log.e(TAG, "Diagnosis pipeline failed", e)
                diagnosisState = DiagnosisState.ERROR
                errorMessage = e.message ?: "Unexpected error during diagnosis."
            }
        }
    }

    fun clearPhoto() {
        capturedPhoto?.recycle()
        capturedPhoto = null
    }

    fun reset() {
        diagnosisState = DiagnosisState.IDLE
        result = null
        errorMessage = null
        clearPhoto()
    }

    private fun loadBitmapWithRotation(filePath: String): Bitmap? {
        val bitmap = BitmapFactory.decodeFile(filePath) ?: return null
        return try {
            val exif = ExifInterface(filePath)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )
            val rotation = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (rotation == 0f) return bitmap
            val matrix = Matrix().apply { postRotate(rotation) }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) bitmap.recycle()
            rotated
        } catch (e: Exception) {
            Log.e(TAG, "Failed to apply EXIF rotation for $filePath", e)
            bitmap
        }
    }

    companion object {
        fun factory(application: Application, repository: PlantRepository, plantId: Long) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HealthCheckViewModel(application, repository, plantId) as T
                }
            }
    }
}
