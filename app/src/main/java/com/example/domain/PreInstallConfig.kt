package com.example.domain

enum class ClusterTypeChoice(val code: String, val replyValue: String?) {
    ASK_DURING_INSTALL("ask", null),
    KEEP_EXISTING("keep", ""),
    CIROCCO("cirocco", "1"),
    VISTEON("visteon", "2");

    companion object {
        fun fromCode(raw: String?): ClusterTypeChoice = when (raw?.trim()?.lowercase()) {
            "keep" -> KEEP_EXISTING
            else -> ASK_DURING_INSTALL
        }
    }
}

enum class ConfigValueKind {
    BOOLEAN_01,
    BOOLEAN_TRUE_FALSE,
    BOOLEAN_YES_NO,
    BOOLEAN_ON_OFF,
    TEXT;

    val isBoolean: Boolean
        get() = this != TEXT
}

data class ConfigEntry(
    val key: String,
    val defaultValue: String,
    val comment: String = "",
    val kind: ConfigValueKind = ConfigValueKind.TEXT,
)

data class EditableConfigFile(
    val relativePath: String,
    val modulePrefix: String,
    val entries: List<ConfigEntry>,
)

data class PreInstallConfig(
    val clusterType: ClusterTypeChoice = ClusterTypeChoice.ASK_DURING_INSTALL,
    val autoAnswerClusterPrompt: Boolean = false,
    val configOverrides: Map<String, Map<String, String>> = emptyMap(),
) {
    val activeOverrideCount: Int
        get() = configOverrides.values.sumOf { it.size }
}

fun modulePrefixOf(moduleId: String): String =
    Regex("""^(\d{2})""").find(moduleId.trim())?.groupValues?.get(1).orEmpty()

fun EditableConfigFile.matchesSelectedPrefixes(selectedPrefixes: Set<String>): Boolean =
    modulePrefix.isBlank() || modulePrefix in selectedPrefixes

fun PreInstallConfig.overrideCountForFiles(files: List<EditableConfigFile>): Int {
    val paths = files.mapTo(mutableSetOf()) { it.relativePath }
    return configOverrides.entries
        .filter { it.key in paths }
        .sumOf { it.value.size }
}
