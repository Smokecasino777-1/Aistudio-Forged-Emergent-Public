package com.example.assistant

enum class AssistantMode(val title: String, val subtitle: String, val colorHex: String) {
    AUTO("Auto", "Smart router picks Chat, Research, Code, Media, or 3D", "#00FF66"),
    RESEARCH("Research", "Live Google Search & web reader with clickable sources", "#FF1E3C"),
    CREATIVE("Creative", "Prompt brainstorming & visual concepts", "#E024C3"),
    TASKING("Tasking Help", "Step-by-step AI task breakdown & workflow planner", "#10B981"),
    CODE("Code AI", "Python execution, math, shaders & Kotlin architecture", "#2D7BFF"),
    DEPLOY("Deploy", "Cloud infrastructure & release guidance", "#FFB703"),
    BROWSER("Browser / Remote", "Tasking browser for remote complex management", "#FF7700")
}

data class WebSource(
    val title: String,
    val url: String
)

data class AssistantAttachment(
    val displayName: String,
    val mimeType: String,
    val bytes: ByteArray,
    val sizeLabel: String
)

data class AssistantMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val mode: AssistantMode,
    val timestamp: Long = System.currentTimeMillis(),
    val extractedPrompt: String? = null, // For "Use this Prompt in Create" action
    val taskSteps: List<String> = emptyList(), // For interactive Tasking Help steps
    val sources: List<WebSource> = emptyList(), // Clickable URLs for ResearchCard
    val executableCode: String? = null, // Python code from Code Execution tool
    val executionOutput: String? = null, // Python stdout / result
    val attachmentNames: List<String> = emptyList(), // Attached images or PDFs
    val routedTarget: String? = null // Smart Auto router target studio pill
)
