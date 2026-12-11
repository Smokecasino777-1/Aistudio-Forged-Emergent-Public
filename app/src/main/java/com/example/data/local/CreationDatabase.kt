package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Creation::class, SearchHistoryEntity::class, AutoSaveProjectStateEntity::class],
    version = 5,
    exportSchema = false
)
abstract class CreationDatabase : RoomDatabase() {
    abstract fun creationDao(): CreationDao

    companion object {
        @Volatile
        private var INSTANCE: CreationDatabase? = null

        fun getDatabase(context: Context): CreationDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CreationDatabase::class.java,
                    "aiforge_creations_local.db"
                )
                .fallbackToDestructiveMigration()
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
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
            val alleyFile = java.io.File(creationsDir, "neo_tokyo_alley.png")
            val droneFile = java.io.File(creationsDir, "drone_x4.stl")
            val musicFile = java.io.File(creationsDir, "midnight_overdrive.wav")
            val avatarFile = java.io.File(creationsDir, "avatar_v7.png")
            val videoFile = java.io.File(creationsDir, "singularity_warp.mp4")

            val initialList = listOf(
                Creation(
                    title = "Neo-Tokyo Rainy Alleys",
                    type = "IMAGE",
                    prompt = "Cyberpunk street with wet asphalt reflections, neon cyan and magenta signs, steam rising from grates, high detailed cinematic shot",
                    parameters = "Aspect: 16:9 | Style: Cyberpunk | Steps: 30",
                    previewColorHex = "#00F0FF",
                    localFilePath = alleyFile.absolutePath,
                    isSynced = true,
                    cloudId = "cloud_rec_001",
                    lastSyncedAt = System.currentTimeMillis() - 3600000,
                    folderName = "Marketplace Ready"
                ),
                Creation(
                    title = "Hyper-Glider Mark IV",
                    type = "MODEL_3D",
                    prompt = "Futuristic aerospace recon drone with delta wings and dual ion thrusters, faceted STL topology",
                    parameters = "Format: STL | Mesh: 1,420 Facets | Scale: 1.0",
                    previewColorHex = "#8B5CF6",
                    localFilePath = droneFile.absolutePath,
                    isSynced = true,
                    cloudId = "cloud_rec_002",
                    lastSyncedAt = System.currentTimeMillis() - 7200000,
                    folderName = "3D Print Queue"
                ),
                Creation(
                    title = "Midnight Overdrive",
                    type = "MUSIC",
                    prompt = "Energetic driving synthwave track with analog bass arpeggios, punchy gated reverb drums, and soaring neon lead synth",
                    parameters = "Genre: Synthwave | Mood: Energetic | 128 BPM | 60s",
                    previewColorHex = "#E024C3",
                    localFilePath = musicFile.absolutePath,
                    isSynced = false,
                    folderName = "All Assets"
                ),
                Creation(
                    title = "Cybernetic Operator V-7",
                    type = "AVATAR",
                    prompt = "Tactical cyborg operative with glowing optical visor, carbon fiber neck collar, chromatic aberration portrait",
                    parameters = "Style: Cyberpunk | Framing: Headshot | 1024x1024",
                    previewColorHex = "#00F0FF",
                    localFilePath = avatarFile.absolutePath,
                    isSynced = true,
                    cloudId = "cloud_rec_003",
                    lastSyncedAt = System.currentTimeMillis() - 1800000,
                    folderName = "Marketplace Ready"
                ),
                Creation(
                    title = "Quantum Singularity Warp",
                    type = "VIDEO",
                    prompt = "Orbital station approaching a glowing blue event horizon with graviton distortion waves and light streaks",
                    parameters = "Duration: 15s | Motion: Dynamic | Camera: Orbit",
                    previewColorHex = "#FFB703",
                    localFilePath = videoFile.absolutePath,
                    isSynced = false,
                    folderName = "Video Reels"
                )
            )

            // Ensure physical files exist on disk for all seed items
            for (item in initialList) {
                com.example.library.CreationMediaExporter.ensureCreationImageFile(context, item)
                if (item.type == "VIDEO") {
                    com.example.library.CreationMediaExporter.ensureCreationVideoFramesOnly(context, item)
                }
            }

            dao.insertAll(initialList)

            // Seed initial search history queries so autocomplete suggestions work immediately
            val now = System.currentTimeMillis()
            val initialSearches = listOf(
                SearchHistoryEntity(query = "Cyberpunk", lastUsedAt = now - 60_000, useCount = 4),
                SearchHistoryEntity(query = "STL", lastUsedAt = now - 120_000, useCount = 3),
                SearchHistoryEntity(query = "Drone", lastUsedAt = now - 180_000, useCount = 2),
                SearchHistoryEntity(query = "Marketplace Ready", lastUsedAt = now - 240_000, useCount = 2),
                SearchHistoryEntity(query = "Synthwave", lastUsedAt = now - 300_000, useCount = 1)
            )
            dao.insertAllSearchHistory(initialSearches)
        }
    }
}

