import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "ir.niooshablue.personalaccounting"
    compileSdk = 34

    defaultConfig {
        applicationId = "ir.niooshablue.personalaccounting"
        minSdk = 24
        targetSdk = 34
        versionCode = 3
        versionName = "1.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.02")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

val downloadVazirmatnFonts by tasks.registering {
    val fontDirectory = layout.projectDirectory.dir("src/main/res/font")
    val licenseDirectory = layout.projectDirectory.dir("src/main/res/raw")
    outputs.dir(fontDirectory)
    outputs.dir(licenseDirectory)

    doLast {
        fontDirectory.asFile.mkdirs()
        licenseDirectory.asFile.mkdirs()
        val base = "https://raw.githubusercontent.com/rastikerdar/vazirmatn/6e553e33489a8f9dfaccc76860a2e3f3c1e66de7"
        val files = mapOf(
            fontDirectory.file("vazirmatn_regular.ttf").asFile to "$base/fonts/ttf/Vazirmatn-Regular.ttf",
            fontDirectory.file("vazirmatn_medium.ttf").asFile to "$base/fonts/ttf/Vazirmatn-Medium.ttf",
            fontDirectory.file("vazirmatn_semibold.ttf").asFile to "$base/fonts/ttf/Vazirmatn-SemiBold.ttf",
            fontDirectory.file("vazirmatn_bold.ttf").asFile to "$base/fonts/ttf/Vazirmatn-Bold.ttf",
            licenseDirectory.file("vazirmatn_ofl.txt").asFile to "$base/OFL.txt"
        )
        files.forEach { (target, source) ->
            if (!target.exists() || target.length() < 1_000L) {
                URL(source).openStream().use { input -> target.outputStream().use(input::copyTo) }
            }
        }
    }
}

tasks.named("preBuild").configure { dependsOn(downloadVazirmatnFonts) }
