package com.itsabugnotafeature.planttracker.data

import androidx.room.TypeConverter
import org.json.JSONObject

class Converters {
    @TypeConverter
    fun fromLocalNames(map: Map<String, String>?): String? {
        if (map == null) return null
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    @TypeConverter
    fun toLocalNames(json: String?): Map<String, String>? {
        if (json == null) return null
        val obj = JSONObject(json)
        return obj.keys().asSequence().associateWith { obj.getString(it) }
    }
}
