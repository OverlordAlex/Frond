package com.itsabugnotafeature.planttracker.data

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.itsabugnotafeature.planttracker.data.dao.AiDiagnosisLogDao
import com.itsabugnotafeature.planttracker.data.dao.AuditLogDao
import com.itsabugnotafeature.planttracker.data.dao.FertilizerDao
import com.itsabugnotafeature.planttracker.data.dao.MeasurementDao
import com.itsabugnotafeature.planttracker.data.dao.OccupantDao
import com.itsabugnotafeature.planttracker.data.dao.PlantDao
import com.itsabugnotafeature.planttracker.data.dao.SpeciesDao
import com.itsabugnotafeature.planttracker.data.dao.WateringEventDao
import com.itsabugnotafeature.planttracker.data.entity.AiDiagnosisLog
import com.itsabugnotafeature.planttracker.data.entity.AuditLog
import com.itsabugnotafeature.planttracker.data.entity.Fertilizer
import com.itsabugnotafeature.planttracker.data.entity.Location
import com.itsabugnotafeature.planttracker.data.entity.Measurement
import com.itsabugnotafeature.planttracker.data.entity.OccupantEvent
import com.itsabugnotafeature.planttracker.data.entity.Plant
import com.itsabugnotafeature.planttracker.data.entity.PlantOccupant
import com.itsabugnotafeature.planttracker.data.entity.PlantPhoto
import com.itsabugnotafeature.planttracker.data.entity.Species
import com.itsabugnotafeature.planttracker.data.entity.WateringEvent

