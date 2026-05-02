package com.itsabugnotafeature.planttracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.itsabugnotafeature.planttracker.data.dao.AuditLogDao
import com.itsabugnotafeature.planttracker.data.dao.MeasurementDao
import com.itsabugnotafeature.planttracker.data.dao.PlantDao
import com.itsabugnotafeature.planttracker.data.entity.AuditLog
import com.itsabugnotafeature.planttracker.data.entity.Location
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.Plant
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto

@Database(
    entities = [Plant::class, PlantPhoto::class, Measurement::class, AuditLog::class, Location::class],
    version = 1,
    exportSchema = false
)
abstract class PlantDatabase : RoomDatabase() {
    abstract fun plantDao(): PlantDao
    abstract fun measurementDao(): MeasurementDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: PlantDatabase? = null

        fun getInstance(context: Context): PlantDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    PlantDatabase::class.java,
                    "plant_tracker.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
