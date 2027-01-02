import java.util.Properties
import java.util.UUID

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android.gradle)
    alias(libs.plugins.ksp)
}

val releaseSigningPropertiesFile = file("release-signing.properties")
val releaseSigningProperties = Properties().apply {
    if (releaseSigningPropertiesFile.isFile) {
        releaseSigningPropertiesFile.inputStream().use { load(it) }
    }
}
val aliveApplicationId = "com.application.alivetasks"
val stagingApplicationIdSuffix = ".staging"

android {
    namespace = "com.example.alivetasks"
    compileSdk = 36

    defaultConfig {
        applicationId = aliveApplicationId
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        buildConfigField("boolean", "PLAY_UPDATES", "false")
        // Public client ID only. Register the backup redirect URI under Mobile and desktop applications in Entra.
        val microsoftBackupClientId = providers.gradleProperty("aliveMicrosoftBackupClientId").orNull.orEmpty().trim()
        require(microsoftBackupClientId.isBlank() || runCatching {
            UUID.fromString(microsoftBackupClientId)
        }.isSuccess) { "aliveMicrosoftBackupClientId must be a Microsoft application UUID." }
        buildConfigField("String", "MICROSOFT_BACKUP_CLIENT_ID", "\"$microsoftBackupClientId\"")
        val backupRedirectScheme = "$aliveApplicationId.backup"
        manifestPlaceholders["appAuthRedirectScheme"] = backupRedirectScheme
        buildConfigField("String", "MICROSOFT_BACKUP_REDIRECT_URI", "\"$backupRedirectScheme:/oauth2redirect\"")
    }
    if (releaseSigningPropertiesFile.isFile) {
        signingConfigs {
            create("release") {
                storeFile = file(releaseSigningProperties.getProperty("storeFile"))
                storePassword = releaseSigningProperties.getProperty("storePassword")
                keyAlias = releaseSigningProperties.getProperty("keyAlias")
                keyPassword = releaseSigningProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            isCrunchPngs = false
        }
        release {
            buildConfigField("boolean", "PLAY_UPDATES", "true")
            if (releaseSigningPropertiesFile.isFile) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        create("github") {
            initWith(getByName("release"))
            buildConfigField("boolean", "PLAY_UPDATES", "false")
            matchingFallbacks += "release"
        }
        create("staging") {
            initWith(getByName("github"))
            applicationIdSuffix = stagingApplicationIdSuffix
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"

            val backupRedirectScheme = "$aliveApplicationId$stagingApplicationIdSuffix.backup"
            manifestPlaceholders["appAuthRedirectScheme"] = backupRedirectScheme
            buildConfigField("String", "MICROSOFT_BACKUP_REDIRECT_URI", "\"$backupRedirectScheme:/oauth2redirect\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true 
    }
}

ksp {
    arg("room.incremental", "true")
    arg("room.expandProjection", "true")
    arg("dagger.fastInit", "enabled")
    arg("dagger.formatGeneratedSource", "disabled")
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.android.gms:play-services-auth:21.4.0")
    implementation("com.google.android.play:app-update:2.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
    implementation("net.openid:appauth:0.11.1")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("androidx.emoji2:emoji2-emojipicker:1.5.0")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation.layout)
    coreLibraryDesugaring(libs.android.desugarJdkLibs)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.datastore.preferences) 
    implementation(libs.androidx.core.splashscreen)
}

// Include Android's version code in the asset so the app needn't guess from release tags.
tasks.register("githubReleaseApk") {
    group = "build"
    description = "Build the signed APK for GitHub Releases."
    val signed = releaseSigningPropertiesFile.isFile
    val apk = layout.buildDirectory.file("outputs/apk/github/app-github.apk")
    val output = layout.buildDirectory.file("outputs/github/AliveTasks-${android.defaultConfig.versionCode}.apk")
    if (signed) dependsOn("assembleGithub")
    doLast {
        check(signed) { "Configure app/release-signing.properties to sign the release APK." }
        apk.get().asFile.copyTo(output.get().asFile, overwrite = true)
        logger.lifecycle("GitHub release APK: ${output.get().asFile}")
    }
}
