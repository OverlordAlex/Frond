package com.itsabugnotafeature.planttracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.itsabugnotafeature.planttracker.data.dao.AuditLogDao
import com.itsabugnotafeature.planttracker.data.dao.MeasurementDao
import com.itsabugnotafeature.planttracker.data.dao.PlantDao
import com.itsabugnotafeature.planttracker.data.dao.SpeciesDao
import com.itsabugnotafeature.planttracker.data.dao.WateringEventDao
import com.itsabugnotafeature.planttracker.data.entity.AuditLog
import com.itsabugnotafeature.planttracker.data.entity.Location
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.Plant
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto
import com.itsabugnotafeature.planttracker.data.entity.Species
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent

@Database(
    entities = [Species::class, Plant::class, PlantPhoto::class, Measurement::class, AuditLog::class, Location::class, WateringEvent::class],
    version = 6,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class PlantDatabase : RoomDatabase() {
    abstract fun speciesDao(): SpeciesDao
    abstract fun plantDao(): PlantDao
    abstract fun measurementDao(): MeasurementDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun wateringEventDao(): WateringEventDao

    companion object {
        @Volatile
        private var INSTANCE: PlantDatabase? = null

        fun getInstance(context: Context): PlantDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    PlantDatabase::class.java,
                    "plant_tracker.db"
                ).fallbackToDestructiveMigration(true)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
