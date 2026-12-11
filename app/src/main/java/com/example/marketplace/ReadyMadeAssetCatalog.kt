package com.example.marketplace

enum class ReadyMadeAssetCategory(val label: String, val badgeLabel: String) {
    ALL("All Packs", "ALL"),
    MUSIC("Music & Stems", "MUSIC"),
    STL_3D("3D STL Meshes", "STL 3D"),
    TEMPLATE("Starter Templates", "TEMPLATE")
}

enum class RemixTargetDestination {
    CREATE_MUSIC,
    CREATE_3D_GAME,
    CREATE_VIDEO,
    CREATE_IMAGE,
    AI_STUDIO_MUSIC,
    VIEWER_3D,
    SELL_DRAFTER
}

data class MusicSynthRecipe(
    val bpm: Int,
    val rootHz: Double,
    val scaleSemitones: List<Int>,
    val subBassRatio: Double = 0.5,
    val brightness: Float = 0.7f
)

data class StlGeometryRecipe(
    val presetKey: String,
    val facetCount: Int,
    val dimensionsMm: String,
    val weightGrams: Float,
    val printerProfile: String
)

data class ReadyMadeAsset(
    val id: String,
    val title: String,
    val category: ReadyMadeAssetCategory,
    val subBadge: String,
    val tokenPrice: Int,
    val suggestedRetailUsd: String,
    val description: String,
    val specsSummary: String,
    val tags: List<String>,
    val starterPrompt: String,
    val remixTarget: RemixTargetDestination,
    val fileExtension: String,
    val previewColorHex: String,
    val musicRecipe: MusicSynthRecipe? = null,
    val stlRecipe: StlGeometryRecipe? = null
)

object ReadyMadeAssetCatalog {

