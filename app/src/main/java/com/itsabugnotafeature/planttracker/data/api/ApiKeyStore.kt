package com.itsabugnotafeature.planttracker.data.api

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

private const val PREFS_NAME = "plant_tracker_settings"
private const val SECURE_PREFS_NAME = "plant_tracker_secrets"
private const val KEY_PLANTBOOK_API_KEY = "plantbook_api_key"
private const val KEY_PLANTBOOK_CLIENT_ID = "plantbook_client_id"
private const val KEY_PLANTBOOK_CLIENT_SECRET = "plantbook_client_secret"
private const val KEY_TREFLE_API_KEY = "trefle_api_key"
private const val KEY_MAIN_LANGUAGE = "main_language"
private const val KEY_LOCAL_LANGUAGE = "local_language"
private const val KEY_DEBUG_MODE = "debug_mode"
private const val KEY_USER_CITY = "user_city"
private const val KEY_USER_LATITUDE = "user_latitude"
private const val KEY_USER_LONGITUDE = "user_longitude"
private const val KEY_USER_HEMISPHERE = "user_hemisphere"
private const val KEY_SEASON_MODE = "season_mode"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_WINDOW_DIRECTION = "window_direction"
private const val KEY_LIGHT_CALIBRATION = "light_calibration_factor"
private const val KEY_POTD_SEED = "plant_of_day_seed"
private const val KEY_ROOM_ORDER = "room_display_order"
private const val KEY_MIGRATED_TO_SECURE = "migrated_to_secure_v1"

