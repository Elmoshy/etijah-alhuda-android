import java.io.File
import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val webData = layout.buildDirectory.dir("generated/webdata")
val fetchWebData = tasks.register("fetchWebData") {
    val outDir = webData.get().asFile
    outputs.dir(outDir)
    doLast {
        outDir.mkdirs()
        try {
            val connection = URL("https://raw.githubusercontent.com/Elmoshy/etijah-alhuda/main/js/adhkar_data.js").openConnection().apply {
                connectTimeout = 10000
                readTimeout = 15000
            }
            connection.getInputStream().use { input ->
                File(outDir, "adhkar_data.js").outputStream().use { out -> input.copyTo(out) }
            }
        } catch (e: Exception) {
            logger.warn("adhkar_data.js download failed: " + e)
        }
    }
}

android {
    namespace = "com.elmoshy.etijah"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.elmoshy.etijah"
        minSdk = 26
        targetSdk = 34
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
    }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.8" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    sourceSets { getByName("main") { assets.srcDir(webData.get().asFile) } }
    signingConfigs {
        create("release") {
            val ks = System.getenv("ETJ_KEYSTORE_PATH")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("ETJ_PASSWORD")
                keyAlias = System.getenv("ETJ_ALIAS")
                keyPassword = System.getenv("ETJ_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
}

tasks.matching { (it.name.startsWith("merge") && it.name.endsWith("Assets")) || it.name.contains("lint", ignoreCase = true) }.configureEach { dependsOn(fetchWebData) }

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.batoulapps.adhan:adhan:1.2.1")
    implementation("androidx.media3:media3-exoplayer:1.2.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.2.1")
    implementation("androidx.media3:media3-session:1.2.1")
    implementation("com.google.android.gms:play-services-location:21.2.0")
}