    val allAssets: List<ReadyMadeAsset> = listOf(
        // =====================================================================
        // READY-MADE MUSIC TRACKS & STEMS (6 Packs)
        // =====================================================================
        ReadyMadeAsset(
            id = "music_cyber_synthwave_stem",
            title = "Neon Overdrive Synthwave Stem",
            category = ReadyMadeAssetCategory.MUSIC,
            subBadge = "MUSIC • 128 BPM",
            tokenPrice = 4,
            suggestedRetailUsd = "$7.99",
            description = "Driving analog bassline, shimmer arpeggios, and punchy gated snare loop ready for instant commercial sync or vocal remixing.",
            specsSummary = "WAV 16-bit 44.1kHz • 128 BPM • A Minor",
            tags = listOf("synthwave", "cyberpunk", "128bpm", "commercial-stem"),
            starterPrompt = "Extend this 128 BPM A-Minor cyberpunk synthwave stem with soaring lead brass, crisp snare fills, and atmospheric bridge.",
            remixTarget = RemixTargetDestination.AI_STUDIO_MUSIC,
            fileExtension = "wav",
            previewColorHex = "#00E5FF",
            musicRecipe = MusicSynthRecipe(128, 220.0, listOf(0, 3, 7, 10, 12), 0.5, 0.85f)
        ),
        ReadyMadeAsset(
            id = "music_lofi_midnight_beat",
            title = "Midnight Cafe Lo-Fi Tape Loop",
            category = ReadyMadeAssetCategory.MUSIC,
            subBadge = "MUSIC • 86 BPM",
            tokenPrice = 3,
            suggestedRetailUsd = "$5.99",
            description = "Warm saturated Rhodes chords, dusty vinyl flutter, and chill boom-bap groove built for vlogs, study reels, and calm background scores.",
            specsSummary = "WAV 16-bit 44.1kHz • 86 BPM • F Maj7",
            tags = listOf("lofi", "chill-beat", "study", "rhodes"),
            starterPrompt = "Remix this 86 BPM F-Maj7 midnight lo-fi Rhodes loop by layering soft flute counterpoint and gentle rain ambience.",
            remixTarget = RemixTargetDestination.CREATE_MUSIC,
            fileExtension = "wav",
            previewColorHex = "#B829FF",
            musicRecipe = MusicSynthRecipe(86, 174.61, listOf(0, 4, 7, 11, 14), 0.5, 0.45f)
        ),
        ReadyMadeAsset(
            id = "music_cinematic_trailer_riser",
            title = "Apex Orbital Trailer Score",
            category = ReadyMadeAssetCategory.MUSIC,
            subBadge = "MUSIC • 110 BPM",
            tokenPrice = 6,
            suggestedRetailUsd = "$12.99",
            description = "Sub-harmonic braams, orchestral string swells, and heroic percussion hits tuned for sci-fi teasers and product reveal reels.",
            specsSummary = "WAV 16-bit 44.1kHz • 110 BPM • D Minor",
            tags = listOf("cinematic", "trailer", "orchestral", "sci-fi"),
            starterPrompt = "Build a 60-second orchestral sci-fi climax from this 110 BPM D-Minor trailer riser with taiko percussion and choir pads.",
            remixTarget = RemixTargetDestination.AI_STUDIO_MUSIC,
            fileExtension = "wav",
            previewColorHex = "#FF6D00",
            musicRecipe = MusicSynthRecipe(110, 146.83, listOf(0, 3, 7, 8, 12), 0.25, 0.92f)
        ),
        ReadyMadeAsset(
            id = "music_trap_808_dark_kit",
            title = "Sub-Zero 808 Trap Anthem Beat",
            category = ReadyMadeAssetCategory.MUSIC,
            subBadge = "MUSIC • 140 BPM",
            tokenPrice = 4,
            suggestedRetailUsd = "$8.99",
            description = "Hard-hitting tuned 808 glides, crisp hi-hat rolls, and eerie bell plucks ready for rap vocals, gaming montages, or hype shorts.",
            specsSummary = "WAV 16-bit 44.1kHz • 140 BPM • C# Minor",
            tags = listOf("trap", "808", "hip-hop", "gaming-beat"),
            starterPrompt = "Generate a trap beat variation at 140 BPM C# minor with sliding sub-808 bass, dark piano chords, and triple hi-hat rolls.",
            remixTarget = RemixTargetDestination.CREATE_MUSIC,
            fileExtension = "wav",
            previewColorHex = "#FF1744",
            musicRecipe = MusicSynthRecipe(140, 138.59, listOf(0, 3, 6, 7, 10), 0.5, 0.80f)
        ),
        ReadyMadeAsset(
            id = "music_ambient_cosmos_pad",
            title = "Deep Nebula 432Hz Ambient Pad",
            category = ReadyMadeAssetCategory.MUSIC,
            subBadge = "MUSIC • 72 BPM",
            tokenPrice = 3,
            suggestedRetailUsd = "$4.99",
            description = "Wide ethereal shimmer drone and crystalline harmonic chimes for meditation apps, 3D showcase backgrounds, and spatial VR scenes.",
            specsSummary = "WAV 16-bit 44.1kHz • 72 BPM • C Lydian",
            tags = listOf("ambient", "432hz", "space", "meditation"),
            starterPrompt = "Expand this 72 BPM C-Lydian cosmic ambient pad with slow granular shimmer tails and soft resonant bell swells.",
            remixTarget = RemixTargetDestination.CREATE_MUSIC,
            fileExtension = "wav",
            previewColorHex = "#00FF66",
            musicRecipe = MusicSynthRecipe(72, 130.81, listOf(0, 4, 6, 7, 11), 0.5, 0.50f)
        ),
        ReadyMadeAsset(
            id = "music_house_club_groove",
            title = "Prism Euphoria Tech-House Stem",
            category = ReadyMadeAssetCategory.MUSIC,
            subBadge = "MUSIC • 124 BPM",
            tokenPrice = 5,
            suggestedRetailUsd = "$9.99",
            description = "Four-on-the-floor festival bass, crisp clap groove, and uplifting euphoric synth stabs engineered for fitness & fashion reels.",
            specsSummary = "WAV 16-bit 44.1kHz • 124 BPM • G Minor",
            tags = listOf("house", "edm", "festival", "club-groove"),
            starterPrompt = "Remix this 124 BPM G-Minor tech-house groove into a peak-time drop with filtered acid synth lines and vocal chops.",
            remixTarget = RemixTargetDestination.AI_STUDIO_MUSIC,
            fileExtension = "wav",
            previewColorHex = "#00E5FF",
            musicRecipe = MusicSynthRecipe(124, 196.0, listOf(0, 3, 5, 7, 10), 0.5, 0.88f)
        ),

        // =====================================================================
        // READY-MADE 3D PRINTABLE STL MODELS (6 Packs)
        // =====================================================================
        ReadyMadeAsset(
            id = "stl_articulated_dragon_flex",
            title = "Articulated Cyber Dragon (Flex STL)",
            category = ReadyMadeAssetCategory.STL_3D,
            subBadge = "STL 3D • PRINT-IN-PLACE",
            tokenPrice = 12,
            suggestedRetailUsd = "$14.99",
            description = "Segmented cyber-spine dragon geometry with faceted armored plates and interlocking tolerance links built for clean multicolor FDM prints.",
            specsSummary = "ASCII STL • Watertight • 165 x 92 x 44 mm • FDM 0.16mm",
            tags = listOf("stl", "3d-print", "dragon", "articulated"),
            starterPrompt = "Generate a futuristic articulated cyber-dragon 3D STL variation with dual crest horns, interlocking ball joints, and winged tail fins.",
            remixTarget = RemixTargetDestination.VIEWER_3D,
            fileExtension = "stl",
            previewColorHex = "#00FF66",
            stlRecipe = StlGeometryRecipe("dragon", 192, "165 x 92 x 44 mm", 68.4f, "FDM 0.16mm")
        ),
        ReadyMadeAsset(
            id = "stl_stealth_recon_drone",
            title = "Stealth Recon Drone Airframe",
            category = ReadyMadeAssetCategory.STL_3D,
            subBadge = "STL 3D • AEROSPACE CAD",
            tokenPrice = 8,
            suggestedRetailUsd = "$11.99",
            description = "Swept delta-wing recon drone fuselage with dual vectored thruster pods and crisp manifold normals ready for slicing or display.",
            specsSummary = "ASCII STL • Watertight • 140 x 118 x 36 mm • FDM/SLA",
            tags = listOf("stl", "drone", "sci-fi", "aerospace"),
            starterPrompt = "Modify the Stealth Recon Drone STL airframe to include quad vertical-lift ducted nacelles and under-belly sensor gimbal.",
            remixTarget = RemixTargetDestination.VIEWER_3D,
            fileExtension = "stl",
            previewColorHex = "#00E5FF",
            stlRecipe = StlGeometryRecipe("drone", 96, "140 x 118 x 36 mm", 44.2f, "FDM / SLA")
        ),
        ReadyMadeAsset(
            id = "stl_ergo_controller_dock",
            title = "Hex-Weighted Controller Stand",
            category = ReadyMadeAssetCategory.STL_3D,
            subBadge = "STL 3D • SUPPORT-FREE",
            tokenPrice = 5,
            suggestedRetailUsd = "$6.99",
            description = "Zero-support desktop controller dock with beveled hexagonal plinth, ergonomic cradle rails, and rear USB cable relief.",
            specsSummary = "ASCII STL • Support-Free • 110 x 95 x 78 mm • FDM 0.20mm",
            tags = listOf("stl", "gaming", "desk-stand", "support-free"),
            starterPrompt = "Create a dual-tier gaming controller and headset desk dock STL with geometric hex-grid ribbing and weighted wide base.",
            remixTarget = RemixTargetDestination.CREATE_3D_GAME,
            fileExtension = "stl",
            previewColorHex = "#B829FF",
            stlRecipe = StlGeometryRecipe("controller_dock", 144, "110 x 95 x 78 mm", 76.0f, "FDM 0.20mm No Supports")
        ),
        ReadyMadeAsset(
            id = "stl_modular_desk_caddy",
            title = "Prism Modular SD & USB Caddy",
            category = ReadyMadeAssetCategory.STL_3D,
            subBadge = "STL 3D • CREATOR DESK",
            tokenPrice = 4,
            suggestedRetailUsd = "$4.99",
            description = "Stepped geometric creator organizer tray featuring chamfered card slots, pen rest groove, and stackable corner alignment lugs.",
            specsSummary = "ASCII STL • Quick Print • 120 x 80 x 42 mm • FDM 0.20mm",
            tags = listOf("stl", "desk-organizer", "functional-print", "creator"),
            starterPrompt = "Design a modular geometric SD card, SSD drive, and stylus desk caddy STL with interlocking magnetic corner dovetails.",
            remixTarget = RemixTargetDestination.CREATE_3D_GAME,
            fileExtension = "stl",
            previewColorHex = "#FF6D00",
            stlRecipe = StlGeometryRecipe("desk_caddy", 128, "120 x 80 x 42 mm", 52.8f, "FDM 0.20mm")
        ),
        ReadyMadeAsset(
            id = "stl_cyber_samurai_mask",
            title = "Oni Mecha Collector Bust",
            category = ReadyMadeAssetCategory.STL_3D,
            subBadge = "STL 3D • COLLECTOR ART",
            tokenPrice = 15,
            suggestedRetailUsd = "$19.99",
            description = "Sharp angular cyber-oni helm sculpture with brow visor planes, twin horn ridges, and museum display pedestal.",
            specsSummary = "ASCII STL • High-Relief • 150 x 130 x 195 mm • SLA / FDM",
            tags = listOf("stl", "mask", "sculpture", "collector"),
            starterPrompt = "Sculpt an angular cyber-samurai mecha collector bust STL with layered cheek plates, glowing visor recess, and plinth base.",
            remixTarget = RemixTargetDestination.VIEWER_3D,
            fileExtension = "stl",
            previewColorHex = "#FF1744",
            stlRecipe = StlGeometryRecipe("samurai_bust", 216, "150 x 130 x 195 mm", 142.0f, "SLA 0.05mm / FDM")
        ),
        ReadyMadeAsset(
            id = "stl_orbital_starship_hull",
            title = "Valkyrie Starship Cruiser Hull",
            category = ReadyMadeAssetCategory.STL_3D,
            subBadge = "STL 3D • STARSHIP CAD",
            tokenPrice = 10,
            suggestedRetailUsd = "$13.99",
            description = "Twin-nacelle interstellar cruiser hull with beveled command bridge, armored keel fins, and flat-bottom display mount socket.",
            specsSummary = "ASCII STL • Tabletop & Print • 185 x 74 x 52 mm • SLA/FDM",
            tags = listOf("stl", "starship", "spaceship", "miniature"),
            starterPrompt = "Generate a heavy interstellar starship cruiser 3D STL model with twin warp pylons, bridge tower, and modular turret hardpoints.",
            remixTarget = RemixTargetDestination.VIEWER_3D,
            fileExtension = "stl",
            previewColorHex = "#00E5FF",
            stlRecipe = StlGeometryRecipe("starship", 168, "185 x 74 x 52 mm", 61.5f, "SLA / FDM")
        ),

        // =====================================================================
        // READY-MADE STARTER & STOREFRONT TEMPLATES (6 Packs)
        // =====================================================================
        ReadyMadeAsset(
            id = "tpl_viral_product_reel_9_16",
            title = "Viral 9:16 Product Launch Reel Base",
            category = ReadyMadeAssetCategory.TEMPLATE,
            subBadge = "TEMPLATE • VIDEO 9:16",
            tokenPrice = 3,
            suggestedRetailUsd = "$5.00",
            description = "Pre-tuned 4-beat vertical product reveal prompt skeleton with orbital camera sweep, rim-light cues, and end-card CTA pacing.",
            specsSummary = "JSON Preset • 9:16 • 30s • Reels / Shorts / TikTok",
            tags = listOf("template", "reels", "product-video", "9:16"),
            starterPrompt = "30-second 9:16 ultra-crisp commercial product reveal on obsidian pedestal, cyan-violet orbital rim lights, smooth dolly zoom, bold final CTA frame.",
            remixTarget = RemixTargetDestination.CREATE_VIDEO,
            fileExtension = "json",
            previewColorHex = "#00E5FF"
        ),
        ReadyMadeAsset(
            id = "tpl_360_turntable_ad_1_1",
            title = "360° Rim-Lit Marketplace Turntable",
            category = ReadyMadeAssetCategory.TEMPLATE,
            subBadge = "TEMPLATE • STOREFRONT AD",
            tokenPrice = 4,
            suggestedRetailUsd = "$7.00",
            description = "Clean studio 360-degree showcase recipe built for Shopify product hero cards, Facebook Marketplace, and eBay conversion loops.",
            specsSummary = "JSON Preset • 1:1 4K • 20s • Continuous Orbit",
            tags = listOf("template", "shopify", "turntable", "ecommerce"),
            starterPrompt = "Smooth 360-degree studio turntable video of a precision flagship product floating above reflective dark glass, soft volumetric rim light, 1:1 4K HDR.",
            remixTarget = RemixTargetDestination.CREATE_VIDEO,
            fileExtension = "json",
            previewColorHex = "#00FF66"
        ),
        ReadyMadeAsset(
            id = "tpl_avatar_prism_pack",
            title = "Luminous Prism Creator Avatar Pack",
            category = ReadyMadeAssetCategory.TEMPLATE,
            subBadge = "TEMPLATE • 4K AVATAR",
            tokenPrice = 2,
            suggestedRetailUsd = "$3.99",
            description = "Signature AiForge cyberpunk-editorial portrait lighting setup with ice-white rim key light and deep pitch-black backdrop.",
            specsSummary = "JSON Preset • 1:1 4K • Creator Identity / Brand Kit",
            tags = listOf("template", "avatar", "portrait", "prism-edge"),
            starterPrompt = "Ultra-sharp 4K stylized creator portrait framed in cyan-and-violet luminous prism rim lighting, reflective cyber jacket, pure pitch-black studio background.",
            remixTarget = RemixTargetDestination.CREATE_IMAGE,
            fileExtension = "json",
            previewColorHex = "#B829FF"
        ),
        ReadyMadeAsset(
            id = "tpl_3d_tabletop_terrain",
            title = "Sci-Fi Tabletop Ruin Modular Kit Base",
            category = ReadyMadeAssetCategory.TEMPLATE,
            subBadge = "TEMPLATE • 3D SCENE CAD",
            tokenPrice = 5,
            suggestedRetailUsd = "$9.00",
            description = "Starter CAD blueprint for 32mm tabletop wargaming terrain pillars, catwalks, and hatch frames calibrated for SLA & FDM batching.",
            specsSummary = "JSON Preset • 32mm Scale • Watertight SLA/FDM Blueprint",
            tags = listOf("template", "terrain", "wargaming", "cad"),
            starterPrompt = "32mm scale modular sci-fi industrial ruin wall and grated catwalk terrain piece, bevelled armor ribs, hollow drainage base for SLA & FDM printing.",
            remixTarget = RemixTargetDestination.CREATE_3D_GAME,
            fileExtension = "json",
            previewColorHex = "#FF6D00"
        ),
        ReadyMadeAsset(
            id = "tpl_lyria_podcast_theme",
            title = "Branded Podcast & YouTube Intro Base",
            category = ReadyMadeAssetCategory.TEMPLATE,
            subBadge = "TEMPLATE • AUDIO BRAND",
            tokenPrice = 3,
            suggestedRetailUsd = "$5.50",
            description = "Broadcast-ready sonic identity template with warm sub drop, clean midrange vocal pocket, and punchy 102 BPM logo sting.",
            specsSummary = "JSON Preset • 102 BPM • Broadcast EQ Curve",
            tags = listOf("template", "podcast", "youtube-intro", "sonic-brand"),
            starterPrompt = "Clean 15-second podcast and YouTube channel theme sting at 102 BPM, warm analog synth chords, tight crisp snare, clear vocal pocket, resolved finale chime.",
            remixTarget = RemixTargetDestination.AI_STUDIO_MUSIC,
            fileExtension = "json",
            previewColorHex = "#00E5FF"
        ),
        ReadyMadeAsset(
            id = "tpl_shopify_digital_bundle",
            title = "High-Converting Shopify Digital Kit",
            category = ReadyMadeAssetCategory.TEMPLATE,
            subBadge = "TEMPLATE • SELL LAUNCHER",
            tokenPrice = 2,
            suggestedRetailUsd = "$4.50",
            description = "Pre-structured storefront copy framework with buyer license terms, instant delivery FAQ, SEO tag matrix, and bundle pricing.",
            specsSummary = "JSON Preset • SEO Copy + Fulfillment Checklist",
            tags = listOf("template", "shopify", "digital-product", "seo-kit"),
            starterPrompt = "High-converting digital download bundle with commercial creator license, instant WAV/STL delivery specs, slicer & DAW compatibility guide, and urgency CTA.",
            remixTarget = RemixTargetDestination.SELL_DRAFTER,
            fileExtension = "json",
            previewColorHex = "#00FF66"
        )
    )

    fun filterAssets(
        category: ReadyMadeAssetCategory,
        query: String = ""
    ): List<ReadyMadeAsset> {
        val cleanQuery = query.trim().lowercase()
        return allAssets.filter { item ->
            val catMatch = category == ReadyMadeAssetCategory.ALL || item.category == category
            val queryMatch = cleanQuery.isEmpty() ||
                item.title.lowercase().contains(cleanQuery) ||
                item.description.lowercase().contains(cleanQuery) ||
                item.tags.any { it.lowercase().contains(cleanQuery) } ||
                item.subBadge.lowercase().contains(cleanQuery)
            catMatch && queryMatch
        }
    }

    fun findById(id: String): ReadyMadeAsset? = allAssets.find { it.id == id }
}
