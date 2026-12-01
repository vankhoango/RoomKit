plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ksp) apply false
}

// Shared release identity for the two publishable JVM modules.
val roomkitGroup = providers.gradleProperty("roomkit.group").get()
val roomkitVersion = providers.gradleProperty("roomkit.version").get()

configure(listOf(project(":roomkit-annotations"), project(":roomkit-processor"))) {
    group = roomkitGroup
    version = roomkitVersion
}
