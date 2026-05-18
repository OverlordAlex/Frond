package com.itsabugnotafeature.planttracker.data

import android.util.Log
import androidx.room.TypeConverter
import org.json.JSONObject

class Converters {
    @TypeConverter
    fun fromLocalNames(map: Map<String, String>?): String? {
        if (map == null) return null
        return try {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            obj.toString()
        } catch (e: Exception) {
            Log.e("Converters", "Failed to serialize local names", e)
            null
        }
    }

    @TypeConverter
    fun toLocalNames(json: String?): Map<String, String>? {
        if (json == null) return null
        return try {
            val obj = JSONObject(json)
            obj.keys().asSequence().associateWith { obj.getString(it) }
        } catch (e: Exception) {
            Log.e("Converters", "Failed to deserialize local names: $json", e)
            emptyMap()
        }
    }

    @TypeConverter
    fun fromFloatMap(map: Map<String, Float>?): String? {
        if (map == null) return null
        return try {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v.toDouble()) }
            obj.toString()
        } catch (e: Exception) {
            Log.e("Converters", "Failed to serialize float map", e)
            null
        }
    }

    @TypeConverter
    fun toFloatMap(json: String?): Map<String, Float>? {
        if (json == null) return null
        return try {
            val obj = JSONObject(json)
            obj.keys().asSequence().associateWith { obj.getDouble(it).toFloat() }
        } catch (e: Exception) {
            Log.e("Converters", "Failed to deserialize float map: $json", e)
            emptyMap()
        }
    }
}
