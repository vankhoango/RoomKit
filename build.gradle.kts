
import org.gradle.api.publish.PublishingExtension
import org.gradle.plugins.signing.SigningExtension

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ksp) apply false
}

// Shared release identity.
val roomkitGroup = providers.gradleProperty("roomkit.group").get()
val roomkitVersion = providers.gradleProperty("roomkit.version").get()

// Artifact signing configuration.
val signingEnabled = providers.gradleProperty("roomkit.signing.enabled")
    .map { it.toBooleanStrict() }
    .orElse(false)

val signingKey = providers.environmentVariable("ROOMKIT_SIGNING_KEY")
val signingPassword = providers.environmentVariable("ROOMKIT_SIGNING_PASSWORD")

configure(
    listOf(
        project(":roomkit-runtime"),
        project(":roomkit-compiler")
    )
) {
    group = roomkitGroup
    version = roomkitVersion

    if (signingEnabled.get()) {
        pluginManager.withPlugin("maven-publish") {
            pluginManager.apply("signing")

            extensions.configure<SigningExtension> {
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

                val publishing = project.extensions
                    .getByType(PublishingExtension::class.java)

                sign(publishing.publications)
            }
        }
    }
}
