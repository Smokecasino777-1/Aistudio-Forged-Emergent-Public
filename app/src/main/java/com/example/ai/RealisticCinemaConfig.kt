package com.example.ai

/**
 * Photorealistic image generation model tiers powered by Firebase AI Logic (`Firebase.ai`).
 * - [FAST_1K] uses `gemini-nano-banana-2.1` as the fast 1K photorealistic default.
 * - [PRO_2K] and [PRO_4K] upgrade to `gemini-3-pro-image` for cinema studio 2K/4K resolution.
 */
enum class CinemaQualityTier(
    val label: String,
    val badge: String,
    val modelName: String,
    val imageSize: String
) {
    FAST_1K(
        label = "Fast 1K",
        badge = "FAST 1K",
        modelName = "gemini-nano-banana-2.1",
        imageSize = "1K"
    ),
    PRO_2K(
        label = "Pro Cinema 2K",
        badge = "PRO 2K",
        modelName = "gemini-3-pro-image",
        imageSize = "2K"
    ),
    PRO_4K(
        label = "Pro Cinema 4K",
        badge = "PRO 4K",
        modelName = "gemini-3-pro-image",
        imageSize = "4K"
    )
}

enum class CinemaLens(val label: String, val opticalSpec: String) {
    WIDE_24("24mm Wide", "24mm f/2.0 cinema wide-angle prime lens, sweeping perspective, sharp deep focus"),
    CINEMA_35("35mm Cinema", "35mm f/1.8 ARRI Master Prime anamorphic cinema lens, natural cinematic depth"),
    PORTRAIT_50("50mm Prime", "50mm f/1.4 full-frame prime lens, true-to-life eye perspective, organic bokeh"),
    BOKEH_85("85mm Bokeh", "85mm f/1.2 telephoto portrait prime lens, creamy shallow depth of field, crisp subject separation"),
    MACRO_100("100mm Macro", "100mm f/2.8 macro prime lens, extreme micro-surface texture fidelity")
}

enum class CinemaLighting(val label: String, val lightingSpec: String) {
    GOLDEN_HOUR("Golden Hour", "warm late-afternoon golden hour sunlight, long directional shadows, soft atmospheric rim glow"),
    STUDIO_SOFTBOX("Studio Softbox", "calibrated 3-point cinema studio softbox key light, subtle rim separation, controlled specular highlights"),
    NEON_NOIR("Neon Noir", "rain-slicked midnight practical neon lights, rich reflections, volumetric mist and deep noir contrast"),
    OVERCAST_NATURAL("Overcast Natural", "soft diffused natural daylight through overcast sky, balanced realistic skin and material tones"),
    CHIAROSCURO("Chiaroscuro", "dramatic high-contrast chiaroscuro key lighting, sculpted shadow falloff, cinematic tension")
}

enum class CinemaFilmLook(val label: String, val gradeSpec: String) {
    PHOTOREAL_RAW("Photoreal RAW", "unprocessed ARRI Alexa 65 digital RAW color science, natural micro-contrast, true-to-life color accuracy"),
    KODAK_35MM("Kodak 35mm", "Kodak Vision3 500T 35mm motion picture film stock, subtle organic film grain, rich halation and warm highlights"),
    ANAMORPHIC_IMAX("Anamorphic IMAX", "65mm IMAX anamorphic cinema widescreen framing, subtle horizontal lens flares, theatrical dynamic range"),
    TEAL_ORANGE("Teal & Orange", "theatrical blockbuster color grade, cool slate-teal shadows paired with warm tungsten skin highlights")
}

enum class CinemaCameraMotion(val label: String, val directorNote: String) {
    DOLLY_IN("Dolly In", "smooth motorized cinema dolly push-in toward the primary subject"),
    ORBIT_PAN("Orbit Pan", "fluid Steadicam lateral orbit pan revealing foreground and background parallax"),
    CRANE_TILT("Crane Tilt", "sweeping cinema jib crane tilt-up revealing full environmental scale"),
    DRONE_FLYOVER("Drone Flyover", "stabilized aerial cinema drone glide across the scene"),
    HANDHELD_CINEMA("Handheld Cinema", "organic documentary handheld camera energy with subtle micro-movement")
}

