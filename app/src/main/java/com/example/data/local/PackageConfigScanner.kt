package com.example.data.local

import com.example.domain.ConfigEntry
import com.example.domain.ConfigValueKind
import com.example.domain.EditableConfigFile
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipInputStream

/**
 * Discovers real, safe text config files inside a downloaded nac_unchained ZIP archive
 * and applies user overrides using strict Unix LF line endings.
 */
object PackageConfigScanner {

    private const val MAX_CONFIG_FILE_BYTES = 32 * 1024L

    private val ALLOWED_EXTENSIONS = setOf(".conf", ".cfg", ".ini", ".env")
    private val ALLOWED_EXACT_NAMES = setOf(
        "config",
        "settings",
        "options",
        "config.txt",
        "settings.txt",
        "options.txt",
    )

    private val KEY_VALUE_REGEX = Regex("""^\s*(?:export\s+)?([A-Za-z_][A-Za-z0-9_.-]*)\s*=\s*(.*?)\s*$""")

    fun isSafeConfigPath(relativePath: String): Boolean {
        val clean = relativePath.trim().replace('\\', '/')
        if (clean.isBlank() || clean.startsWith('/') || clean.contains('\u0000')) return false
        val segments = clean.split('/')
        if (segments.any { it == ".." || it == "." || it.isBlank() }) return false
        val fileName = segments.last().lowercase()
        if (fileName.endsWith(".sh") || fileName == "readme.md" || fileName == "license" || fileName == "about.txt") {
            return false
        }
        return fileName in ALLOWED_EXACT_NAMES || ALLOWED_EXTENSIONS.any { fileName.endsWith(it) }
    }

