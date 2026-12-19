import java.util.Properties

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.android.library) apply false
}

val versionPropsFile = file("version.properties")
val versionProps = Properties().apply {
    if (versionPropsFile.exists()) {
        versionPropsFile.inputStream().use { load(it) }
    }
}

val propVersionCode = versionProps.getProperty("APP", "1").trim().toInt()
val overrideVersionCode = findProperty("appVersionCode")?.toString()?.trim()?.toIntOrNull()
val resolvedVersionCode = overrideVersionCode ?: propVersionCode
val resolvedEpochSize = versionProps.getProperty("EPOCH_SIZE", "1000").trim().toInt()
val dishonoredCodenames = listOf("dunwall", "karnaca", "gristol", "serkonos", "morley", "tyvia", "pandyssia", "void")
val explicitSuffix = versionProps.getProperty("VERSION_NAME_SUFFIX", "").trim()
extra["appVersionCode"] = resolvedVersionCode
extra["appEpochSize"] = resolvedEpochSize
extra["appVersionSuffix"] = explicitSuffix.ifEmpty {
    dishonoredCodenames[(resolvedVersionCode / resolvedEpochSize) % dishonoredCodenames.size]
}