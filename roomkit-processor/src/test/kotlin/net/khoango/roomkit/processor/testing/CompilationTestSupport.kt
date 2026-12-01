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
            writeText(content.trimIndent() + "\n")
        }
    }

    fun compile(source: String, expectFailure: Boolean = false): BuildResult {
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
                implementation("androidx.room:room-common:${property("roomVersion")}")
                ksp(processorFiles)
            }
            kotlin { jvmToolchain(17) }
        """)
        write("src/main/kotlin/fixture/Fixture.kt", source)
        val runner = GradleRunner.create()
            .withProjectDir(projectDir)
            .withArguments("compileKotlin", "--stacktrace", "--console=plain", "--no-build-cache")
        return if (expectFailure) runner.buildAndFail() else runner.build()
    }

    fun generatedDao(name: String): String =
        File(projectDir, "build/generated/ksp/main/kotlin/fixture/${name}_RoomKit.kt").readText()
}
