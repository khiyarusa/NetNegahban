import java.io.File
import java.util.zip.ZipFile

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.netnegahban.app"
    compileSdk = 35
    ndkVersion = "27.3.13750724"

    defaultConfig {
        applicationId = "com.netnegahban.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 10000
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        val keystoreFile = System.getenv("KEYSTORE_FILE")
        if (!keystoreFile.isNullOrBlank()) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Owner signing comes from CI secrets only. Without them, regular CI builds stay
            // unsigned; the release workflow may opt into debug signing for the clearly labelled
            // installable release candidate (never pretending to be owner-signed).
            val ownerSigning = signingConfigs.findByName("release")
            if (ownerSigning != null) {
                signingConfig = ownerSigning
            } else if ((project.findProperty("nnDebugSignRelease") as? String)?.toBoolean() == true) {
                signingConfig = signingConfigs.getByName("debug")
            }
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    sourceSets {
        getByName("main") {
            java.srcDirs("src/main/java", project.layout.buildDirectory.dir("generated/uniffi").get().asFile.absolutePath)
        }
    }
    packaging {
        resources {
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/DEPENDENCIES")
        }
        jniLibs {
            useLegacyPackaging = false
        }
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                val hostLibDir = System.getProperty("nn.jna.dir")
                    ?: (project.rootDir.parentFile?.resolve("core/target/debug")?.absolutePath ?: "")
                it.dependsOn("extractJnaNative")
                it.systemProperty("jna.library.path", hostLibDir)
                it.systemProperty("jna.boot.library.path", project.layout.buildDirectory.dir("jna-native").get().asFile.absolutePath)
                val screenshotsDir = project.layout.buildDirectory.dir("screenshots").get().asFile
                it.systemProperty("nn.screenshots.dir", screenshotsDir.absolutePath)
                // Screenshot PNGs are side outputs of unit tests; never serve tests from the
                // Gradle build cache, and declare the directory so artifacts always exist.
                it.outputs.dir(screenshotsDir)
                it.outputs.upToDateWhen { false }
                it.outputs.cacheIf { false }
                it.jvmArgs("-Xmx1536m")
                it.testLogging {
                    events("passed", "skipped", "failed")
                }
            }
        }
    }
    lint {
        abortOnError = true
        checkReleaseBuilds = false
        warningsAsErrors = false
        error += setOf("MissingTranslation", "HardcodedText")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    testImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.profileinstaller:profileinstaller:1.4.0")
    implementation("net.java.dev.jna:jna:5.15.0@aar")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")

    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}

// Desktop JNA dispatch library for host JVM unit tests (Android JNA AAR ships only Android .so).
val jnaDesktop by configurations.creating
dependencies {
    jnaDesktop("net.java.dev.jna:jna:5.15.0")
}

val jnaNativeDir = layout.buildDirectory.dir("jna-native")
tasks.register("extractJnaNative") {
    outputs.dir(jnaNativeDir)
    doLast {
        val jar = jnaDesktop.singleFile
        val outDir = jnaNativeDir.get().asFile
        outDir.mkdirs()
        ZipFile(jar).use { zip ->
            for (entry in zip.entries()) {
                if (entry.name.endsWith("linux-x86-64/libjnidispatch.so")) {
                    zip.getInputStream(entry).use { input ->
                        File(outDir, "libjnidispatch.so").outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        }
    }
}