@Database(
    entities = [
        Species::class,
        Plant::class,
        PlantPhoto::class,
        Measurement::class,
        AuditLog::class,
        Location::class,
        WateringEvent::class,
        AiDiagnosisLog::class,
        PlantOccupant::class,
        OccupantEvent::class,
        Fertilizer::class
    ],
    version = 14,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class PlantDatabase : RoomDatabase() {
    abstract fun speciesDao(): SpeciesDao
    abstract fun plantDao(): PlantDao
    abstract fun measurementDao(): MeasurementDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun wateringEventDao(): WateringEventDao
    abstract fun aiDiagnosisLogDao(): AiDiagnosisLogDao
    abstract fun occupantDao(): OccupantDao
    abstract fun fertilizerDao(): FertilizerDao

    companion object {
        @Volatile
        private var INSTANCE: PlantDatabase? = null

        private const val DB_NAME = "plant_tracker.db"

        private fun titleCase(input: String): String =
            input.trim().split("\\s+".toRegex()).joinToString(" ") { word ->
                word.lowercase().replaceFirstChar { it.titlecase() }
            }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val updates = mutableListOf<Pair<Long, String>>()
                db.query("SELECT id, soilType FROM plants WHERE soilType IS NOT NULL").use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val raw = cursor.getString(1) ?: continue
                        val normalized = titleCase(raw)
                        if (normalized != raw) updates.add(id to normalized)
                    }
                }
                updates.forEach { (id, normalized) ->
                    db.execSQL("UPDATE plants SET soilType = ? WHERE id = ?", arrayOf<Any>(normalized, id))
                }

                val potUpdates = mutableListOf<Pair<Long, String>>()
                db.query("SELECT id, outerPotDescription FROM plants WHERE outerPotDescription IS NOT NULL").use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val raw = cursor.getString(1) ?: continue
                        val normalized = titleCase(raw)
                        if (normalized != raw) potUpdates.add(id to normalized)
                    }
                }
                potUpdates.forEach { (id, normalized) ->
                    db.execSQL("UPDATE plants SET outerPotDescription = ? WHERE id = ?", arrayOf<Any>(normalized, id))
                }
                Log.i("PlantDatabase", "Migration 1→2: normalized ${updates.size} soil types, ${potUpdates.size} outer pots")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE plants ADD COLUMN potGroupId TEXT DEFAULT NULL")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE species ADD COLUMN careAliasName TEXT DEFAULT NULL")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Create plant_occupants table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS plant_occupants (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        plantId INTEGER NOT NULL,
                        speciesId INTEGER NOT NULL,
                        acquiredAt INTEGER,
                        archivedAt INTEGER,
                        archiveReason TEXT,
                        archiveCause TEXT,
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY (plantId) REFERENCES plants(id) ON DELETE CASCADE,
                        FOREIGN KEY (speciesId) REFERENCES species(id) ON DELETE CASCADE
                    )
                """)
                db.execSQL("CREATE INDEX IF NOT EXISTS index_plant_occupants_plantId ON plant_occupants(plantId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_plant_occupants_speciesId ON plant_occupants(speciesId)")

                // 2. Populate: one occupant per existing plant
                db.execSQL("""
                    INSERT INTO plant_occupants (plantId, speciesId, acquiredAt, archivedAt, archiveReason, archiveCause, createdAt)
                    SELECT id, speciesId, acquiredAt, archivedAt, archiveReason, archiveCause, createdAt FROM plants
                """)

                // 3. Create occupant_events table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS occupant_events (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        occupantId INTEGER NOT NULL,
                        type TEXT NOT NULL,
                        timestamp INTEGER NOT NULL DEFAULT 0,
                        value REAL,
                        notes TEXT,
                        FOREIGN KEY (occupantId) REFERENCES plant_occupants(id) ON DELETE CASCADE
                    )
                """)
                db.execSQL("CREATE INDEX IF NOT EXISTS index_occupant_events_occupantId ON occupant_events(occupantId)")

                // 4. Migrate height data from measurements to occupant_events
                db.execSQL("""
                    INSERT INTO occupant_events (occupantId, type, timestamp, value)
                    SELECT po.id, 'HEIGHT', m.measuredAt, m.height
                    FROM measurements m
                    JOIN plant_occupants po ON po.plantId = m.plantId
                    WHERE m.height IS NOT NULL
                """)

                // 5. Migrate flowering events from watering_events to occupant_events
                db.execSQL("""
                    INSERT INTO occupant_events (occupantId, type, timestamp)
                    SELECT po.id, we.type, we.timestamp
                    FROM watering_events we
                    JOIN plant_occupants po ON po.plantId = we.plantId
                    WHERE we.type IN ('BUD_APPEARED', 'BLOOMED', 'FLOWER_ENDED')
                """)

                // 6. Delete old flowering events from watering_events
                db.execSQL("DELETE FROM watering_events WHERE type IN ('BUD_APPEARED', 'BLOOMED', 'FLOWER_ENDED')")

                // 7. Add occupantId to plant_photos
                db.execSQL("ALTER TABLE plant_photos ADD COLUMN occupantId INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_plant_photos_occupantId ON plant_photos(occupantId)")

                // 8. Populate photo occupantIds from the sole occupant per plant
                db.execSQL("""
                    UPDATE plant_photos SET occupantId = (
                        SELECT po.id FROM plant_occupants po
                        WHERE po.plantId = plant_photos.plantId
                        LIMIT 1
                    )
                """)

                // 9. Add potName column and copy from potGroupId
                db.execSQL("ALTER TABLE plants ADD COLUMN potName TEXT DEFAULT NULL")
                db.execSQL("UPDATE plants SET potName = potGroupId WHERE potGroupId IS NOT NULL")

                val occupantCount = db.query("SELECT COUNT(*) FROM plant_occupants").use { c ->
                    c.moveToFirst(); c.getInt(0)
                }
                val eventCount = db.query("SELECT COUNT(*) FROM occupant_events").use { c ->
                    c.moveToFirst(); c.getInt(0)
                }
                Log.i("PlantDatabase", "Migration 4→5: created $occupantCount occupants, $eventCount occupant events")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE measurements DROP COLUMN height")
                Log.i("PlantDatabase", "Migration 5→6: dropped height column from measurements")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE locations ADD COLUMN sunExposure TEXT DEFAULT NULL")
                Log.i("PlantDatabase", "Migration 6→7: added sunExposure column to locations")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE locations ADD COLUMN windowDirection TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE locations ADD COLUMN lastRoomMeasuredAt INTEGER DEFAULT NULL")
                Log.i("PlantDatabase", "Migration 7→8: added windowDirection and lastRoomMeasuredAt to locations")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS fertilizers (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        nitrogen REAL NOT NULL,
                        phosphorus REAL NOT NULL,
                        potassium REAL NOT NULL,
                        extras TEXT,
                        isDefault INTEGER NOT NULL DEFAULT 0,
                        isArchived INTEGER NOT NULL DEFAULT 0
                    )
                """)
                db.execSQL("ALTER TABLE watering_events ADD COLUMN fertilizerId INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_watering_events_fertilizerId ON watering_events(fertilizerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_watering_events_type ON watering_events(type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_locations_room ON locations(room)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_measurements_measuredAt ON measurements(measuredAt)")
                Log.i("PlantDatabase", "Migration 8→9: added fertilizers table, watering_events.fertilizerId, and new indexes")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE plants ADD COLUMN placement TEXT DEFAULT NULL")
                Log.i("PlantDatabase", "Migration 9→10: added placement column to plants")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE species ADD COLUMN petToxicAnimals TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE species ADD COLUMN toxicitySeverity TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE species ADD COLUMN toxicitySymptoms TEXT DEFAULT NULL")
                Log.i("PlantDatabase", "Migration 10→11: added pet toxicity columns to species")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE measurements ADD COLUMN isRawLightReading INTEGER NOT NULL DEFAULT 0")
                Log.i("PlantDatabase", "Migration 11→12: added isRawLightReading to measurements")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS leaf_measurements (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        photoId INTEGER NOT NULL,
                        measuredAt INTEGER NOT NULL,
                        areaPx REAL,
                        areaMm2 REAL,
                        perimeterPx REAL,
                        perimeterMm REAL,
                        meanHue REAL,
                        meanSaturation REAL,
                        meanValue REAL,
                        hueStdDev REAL,
                        greenRatio REAL,
                        yellowRatio REAL,
                        brownRatio REAL,
                        healthScore REAL,
                        referenceObjectUsed TEXT,
                        scaleFactorMmPerPx REAL,
                        userLabeledAreaMm2 REAL,
                        userNotes TEXT,
                        FOREIGN KEY (photoId) REFERENCES plant_photos(id) ON DELETE CASCADE
                    )
                """)
                db.execSQL("CREATE INDEX IF NOT EXISTS index_leaf_measurements_photoId ON leaf_measurements(photoId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_leaf_measurements_measuredAt ON leaf_measurements(measuredAt)")
                Log.i("PlantDatabase", "Migration 12→13: created leaf_measurements table")
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS leaf_measurements")
                Log.i("PlantDatabase", "Migration 13→14: dropped leaf_measurements table")
            }
        }

        fun getInstance(context: Context): PlantDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    PlantDatabase::class.java,
                    DB_NAME
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14)
                .build().also { INSTANCE = it }
            }
        }

        fun resetInstance() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }

        fun closeAndDestroy(context: Context) {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
            val dbFile = context.getDatabasePath(DB_NAME)
            dbFile.delete()
            java.io.File(dbFile.path + "-shm").delete()
            java.io.File(dbFile.path + "-wal").delete()
        }
    }
}
