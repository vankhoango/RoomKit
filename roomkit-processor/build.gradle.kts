plugins {
    `maven-publish`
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
val coroutinesVersion = libs.versions.coroutines.get()

tasks.test {
    useJUnit()
    inputs.files(processorClasspath)
    inputs.property("fixtureKotlinVersion", kotlinVersion)
    inputs.property("fixtureKspVersion", kspVersion)
    inputs.property("fixtureRoomVersion", roomVersion)
    inputs.property("fixtureCoroutinesVersion", coroutinesVersion)
    doFirst {
        systemProperty("roomkit.processorClasspath", processorClasspath.asPath)
        systemProperty("roomkit.kotlinVersion", kotlinVersion)
        systemProperty("roomkit.kspVersion", kspVersion)
        systemProperty("roomkit.roomVersion", roomVersion)
        systemProperty("roomkit.coroutinesVersion", coroutinesVersion)
    }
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
            artifactId = "roomkit-compiler"
            pom {
                name.set("RoomKit Compiler")
                description.set("KSP processor generating AndroidX Room DAO queries and database factories.")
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
