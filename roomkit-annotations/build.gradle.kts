plugins {
    `maven-publish`
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

// Publish the Kotlin/JVM component, including its dependency metadata.
java {
    withSourcesJar()
    withJavadocJar()
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
            artifactId = "roomkit-runtime"
            pom {
                name.set("RoomKit Runtime")
                description.set("Intent-based query annotations for AndroidX Room.")
                licenses {
                    license {
                        name.set("Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        distribution.set("repo")
                    }
                }
            }
        }
    }
    repositories {
        maven {
            name = "roomkitLocal"
            url = rootProject.layout.buildDirectory.dir("roomkit-repository").get().asFile.toURI()
        }
    }
}

// Include the repository license in the distributed binary and sources.
tasks.withType<Jar>().configureEach {
    from(rootProject.file("LICENSE")) {
        into("META-INF")
    }
}
