package com.example.editor

data class TimelineClip(
    val id: String,
    val title: String,
    val type: String, // "IMAGE" or "VIDEO"
    val durationSeconds: Float,
    val colorHex: String,
    val description: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = ""
)

enum class VisualEffect(val label: String, val badgeColor: String) {
    NEON_BLOOM("Neon Bloom", "#00F0FF"),
    VHS_SCANLINES("VHS Glitch", "#E024C3"),
    CYBER_MATRIX("Matrix HUD", "#10B981"),
    CHROMATIC_ABERRATION("RGB Split", "#FFB703"),
    VIGNETTE("Cyber Vignette", "#8B5CF6")
}

enum class TextStyle(val label: String) {
    NEON_GLOW("Neon Cyan Glow"),
    CYBER_BOX("HUD Tactical Box"),
    TERMINAL_MONO("Terminal Monospace"),
    RETRO_SYNTH("Synthwave Gradient")
}

data class TimelineProject(
    val title: String = "Cyber-Reel v1",
    val clips: List<TimelineClip>,
    val activeEffects: Set<VisualEffect>,
    val overlayText: String,
    val textStyle: TextStyle,
    val totalDurationSeconds: Float = clips.sumOf { it.durationSeconds.toDouble() }.toFloat()
) {
    fun toJsonString(): String {
        val clipList = clips.joinToString(prefix = "[\n", postfix = "\n  ]", separator = ",\n") {
            """    {"id": "${it.id}", "title": "${it.title}", "type": "${it.type}", "duration": ${it.durationSeconds}}"""
        }
        val fxList = activeEffects.joinToString(prefix = "[", postfix = "]") { "\"${it.name}\"" }
        return """{
  "project_name": "$title",
  "total_duration_sec": $totalDurationSeconds,
  "active_effects": $fxList,
  "overlay_text": "$overlayText",
  "text_style": "${textStyle.name}",
  "clips": $clipList,
  "export_type": "AiForge_Timeline_Project_Data",
  "notice": "Export contains timeline edit decisions, not a rendered MP4 file."
}"""
    }
}
