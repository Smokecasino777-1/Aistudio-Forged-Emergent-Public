package com.example.library

import com.example.data.local.Creation
import java.io.File

/**
 * Predefined metadata for CAD (3D STL) and Video (MP4) starter project skeletons
 * surfaced in the Library View's 'Starter Templates' section.
 */
data class StarterProjectTemplate(
    val id: String,
    val title: String,
    val type: String, // "MODEL_3D" or "VIDEO"
    val useCaseBadge: String,
    val technicalSpecs: String,
    val prompt: String,
    val parameters: String,
    val defaultFolder: String,
    val previewColorHex: String
) {
    /**
     * Converts this starter template into a local Room [Creation] entity ready for instant
     * insertion into the local Room cache and background synchronization with Firebase.
     */
    fun toRoomCreation(creationsDir: File): Creation {
        val ext = if (type == "MODEL_3D") "stl" else "mp4"
        val targetFile = File(creationsDir, "template_${id}_${System.currentTimeMillis()}.$ext")
        return Creation(
            title = title,
            type = type,
            prompt = prompt,
            timestamp = System.currentTimeMillis(),
            localFilePath = targetFile.absolutePath,
            parameters = "$parameters | Spec: $technicalSpecs",
            previewColorHex = previewColorHex,
            isFavorite = false,
            isSynced = false,
            folderName = defaultFolder
        )
    }
}

object StarterProjectCatalog {

    val DEFAULT_FOLDERS = listOf(
        "All Assets",
        "3D Print Queue",
        "Video Reels",
        "Marketplace Ready",
        "Client Projects",
        "Archive"
    )

    val templates: List<StarterProjectTemplate> = listOf(
        StarterProjectTemplate(
            id = "cad_mecha_joint",
            title = "Articulated Mecha Joint Skeleton",
            type = "MODEL_3D",
            useCaseBadge = "CAD • 3D PRINTABLE",
            technicalSpecs = "STL • 2,400 Facets • 0.16mm FDM",
            prompt = "Snap-fit articulated mecha ball-joint and armor plate assembly with reinforced tolerances for desktop FDM 3D printing",
            parameters = "Format: STL | Mesh: Watertight | Printer: FDM 0.16mm",
            defaultFolder = "3D Print Queue",
            previewColorHex = "#8B5CF6"
        ),
        StarterProjectTemplate(
            id = "cad_controller_stand",
            title = "Ergonomic Controller Dock CAD",
            type = "MODEL_3D",
            useCaseBadge = "CAD • DESK ACCESSORY",
            technicalSpecs = "STL • 1,850 Facets • No Supports",
            prompt = "Universal gaming controller desktop stand with integrated USB-C cable routing channel and weighted hexagonal base",
            parameters = "Format: STL | Mesh: Support-Free | Printer: FDM/SLA",
            defaultFolder = "3D Print Queue",
            previewColorHex = "#D4AF37"
        ),
        StarterProjectTemplate(
            id = "cad_resin_miniature_base",
            title = "Tabletop Sci-Fi Terrain Ruin",
            type = "MODEL_3D",
            useCaseBadge = "CAD • SLA RESIN",
            technicalSpecs = "STL • 3,200 Facets • 0.05mm SLA",
            prompt = "32mm scale modular cyber-gothic ruin pillar and grated walkway with drainage holes for SLA resin printers",
            parameters = "Format: STL | Mesh: High-Detail | Printer: SLA Resin 0.05mm",
            defaultFolder = "Marketplace Ready",
            previewColorHex = "#CD7F32"
        ),
        StarterProjectTemplate(
            id = "video_product_launch_reel",
            title = "30s E-Commerce Product Reel",
            type = "VIDEO",
            useCaseBadge = "VIDEO • COMMERCIAL CUT",
            technicalSpecs = "MP4 • 1080p 60fps • 0:30",
            prompt = "4-scene high-contrast commercial product reveal with dynamic orbital camera sweep, callout HUD captions, and CTA end-card",
            parameters = "Duration: 30s | Aspect: 9:16 | Motion: Cinematic Orbit",
            defaultFolder = "Video Reels",
            previewColorHex = "#D4AF37"
        ),
        StarterProjectTemplate(
            id = "video_turntable_showcase",
            title = "360° Marketplace Turntable Cut",
            type = "VIDEO",
            useCaseBadge = "VIDEO • STOREFRONT AD",
            technicalSpecs = "MP4 • 4K HDR • 0:20",
            prompt = "Smooth 360-degree studio rim-lit turntable showcase video designed for Facebook Marketplace, eBay, and Amazon product listings",
            parameters = "Duration: 20s | Aspect: 1:1 | Motion: 360 Turntable",
            defaultFolder = "Marketplace Ready",
            previewColorHex = "#CD7F32"
        ),
        StarterProjectTemplate(
            id = "video_creator_intro_skeleton",
            title = "Cinematic Channel Intro Skeleton",
            type = "VIDEO",
            useCaseBadge = "VIDEO • YOUTUBE INTRO",
            technicalSpecs = "MP4 • 4K 60fps • 0:15",
            prompt = "Anamorphic gold-and-slate studio opener with volumetric light rays, bass pulse transitions, and title card placeholder",
            parameters = "Duration: 15s | Aspect: 16:9 | Motion: Dynamic",
            defaultFolder = "Video Reels",
            previewColorHex = "#8B5CF6"
        )
    )
}
