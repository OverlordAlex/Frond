package com.itsabugnotafeature.planttracker.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.ImagePart
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest

private const val TAG = "GeminiNanoHelper"

enum class NanoAvailability {
    AVAILABLE,
    DOWNLOADABLE,
    DOWNLOADING,
    UNAVAILABLE
}

object GeminiNanoHelper {

    private var model: GenerativeModel? = null

    private fun getOrCreateModel(): GenerativeModel {
        return model ?: Generation.getClient().also { model = it }
    }

    suspend fun checkAvailability(): NanoAvailability {
        return try {
            val m = getOrCreateModel()
            when (m.checkStatus()) {
                FeatureStatus.AVAILABLE -> NanoAvailability.AVAILABLE
                FeatureStatus.DOWNLOADABLE -> NanoAvailability.DOWNLOADABLE
                FeatureStatus.DOWNLOADING -> NanoAvailability.DOWNLOADING
                else -> NanoAvailability.UNAVAILABLE
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check Nano availability", e)
            NanoAvailability.UNAVAILABLE
        }
    }

    suspend fun downloadIfNeeded(): Boolean {
        return try {
            val m = getOrCreateModel()
            val status = m.checkStatus()
            if (status == FeatureStatus.AVAILABLE) return true
            if (status == FeatureStatus.DOWNLOADABLE) {
                m.download().collect { downloadStatus ->
                    when (downloadStatus) {
                        is DownloadStatus.DownloadStarted ->
                            Log.d(TAG, "Starting Gemini Nano download")
                        is DownloadStatus.DownloadProgress ->
                            Log.d(TAG, "Nano download: ${downloadStatus.totalBytesDownloaded} bytes")
                        DownloadStatus.DownloadCompleted ->
                            Log.d(TAG, "Gemini Nano download complete")
                        is DownloadStatus.DownloadFailed ->
                            Log.e(TAG, "Nano download failed", downloadStatus.e)
                    }
                }
                return m.checkStatus() == FeatureStatus.AVAILABLE
            }
            false
        } catch (e: Exception) {
            Log.e(TAG, "Download failed", e)
            false
        }
    }

    suspend fun ensureAvailable(): Boolean {
        val status = checkAvailability()
        if (status == NanoAvailability.AVAILABLE) return true
        if (status == NanoAvailability.DOWNLOADABLE || status == NanoAvailability.DOWNLOADING) {
            return downloadIfNeeded()
        }
        return false
    }

    suspend fun generateText(prompt: String): String? {
        return try {
            val m = getOrCreateModel()
            val response = m.generateContent(
                generateContentRequest(TextPart(prompt)) {
                    temperature = 0.3f
                    topK = 16
                    maxOutputTokens = 512
                }
            )
            response.candidates?.firstOrNull()?.text
        } catch (e: Exception) {
            Log.e(TAG, "Text generation failed", e)
            null
        }
    }

    suspend fun generateWithImage(prompt: String, image: Bitmap): String? {
        return try {
            val m = getOrCreateModel()
            val response = m.generateContent(
                generateContentRequest(ImagePart(image), TextPart(prompt)) {
                    temperature = 0.3f
                    topK = 16
                    maxOutputTokens = 512
                }
            )
            response.candidates?.firstOrNull()?.text
        } catch (e: Exception) {
            Log.e(TAG, "Multimodal generation failed", e)
            null
        }
    }
}
