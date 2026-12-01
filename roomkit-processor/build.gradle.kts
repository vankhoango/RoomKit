plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":roomkit-annotations"))
    implementation(libs.ksp.api)
    testImplementation(gradleTestKit())
    testImplementation("junit:junit:4.13.2")
}

val processorClasspath = sourceSets.main.get().runtimeClasspath
val kotlinVersion = libs.versions.kotlin.get()
val kspVersion = libs.versions.ksp.get()
val roomVersion = libs.versions.room.get()

tasks.test {
    useJUnit()
    inputs.files(processorClasspath)
    inputs.property("fixtureKotlinVersion", kotlinVersion)
    inputs.property("fixtureKspVersion", kspVersion)
    inputs.property("fixtureRoomVersion", roomVersion)
    doFirst {
        systemProperty("roomkit.processorClasspath", processorClasspath.asPath)
        systemProperty("roomkit.kotlinVersion", kotlinVersion)
        systemProperty("roomkit.kspVersion", kspVersion)
        systemProperty("roomkit.roomVersion", roomVersion)
    }
}