@Suppress("DEPRECATION")
object ApiKeyStore {
    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun securePrefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        val sp = EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        migrateIfNeeded(context, sp)
        return sp
    }

    private fun migrateIfNeeded(context: Context, secure: SharedPreferences) {
        val plain = prefs(context)
        if (plain.getBoolean(KEY_MIGRATED_TO_SECURE, false)) return

        val id = plain.getString(KEY_PLANTBOOK_CLIENT_ID, null)
        val secret = plain.getString(KEY_PLANTBOOK_CLIENT_SECRET, null)
        val trefle = plain.getString(KEY_TREFLE_API_KEY, null)

        val editor = secure.edit()
        id?.let { editor.putString(KEY_PLANTBOOK_CLIENT_ID, it) }
        secret?.let { editor.putString(KEY_PLANTBOOK_CLIENT_SECRET, it) }
        trefle?.let { editor.putString(KEY_TREFLE_API_KEY, it) }
        editor.apply()

        plain.edit()
            .remove(KEY_PLANTBOOK_CLIENT_ID)
            .remove(KEY_PLANTBOOK_CLIENT_SECRET)
            .remove(KEY_TREFLE_API_KEY)
            .putBoolean(KEY_MIGRATED_TO_SECURE, true)
            .apply()

        Log.i("ApiKeyStore", "Migrated API keys to encrypted storage")
    }

    // --- Language settings ---

    fun getMainLanguage(context: Context): String =
        prefs(context).getString(KEY_MAIN_LANGUAGE, "en") ?: "en"

    fun setMainLanguage(context: Context, lang: String) {
        prefs(context).edit().putString(KEY_MAIN_LANGUAGE, lang).apply()
    }

    fun getLocalLanguage(context: Context): String =
        prefs(context).getString(KEY_LOCAL_LANGUAGE, "de") ?: "de"

    fun setLocalLanguage(context: Context, lang: String) {
        prefs(context).edit().putString(KEY_LOCAL_LANGUAGE, lang).apply()
    }

    // --- Debug mode ---

    fun isDebugMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DEBUG_MODE, false)

    fun setDebugMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DEBUG_MODE, enabled).apply()
    }

    // --- API keys (encrypted) ---

    fun getPlantbookApiKey(context: Context): String? {
        return securePrefs(context).getString(KEY_PLANTBOOK_API_KEY, null)?.takeIf { it.isNotBlank() }
    }

    fun getPlantbookApiKeyRaw(context: Context): String =
        securePrefs(context).getString(KEY_PLANTBOOK_API_KEY, "") ?: ""

    fun setPlantbookApiKey(context: Context, apiKey: String) {
        securePrefs(context).edit()
            .putString(KEY_PLANTBOOK_API_KEY, apiKey)
            .remove(KEY_PLANTBOOK_CLIENT_ID)
            .remove(KEY_PLANTBOOK_CLIENT_SECRET)
            .apply()
    }

    fun getTrefleApiKey(context: Context): String? {
        return securePrefs(context).getString(KEY_TREFLE_API_KEY, null)?.takeIf { it.isNotBlank() }
    }

    fun getTrefleApiKeyRaw(context: Context): String =
        securePrefs(context).getString(KEY_TREFLE_API_KEY, "") ?: ""

    fun setTrefleApiKey(context: Context, apiKey: String) {
        securePrefs(context).edit()
            .putString(KEY_TREFLE_API_KEY, apiKey)
            .apply()
    }

    // --- Location settings ---

    fun getUserCity(context: Context): String =
        prefs(context).getString(KEY_USER_CITY, "") ?: ""

    fun setUserCity(context: Context, city: String) {
        prefs(context).edit().putString(KEY_USER_CITY, city).apply()
    }

    fun getUserLatitude(context: Context): Float =
        prefs(context).getFloat(KEY_USER_LATITUDE, Float.NaN)

    fun setUserLatitude(context: Context, lat: Float) {
        prefs(context).edit().putFloat(KEY_USER_LATITUDE, lat).apply()
    }

    fun getUserLongitude(context: Context): Float =
        prefs(context).getFloat(KEY_USER_LONGITUDE, Float.NaN)

    fun setUserLongitude(context: Context, lng: Float) {
        prefs(context).edit().putFloat(KEY_USER_LONGITUDE, lng).apply()
    }

    fun getUserHemisphere(context: Context): String =
        prefs(context).getString(KEY_USER_HEMISPHERE, "north") ?: "north"

    fun setUserHemisphere(context: Context, hemisphere: String) {
        prefs(context).edit().putString(KEY_USER_HEMISPHERE, hemisphere).apply()
    }

    fun isLocationConfigured(context: Context): Boolean =
        prefs(context).getString(KEY_USER_CITY, null) != null

    // --- Appearance settings ---

    fun getSeasonMode(context: Context): String =
        prefs(context).getString(KEY_SEASON_MODE, "auto") ?: "auto"

    fun setSeasonMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_SEASON_MODE, mode).apply()
    }

    fun getThemeMode(context: Context): String =
        prefs(context).getString(KEY_THEME_MODE, "auto") ?: "auto"

    fun setThemeMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode).apply()
    }

    // --- Window direction ---

    fun getWindowDirection(context: Context): String =
        prefs(context).getString(KEY_WINDOW_DIRECTION, "") ?: ""

    fun setWindowDirection(context: Context, direction: String) {
        prefs(context).edit().putString(KEY_WINDOW_DIRECTION, direction).apply()
    }

    // --- Light meter calibration ---

    fun getLightCalibrationFactor(context: Context): Float =
        prefs(context).getFloat(KEY_LIGHT_CALIBRATION, 1.0f)

    fun setLightCalibrationFactor(context: Context, factor: Float) {
        prefs(context).edit().putFloat(KEY_LIGHT_CALIBRATION, factor).apply()
    }

    fun getPlantOfDaySeed(context: Context): Long =
        prefs(context).getLong(KEY_POTD_SEED, 0L)

    fun setPlantOfDaySeed(context: Context, seed: Long) {
        prefs(context).edit().putLong(KEY_POTD_SEED, seed).apply()
    }

    // --- Room display order ---

    fun getRoomOrder(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_ROOM_ORDER, null) ?: return emptyList()
        return raw.split("\u001F").filter { it.isNotEmpty() }
    }

    fun setRoomOrder(context: Context, order: List<String>) {
        prefs(context).edit().putString(KEY_ROOM_ORDER, order.joinToString("\u001F")).apply()
    }

    fun hasAnyKeys(context: Context): Boolean =
        getPlantbookApiKey(context) != null || getTrefleApiKey(context) != null

    fun hasPlantbookKeys(context: Context): Boolean =
        getPlantbookApiKey(context) != null

    fun hasTrefleKey(context: Context): Boolean =
        getTrefleApiKey(context) != null

    fun buildPlantbookClient(context: Context): PlantbookApiClient? =
        getPlantbookApiKey(context)?.let { PlantbookApiClient(it) }

    fun buildTrefleClient(context: Context): TrefleApiClient? =
        getTrefleApiKey(context)?.let { TrefleApiClient(it) }

    fun buildCareDataService(context: Context): CareDataService {
        val plantbook = getPlantbookApiKey(context)?.let { PlantbookApiClient(it) }
        val trefle = getTrefleApiKey(context)?.let { TrefleApiClient(it) }
        return CareDataService(plantbook, trefle)
    }
}
