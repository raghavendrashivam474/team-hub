package com.teamhub.domain

/**
 * Serialized payload structure for Team drafts.
 * Zero external dependencies; safe string escaping and parsing.
 */
data class TeamDraftPayload(
    val name: String,
    val description: String,
) {
    fun toJson(): String {
        val escName = escape(name)
        val escDesc = escape(description)
        return """{"name":"$escName","description":"$escDesc"}"""
    }

    companion object {
        fun fromJson(json: String?): TeamDraftPayload {
            if (json.isNullOrBlank()) return TeamDraftPayload("", "")
            val name = extractField(json, "name")
            val desc = extractField(json, "description")
            return TeamDraftPayload(name = unescape(name), description = unescape(desc))
        }

        private fun escape(value: String): String = value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")

        private fun unescape(value: String): String = value
            .replace("\\t", "\t")
            .replace("\\r", "\r")
            .replace("\\n", "\n")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")

        private fun extractField(json: String, field: String): String {
            val key = "\"$field\""
            val keyIndex = json.indexOf(key)
            if (keyIndex == -1) return ""
            val colonIndex = json.indexOf(':', keyIndex + key.length)
            if (colonIndex == -1) return ""
            val startQuote = json.indexOf('"', colonIndex + 1)
            if (startQuote == -1) return ""

            val sb = java.lang.StringBuilder()
            var i = startQuote + 1
            var escaping = false
            while (i < json.length) {
                val c = json[i]
                if (escaping) {
                    sb.append('\\').append(c)
                    escaping = false
                } else if (c == '\\') {
                    escaping = true
                } else if (c == '"') {
                    break
                } else {
                    sb.append(c)
                }
                i++
            }
            return sb.toString()
        }
    }
}