data class CinemaCameraConfig(
    val realisticModeEnabled: Boolean = true,
    val qualityTier: CinemaQualityTier = CinemaQualityTier.FAST_1K,
    val lens: CinemaLens = CinemaLens.CINEMA_35,
    val lighting: CinemaLighting = CinemaLighting.GOLDEN_HOUR,
    val filmLook: CinemaFilmLook = CinemaFilmLook.PHOTOREAL_RAW,
    val aspectRatio: String = "16:9",
    val cameraMotion: CinemaCameraMotion = CinemaCameraMotion.DOLLY_IN
) {
    fun normalizedAspectRatio(): String {
        val cleaned = aspectRatio.substringBefore(" ").trim()
        return when (cleaned) {
            "16:9", "9:16", "1:1", "4:3", "3:4", "21:9" -> cleaned
            else -> "16:9"
        }
    }

    fun summaryChipText(includeMotion: Boolean = false): String {
        val base = "${qualityTier.label} · ${lens.label.substringBefore(" ")} · ${lighting.label}"
        return if (includeMotion) "$base · ${cameraMotion.label}" else "$base · ${normalizedAspectRatio()}"
    }

    fun toParametersTag(includeMotion: Boolean = false): String {
        val modeTag = if (realisticModeEnabled) "Realistic Cinema" else "Standard"
        val motionPart = if (includeMotion) " | Motion: ${cameraMotion.label}" else ""
        return "Mode: $modeTag | Tier: ${qualityTier.badge} | Lens: ${lens.label} | Lighting: ${lighting.label} | Look: ${filmLook.label}$motionPart"
    }

    /**
     * Synthesizes a film-grade photographic prompt when [realisticModeEnabled] is true,
     * keeping the user's exact subject front-and-center while eliminating plastic CGI / CAD artifacts.
     */
    fun buildRealisticImagePrompt(
        userPrompt: String,
        isAvatar: Boolean = false,
        hasReferencePhoto: Boolean = false,
        isFixPhoto: Boolean = false,
        extraParams: String = ""
    ): String {
        val cleanSubject = userPrompt
            .replace(Regex("\\|\\s*\\[Style Preset:[^\\]]*\\]"), "")
            .trim()
        if (!realisticModeEnabled) {
            return buildString {
                append(cleanSubject)
                if (extraParams.isNotBlank()) append(" ($extraParams)")
            }
        }

        return buildString {
            when {
                hasReferencePhoto && isFixPhoto -> {
                    append("Photorealistic photo restoration and enhancement preserving the exact original subject, pose, and composition. Remove blur, noise, and lighting blemishes with crystal-clear real-camera clarity. ")
                }
                hasReferencePhoto -> {
                    append("Reimagine this reference photograph as an authentic live-action cinema still frame shot on ${lens.opticalSpec}. ")
                }
                isAvatar -> {
                    append("Authentic live-action photorealistic portrait photograph shot on ${lens.opticalSpec}, lifelike skin pores and subtle micro-details, natural eye catchlights. ")
                }
                else -> {
                    append("Authentic live-action photorealistic cinema photograph shot on ${lens.opticalSpec}. ")
                }
            }
            append("Lighting: ${lighting.lightingSpec}. ")
            append("Color & Film Science: ${filmLook.gradeSpec}. ")
            append("Subject & Scene: $cleanSubject. ")
            if (extraParams.isNotBlank()) {
                append("Framing & Specs: $extraParams. ")
            }
            append("Strictly real-world optical physics, natural textures, zero text overlays, zero watermarks, zero CAD grids, zero plastic CGI look.")
        }
    }

    fun buildRealisticVideoShotPrompt(
        userPrompt: String,
        shotIndex: Int,
        shotDescription: String
    ): String {
        val ratio = normalizedAspectRatio()
        return buildString {
            append("Single full-bleed photorealistic live-action cinema film still frame (NO text, NO captions, NO watermarks, NO split-screen, NO borders, NO CAD wireframe). ")
            append("Optics: ${lens.opticalSpec}. ")
            append("Lighting: ${lighting.lightingSpec}. ")
            append("Film Look: ${filmLook.gradeSpec}. ")
            append("Camera Choreography: ${cameraMotion.directorNote}. ")
            append("Aspect Ratio: $ratio. ")
            append("Shot ${shotIndex + 1} of 3 for scene \"$userPrompt\": $shotDescription")
        }
    }
}

enum class Art3DMode(val label: String) {
    TEXT_TO_3D("Text to 3D Art"),
    IMAGE_TO_3D("Image to 3D Art")
}

enum class Art3DMaterial(
    val label: String,
    val jsKey: String,
    val promptHint: String
) {
    PHOTOREAL_ALBEDO(
        label = "Photoreal Texture",
        jsKey = "albedo",
        promptHint = "true-to-life photorealistic PBR surface textures, fine natural micro-detail"
    ),
    CINEMA_BRONZE(
        label = "Cinema Bronze",
        jsKey = "bronze",
        promptHint = "cast museum-grade patinated dark bronze sculpture with subtle warm metallic specular highlights"
    ),
    SCULPTED_MARBLE(
        label = "Sculpted Marble",
        jsKey = "marble",
        promptHint = "carved Carrara white marble sculpture with delicate veining and subsurface gallery glow"
    ),
    SATIN_CERAMIC(
        label = "Satin Ceramic",
        jsKey = "ceramic",
        promptHint = "minimalist high-craft glazed satin porcelain and matte ceramic studio collectible"
    ),
    MATTE_CLAY(
        label = "Digital Clay",
        jsKey = "clay",
        promptHint = "ZBrush-grade warm neutral studio sculpture clay maquette highlighting crisp sculptural anatomy"
    )
}

enum class Art3DLightingRig(
    val label: String,
    val jsKey: String
) {
    THREE_POINT_CINEMA("3-Point Cinema", "cinema"),
    SUNSET_RIM("Sunset Rim", "sunset"),
    NEON_STUDIO("Neon Studio", "neon"),
    MUSEUM_GALLERY("Museum Gallery", "museum")
}

data class Art3DGenerationResult(
    val creation: com.example.data.local.Creation,
    val albedoFilePath: String,
    val depthFilePath: String,
    val stlFilePath: String,
    val objFilePath: String,
    val modelUsed: String,
    val summary: String
)