    fun scanZip(zipFile: File): List<EditableConfigFile> {
        if (!zipFile.exists() || zipFile.length() <= 0L) return emptyList()
        val found = mutableListOf<EditableConfigFile>()

        runCatching {
            ZipInputStream(FileInputStream(zipFile).buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val rawName = entry.name
                        val slash = rawName.indexOf('/')
                        val rel = if (slash >= 0) rawName.substring(slash + 1) else rawName
                        if (isSafeConfigPath(rel)) {
                            val bytes = readCapped(zis, MAX_CONFIG_FILE_BYTES)
                            if (bytes != null && !looksBinary(bytes)) {
                                val text = bytes.toString(Charsets.UTF_8)
                                val parsed = parseEntries(text)
                                if (parsed.isNotEmpty()) {
                                    val topSegment = rel.substringBefore('/')
                                    val prefix = Regex("""^(\d{2})_""").find(topSegment)?.groupValues?.get(1).orEmpty()
                                    found.add(
                                        EditableConfigFile(
                                            relativePath = rel,
                                            modulePrefix = prefix,
                                            entries = parsed,
                                        )
                                    )
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return found.sortedBy { it.relativePath }
    }

    fun parseEntries(rawText: String): List<ConfigEntry> {
        val normalized = rawText.replace("\r\n", "\n").replace('\r', '\n')
        val entries = mutableListOf<ConfigEntry>()
        val seenKeys = mutableSetOf<String>()
        val pendingComments = mutableListOf<String>()

        for (line in normalized.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                pendingComments.clear()
                continue
            }
            if (trimmed.startsWith("#") || trimmed.startsWith(";")) {
                val cleanComment = trimmed.trimStart('#', ';', ' ').trim()
                if (cleanComment.isNotBlank() && !cleanComment.all { it == '-' || it == '=' || it == '*' }) {
                    if (pendingComments.size >= 2) pendingComments.removeAt(0)
                    pendingComments.add(cleanComment)
                }
                continue
            }
            val match = KEY_VALUE_REGEX.matchEntire(line) ?: continue
            val key = match.groupValues[1]
            val rhsRaw = match.groupValues[2]
            val rawVal = stripInlineComment(rhsRaw).trim()
            val inlineHint = extractInlineComment(rhsRaw)
            if (key in seenKeys) continue
            seenKeys.add(key)
            val unquoted = unquoteValue(rawVal)
            val commentParts = buildList {
                if (pendingComments.isNotEmpty()) add(pendingComments.joinToString(" "))
                if (inlineHint.isNotBlank()) add(inlineHint)
            }
            entries.add(
                ConfigEntry(
                    key = key,
                    defaultValue = unquoted,
                    comment = commentParts.joinToString(" • "),
                    kind = inferValueKind(unquoted),
                )
            )
            pendingComments.clear()
        }
        return entries
    }

    /**
     * Applies key/value overrides to config text while preserving comments, order,
     * quotes (if originally quoted), and enforcing strict Unix LF line endings.
     */
    fun applyOverridesToText(rawText: String, overrides: Map<String, String>): String {
        val normalized = rawText.replace("\r\n", "\n").replace('\r', '\n')
        if (overrides.isEmpty()) return normalized

        val lines = normalized.split('\n').toMutableList()
        val replacedKeys = mutableSetOf<String>()

        for (i in lines.indices) {
            val line = lines[i]
            val trimmed = line.trim()
            if (trimmed.startsWith("#") || trimmed.startsWith(";")) continue
            val match = KEY_VALUE_REGEX.matchEntire(line) ?: continue
            val key = match.groupValues[1]
            val newVal = overrides[key] ?: continue
            val safeVal = sanitizeOverrideValue(newVal)
            val eqIdx = line.indexOf('=')
            val lhs = line.substring(0, eqIdx + 1)
            val rhsOriginal = line.substring(eqIdx + 1).trimStart()
            val quoted = (rhsOriginal.startsWith('"') && rhsOriginal.length >= 2)
            val singleQuoted = (rhsOriginal.startsWith('\'') && rhsOriginal.length >= 2)
            val formattedVal = when {
                quoted -> "\"${safeVal.replace("\"", "")}\""
                singleQuoted -> "'${safeVal.replace("'", "")}'"
                else -> safeVal
            }
            val spacing = if (eqIdx + 1 < line.length && line[eqIdx + 1] == ' ') " " else ""
            lines[i] = "$lhs$spacing$formattedVal"
            replacedKeys.add(key)
        }

        return lines.joinToString("\n")
    }

    fun formatBooleanValue(kind: ConfigValueKind, checked: Boolean): String = when (kind) {
        ConfigValueKind.BOOLEAN_01 -> if (checked) "1" else "0"
        ConfigValueKind.BOOLEAN_TRUE_FALSE -> if (checked) "true" else "false"
        ConfigValueKind.BOOLEAN_YES_NO -> if (checked) "yes" else "no"
        ConfigValueKind.BOOLEAN_ON_OFF -> if (checked) "on" else "off"
        ConfigValueKind.TEXT -> if (checked) "1" else "0"
    }

    fun isChecked(value: String): Boolean = when (value.trim().lowercase()) {
        "1", "true", "yes", "on" -> true
        else -> false
    }

    private fun inferValueKind(value: String): ConfigValueKind = when (value.trim().lowercase()) {
        "0", "1" -> ConfigValueKind.BOOLEAN_01
        "true", "false" -> ConfigValueKind.BOOLEAN_TRUE_FALSE
        "yes", "no" -> ConfigValueKind.BOOLEAN_YES_NO
        "on", "off" -> ConfigValueKind.BOOLEAN_ON_OFF
        else -> ConfigValueKind.TEXT
    }

    private fun sanitizeOverrideValue(value: String): String =
        value.replace("\r", "").replace("\n", "").replace("\u0000", "").trim()

    private fun stripInlineComment(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("#") || trimmed.startsWith(";")) return ""
        if (trimmed.startsWith('"') || trimmed.startsWith('\'')) {
            val quote = trimmed[0]
            val closing = trimmed.indexOf(quote, startIndex = 1)
            return if (closing > 0) trimmed.substring(0, closing + 1) else trimmed
        }
        val commentIdx = findInlineCommentIndex(trimmed)
        return if (commentIdx >= 0) trimmed.substring(0, commentIdx).trimEnd() else trimmed
    }

    private fun extractInlineComment(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("#") || trimmed.startsWith(";")) {
            return trimmed.trimStart('#', ';', ' ', '\t').trim()
        }
        if (trimmed.startsWith('"') || trimmed.startsWith('\'')) {
            val quote = trimmed[0]
            val closing = trimmed.indexOf(quote, startIndex = 1)
            if (closing > 0 && closing + 1 < trimmed.length) {
                val tail = trimmed.substring(closing + 1).trimStart()
                if (tail.startsWith("#") || tail.startsWith(";")) {
                    return tail.trimStart('#', ';', ' ', '\t').trim()
                }
            }
            return ""
        }
        val commentIdx = findInlineCommentIndex(trimmed)
        return if (commentIdx >= 0) {
            trimmed.substring(commentIdx).trimStart('#', ';', ' ', '\t').trim()
        } else {
            ""
        }
    }

    private fun findInlineCommentIndex(value: String): Int {
        for (i in 1 until value.length) {
            val ch = value[i]
            val prev = value[i - 1]
            if ((ch == '#' || ch == ';') && (prev == ' ' || prev == '\t')) {
                return i
            }
        }
        return -1
    }

    private fun unquoteValue(raw: String): String {
        if (raw.length >= 2 &&
            ((raw.startsWith('"') && raw.endsWith('"')) || (raw.startsWith('\'') && raw.endsWith('\'')))
        ) {
            return raw.substring(1, raw.length - 1)
        }
        return raw
    }

    private fun looksBinary(bytes: ByteArray): Boolean = bytes.any { it == 0.toByte() }

    private fun readCapped(zis: ZipInputStream, maxBytes: Long): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0L
        while (true) {
            val read = zis.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }
}
