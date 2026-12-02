plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
}


android {
    namespace = "net.khoango.roomkit.sample"
    compileSdk = 37

    defaultConfig {
        applicationId = "net.khoango.roomkit.sample"
        minSdk = 23
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true

            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
                "proguard-rules.pro"
            )
        }
    }

    // Local smoke testing only.
    // Never use the debug key for distribution.
    if (
        providers.gradleProperty("roomkit.localReleaseSmoke")
            .orNull == "true"
    ) {
        buildTypes.getByName("release").signingConfig =
            signingConfigs.getByName("debug")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(
            org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        )
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":roomkit-runtime"))
    ksp(project(":roomkit-compiler"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.appcompat)
    implementation(libs.activity.ktx)

    implementation(libs.room.runtime)
    ksp(libs.room.compiler)

    implementation(libs.coroutines.android)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.room.testing)
}

// Verify the real Android/KSP output, not a mocked RoomDatabase API.
val roomKitDebugGenerated = layout.buildDirectory.dir("generated/ksp/debug/kotlin")
tasks.register("verifyRoomKitRoom3Generation") {
    group = "verification"
    description = "Checks RoomKit-generated debug sources against the Room 3 contract."
    dependsOn("assembleDebug")
    inputs.dir(roomKitDebugGenerated)
    doLast {
        val root = roomKitDebugGenerated.get().asFile
        val names = listOf("JournalEntryDao_RoomKit", "MembershipDao_RoomKit",
            "SampleDatabase_RoomKit", "SampleDatabase_RoomKitFactory")
        val sources = names.associateWith { name ->
            val matches = root.walkTopDown().filter { it.isFile && it.name == "$name.kt" }.toList()
            check(matches.size == 1) { "Expected exactly one $name.kt, found ${matches.size}" }
            matches.single().readText()
        }
        val legacy = Regex("androidx\\.room[.:]")
        sources.forEach { (name, source) ->
            check(!legacy.containsMatchIn(source)) { "Legacy Room 2 reference in $name" }
        }
        fun requireText(name: String, text: String) {
            check(sources.getValue(name).contains(text)) { "$name missing: $text" }
        }
        for (name in names.take(2)) {
            requireText(name, "@androidx.room3.Dao")
            requireText(name, "@androidx.room3.Query(")
        }
        requireText("SampleDatabase_RoomKit", "@androidx.room3.Database(")
        requireText("SampleDatabase_RoomKit", "version = 3,")
        requireText("SampleDatabase_RoomKit", "exportSchema = true,")
        requireText("SampleDatabase_RoomKit", "journalEntryDao(): net.khoango.roomkit.sample.data.JournalEntryDao_RoomKit")
        requireText("SampleDatabase_RoomKit", "membershipDao(): net.khoango.roomkit.sample.data.MembershipDao_RoomKit")
        val factory = "SampleDatabase_RoomKitFactory"
        for (text in listOf("import androidx.room3.Room", "import androidx.room3.RoomDatabase",
            "public fun buildAppDatabase(", "public fun buildInMemoryAppDatabase(",
            "public fun buildSampleDatabase(", "public fun buildInMemorySampleDatabase(",
            "databaseClass: kotlin.reflect.KClass<net.khoango.roomkit.sample.data.SampleDatabase>",
            "configure: RoomDatabase.Builder<net.khoango.roomkit.sample.data.SampleDatabase>.() -> Unit",
            "): net.khoango.roomkit.sample.data.SampleDatabase {",
            "Room.databaseBuilder(", "Room.inMemoryDatabaseBuilder(")) {
            requireText(factory, text)
        }
        val source = sources.getValue(factory)
        val callback = "configure.invoke(publicBuilder)"

        check(!source.contains("androidx.sqlite")) {
            "RoomKit must not reference a specific SQLite driver"
        }

        check(!source.contains("setDriver(")) {
            "RoomKit must delegate default driver selection to Room"
        }

        check(source.split(callback).size == 2) {
            "Expected one shared developer configuration callback"
        }

        check(source.split(".roomKitConfigureSampleDatabase(configure).build()").size == 3) {
            "Both factories must build through the shared configuration"
        }
        logger.lifecycle("RoomKit Room 3 generation contract verified (${sources.size} files).")
    }
}
