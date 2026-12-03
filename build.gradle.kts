
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.Delete
import org.gradle.api.tasks.bundling.Zip
import org.gradle.plugins.signing.SigningExtension

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ksp) apply false
}

// Shared release identity.
val roomkitGroup = providers.gradleProperty("roomkit.group").get()
val roomkitVersion = providers.gradleProperty("roomkit.version").get()

val roomkitModules = listOf(
    rootProject.project(":roomkit-runtime"),
    rootProject.project(":roomkit-compiler")
)

// Artifact signing configuration.
val signingEnabled = providers.gradleProperty("roomkit.signing.enabled")
    .map { it.toBooleanStrict() }
    .orElse(false)

val signingKey = providers.environmentVariable("ROOMKIT_SIGNING_KEY")
val signingPassword = providers.environmentVariable("ROOMKIT_SIGNING_PASSWORD")

// Maven Central staging directories.
val centralRepository =
    rootProject.layout.buildDirectory.dir("central-repository")

val centralBundleDirectory =
    rootProject.layout.buildDirectory.dir("central-bundle")

val centralGroupPath = roomkitGroup.replace('.', '/')

// Validate Maven Central release requirements.
val validateCentralRelease =
    rootProject.tasks.register("validateCentralRelease") {
        group = "publishing"
        description = "Validates Maven Central release requirements."

        doLast {
            check(signingEnabled.get()) {
                "Maven Central publication requires " +
                        "-Proomkit.signing.enabled=true."
            }

            check(roomkitVersion.isNotBlank()) {
                "RoomKit release version must not be empty."
            }

            check(!roomkitVersion.endsWith("-SNAPSHOT", ignoreCase = true)) {
                "Maven Central release bundles cannot use SNAPSHOT versions."
            }
        }
    }

// Clean previous Maven Central staging artifacts.
val cleanCentralRepository =
    rootProject.tasks.register<Delete>("cleanCentralRepository") {
        group = "publishing"
        description = "Cleans Maven Central staging artifacts."

        dependsOn(validateCentralRelease)

        delete(centralRepository)
        delete(centralBundleDirectory)
    }

// Configure publishable RoomKit modules.
roomkitModules.forEach { module ->
    module.group = roomkitGroup
    module.version = roomkitVersion

    module.pluginManager.withPlugin("maven-publish") {
        val publishing = module.extensions
            .getByType(PublishingExtension::class.java)

        // Shared Maven Central publication metadata.
        publishing.publications
            .withType(MavenPublication::class.java)
            .configureEach {
                pom {
                    url.set("https://github.com/vankhoango/RoomKit")

                    developers {
                        developer {
                            id.set("vankhoango")
                            name.set("Khoa Ngo")
                            url.set("https://github.com/vankhoango")
                        }
                    }

                    scm {
                        connection.set(
                            "scm:git:https://github.com/vankhoango/RoomKit.git"
                        )

                        developerConnection.set(
                            "scm:git:ssh://git@github.com/vankhoango/RoomKit.git"
                        )

                        url.set(
                            "https://github.com/vankhoango/RoomKit"
                        )
                    }
                }
            }

        // Optional artifact signing.
        if (signingEnabled.get()) {
            module.pluginManager.apply("signing")

            module.extensions.configure<SigningExtension> {
                isRequired = true

                val key = signingKey.orNull
                val password = signingPassword.orNull

                if (key != null || password != null) {
                    require(!key.isNullOrBlank()) {
                        "ROOMKIT_SIGNING_KEY is missing or empty."
                    }

                    require(!password.isNullOrBlank()) {
                        "ROOMKIT_SIGNING_PASSWORD is missing or empty."
                    }

                    useInMemoryPgpKeys(key, password)
                } else {
                    useGpgCmd()
                }

                sign(publishing.publications)
            }

            // Maven Central staging is available only
            // when artifact signing is enabled.
            publishing.repositories {
                maven {
                    name = "centralStaging"
                    url = centralRepository.get().asFile.toURI()
                }
            }

            // Validate and clean staging before publication.
            module.tasks.matching {
                it.name ==
                        "publishMavenJavaPublicationToCentralStagingRepository"
            }.configureEach {
                dependsOn(cleanCentralRepository)
            }
        }
    }
}

// Generate a single signed Maven Central publication bundle.
rootProject.tasks.register<Zip>("generateCentralBundle") {
    group = "publishing"
    description = "Generates the Maven Central publication bundle."

    dependsOn(validateCentralRelease)

    if (signingEnabled.get()) {
        dependsOn(
            roomkitModules.map {
                "${it.path}:publishMavenJavaPublicationToCentralStagingRepository"
            }
        )
    }

    from(centralRepository) {
        roomkitModules.forEach { module ->
            include(
                "$centralGroupPath/${module.name}/$roomkitVersion/**"
            )
        }

        exclude("**/maven-metadata*")
    }

    destinationDirectory.set(centralBundleDirectory)
    archiveFileName.set("roomkit-$roomkitVersion.zip")

    includeEmptyDirs = false
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
    duplicatesStrategy = DuplicatesStrategy.FAIL
}
