package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import java.io.File

internal class CompilationTestSupport(private val projectDir: File) {
    private fun property(name: String): String =
        requireNotNull(System.getProperty("roomkit.$name")) { "Missing roomkit.$name" }

    private fun write(path: String, content: String) {
        File(projectDir, path).apply {
            parentFile.mkdirs()
            val normalized = content.trimIndent() + "\n"
            if (!exists() || readText() != normalized) writeText(normalized)
        }
    }

    fun compile(source: String, expectFailure: Boolean = false): BuildResult =
        compileFiles(mapOf("Fixture.kt" to source), expectFailure)

    fun compileFiles(sources: Map<String, String>, expectFailure: Boolean = false): BuildResult {
        write("settings.gradle.kts", """
            pluginManagement {
                repositories { google(); mavenCentral(); gradlePluginPortal() }
            }
            plugins {
                id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
            }
            dependencyResolutionManagement {
                repositories { google(); mavenCentral() }
            }
            rootProject.name = "roomkit-fixture"
        """)
        // Use a file list rather than embedding Windows paths in Kotlin DSL strings.
        write("processor-classpath.txt", property("processorClasspath")
            .split(File.pathSeparator).joinToString("\n"))
        write("build.gradle.kts", """
            plugins {
                kotlin("jvm") version "${property("kotlinVersion")}"
                id("com.google.devtools.ksp") version "${property("kspVersion")}"
            }
            val processorFiles = files(file("processor-classpath.txt").readLines())
            dependencies {
                implementation(processorFiles)
                implementation("androidx.room3:room3-common:${property("roomVersion")}")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:${property("coroutinesVersion")}")
                ksp(processorFiles)
            }
            kotlin { jvmToolchain(17) }
        """)
        sources.forEach { (name, source) ->
            val path = "src/main/kotlin/fixture/$name"
            val content = source.trimIndent() + "\n"
            if (!File(projectDir, path).exists() || File(projectDir, path).readText() != content) {
                write(path, source)
            }
        }
        val runner = GradleRunner.create()
            .withProjectDir(projectDir)
            .withArguments("compileKotlin", "--stacktrace", "--console=plain", "--no-build-cache")
        return if (expectFailure) runner.buildAndFail() else runner.build()
    }

    fun generatedDao(name: String): String =
        File(projectDir, "build/generated/ksp/main/kotlin/fixture/${name}_RoomKit.kt").readText()
}
