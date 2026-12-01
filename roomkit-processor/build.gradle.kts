plugins {
    `maven-publish`
    jacoco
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

jacoco {
    toolVersion = "0.8.14"
}

val fixtureCoverageAgent by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
}
dependencies {
    fixtureCoverageAgent("org.jacoco:org.jacoco.agent:0.8.14:runtime")
}
val fixtureCoverageDir = layout.buildDirectory.dir("jacoco/fixtures")

tasks.test {
    inputs.files(fixtureCoverageAgent)
    outputs.dir(fixtureCoverageDir)
    // Every coverage run must execute the fixture builds, not restore old data.
    outputs.upToDateWhen { false }
    outputs.cacheIf { false }
    doFirst {
        val dir = fixtureCoverageDir.get().asFile
        dir.deleteRecursively()
        check(dir.mkdirs() || dir.isDirectory)
        systemProperty("roomkit.coverageAgent", fixtureCoverageAgent.singleFile.absolutePath)
        systemProperty("roomkit.coverageFile", dir.resolve("processor.exec").absolutePath)
    }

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

// Merge JUnit and fixture-daemon execution data against original classes.
tasks.jacocoTestReport {
    dependsOn(tasks.test)
    executionData(fileTree(fixtureCoverageDir) { include("*.exec") })
    reports {
        html.required.set(true)
        xml.required.set(true)
        csv.required.set(false)
    }
    doFirst {
        check(fixtureCoverageDir.get().asFile.resolve("processor.exec").let {
            it.isFile && it.length() > 0
        }) { "Missing fixture JaCoCo execution data" }
    }
    doLast {
        val report = reports.xml.outputLocation.get().asFile
        val document = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        }.newDocumentBuilder().parse(report)
        val counters = document.documentElement.childNodes
        val instruction = (0 until counters.length).map { counters.item(it) }
            .filterIsInstance<org.w3c.dom.Element>()
            .single { it.tagName == "counter" && it.getAttribute("type") == "INSTRUCTION" }
        check(instruction.getAttribute("covered").toLong() > 0) {
            "No RoomKit production instructions covered; check fixture KSP execution process"
        }
    }
}
