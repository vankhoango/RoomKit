plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":roomkit-annotations"))
    implementation(libs.ksp.api)
}
