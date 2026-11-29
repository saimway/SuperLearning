package com.saimway.superlearning.domain

/**
 * Extracts Google Drive file IDs from share URLs, embed URLs, open URLs, or raw IDs.
 */
object DriveUrlParser {
    private val slashDRegex = Regex("""/file/d/([a-zA-Z0-9_-]{10,})""")
    private val idParamRegex = Regex("""[?&]id=([a-zA-Z0-9_-]{10,})""")
    private val rawIdRegex = Regex("""^[a-zA-Z0-9_-]{15,80}$""")

    fun extractFileId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null

        slashDRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        idParamRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }

        if (rawIdRegex.matches(trimmed) && !trimmed.contains("http", ignoreCase = true)) {
            return trimmed
        }
        return null
    }

    fun buildPreviewEmbedUrl(fileId: String): String =
        "https://drive.google.com/file/d/${fileId.trim()}/preview"
}
