package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Main Room Database providing access to the 'Creations' table.
 */
@Database(entities = [CreationEntity::class], version = 3, exportSchema = false)
abstract class AiForgeDatabase : RoomDatabase() {
    abstract fun creationDao(): CreationDao

    companion object {
        @Volatile
        private var INSTANCE: AiForgeDatabase? = null

        fun getDatabase(context: Context): AiForgeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AiForgeDatabase::class.java,
                    "aiforge_creations.db"
                )
                .fallbackToDestructiveMigration()
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Pre-populate with initial creations
                        CoroutineScope(Dispatchers.IO).launch {
                            val dao = getDatabase(context).creationDao()
                            seedInitialCreations(context, dao)
                        }
                    }
                }).build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun seedInitialCreations(context: Context, dao: CreationDao) {
            val creationsDir = java.io.File(context.filesDir, "creations").apply {
                if (!exists()) mkdirs()
            }
            val initialList = listOf(
                CreationEntity(
                    title = "Neo-Tokyo Rainy Alleys",
                    type = CreationType.IMAGE.name,
                    prompt = "Cyberpunk street with wet asphalt reflections, neon cyan and magenta signs, steam rising from grates, high detailed cinematic shot",
                    parameters = "Aspect: 16:9 | Style: Cyberpunk | Steps: 30",
                    previewColorHex = "#00F0FF",
                    localFilePath = java.io.File(creationsDir, "neo_tokyo_alley.png").absolutePath
                ),
                CreationEntity(
                    title = "Hyper-Glider Mark IV",
                    type = CreationType.MODEL_3D.name,
                    prompt = "Futuristic aerospace recon drone with delta wings and dual ion thrusters, faceted STL topology",
                    parameters = "Format: STL | Mesh: 1,420 Facets | Scale: 1.0",
                    previewColorHex = "#8B5CF6",
                    localFilePath = java.io.File(creationsDir, "drone_x4.stl").absolutePath
                ),
                CreationEntity(
                    title = "Midnight Overdrive",
                    type = CreationType.MUSIC.name,
                    prompt = "Energetic driving synthwave track with analog bass arpeggios, punchy gated reverb drums, and soaring neon lead synth",
                    parameters = "Genre: Synthwave | Mood: Energetic | 128 BPM | 60s",
                    previewColorHex = "#E024C3",
                    localFilePath = java.io.File(creationsDir, "midnight_overdrive.wav").absolutePath
                ),
                CreationEntity(
                    title = "Cybernetic Operator V-7",
                    type = CreationType.AVATAR.name,
                    prompt = "Tactical cyborg operative with glowing optical visor, carbon fiber neck collar, chromatic aberration portrait",
                    parameters = "Style: Cyberpunk | Framing: Headshot | 1024x1024",
                    previewColorHex = "#00F0FF",
                    localFilePath = java.io.File(creationsDir, "avatar_v7.png").absolutePath
                ),
                CreationEntity(
                    title = "Quantum Singularity Warp",
                    type = CreationType.VIDEO.name,
                    prompt = "Orbital station approaching a glowing blue event horizon with graviton distortion waves and light streaks",
                    parameters = "Duration: 15s | Motion: Dynamic | Camera: Orbit",
                    previewColorHex = "#FFB703",
                    localFilePath = java.io.File(creationsDir, "singularity_warp.mp4").absolutePath
                )
            )
            for (item in initialList) {
                dao.insertCreation(item)
            }
        }
    }
}
