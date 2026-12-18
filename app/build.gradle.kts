import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropsFile = rootProject.file("keystore.properties")
val hasKeystoreProps = keystorePropsFile.isFile

android {
    namespace = "io.github.dhkysf.keenframe"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.dhkysf.keenframe"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "0.1.0"
    }

    val keystoreProps = Properties()
    if (hasKeystoreProps) {
        keystorePropsFile.inputStream().use { keystoreProps.load(it) }
    }

    signingConfigs {
        if (hasKeystoreProps) {
            create("release") {
                storeFile = rootProject.file(
                    keystoreProps.getProperty("storeFile")
                        ?: error("storeFile missing in keystore.properties")
                )
                storePassword = keystoreProps.getProperty("storePassword")
                    ?: error("storePassword missing in keystore.properties")
                keyAlias = keystoreProps.getProperty("keyAlias")
                    ?: error("keyAlias missing in keystore.properties")
                keyPassword = keystoreProps.getProperty("keyPassword")
                    ?: error("keyPassword missing in keystore.properties")
            }
        }
    }

    buildTypes {
        release {
            if (hasKeystoreProps) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = true
            }
            proguardFiles("proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.all {
            it.useJUnitPlatform()
        }
    }
}

tasks.matching {
    it.name.contains("Release") &&
        (it.name.startsWith("assemble") || it.name.startsWith("bundle") || it.name.startsWith("package"))
}.configureEach {
    val missing = !hasKeystoreProps
    doFirst {
        if (missing) {
            throw GradleException("keystore.properties missing: see docs/RELEASE.md")
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.mlkit.`object`.detection)
    implementation(libs.mlkit.face.detection)
    implementation(libs.haze)
    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly(libs.junit.platform.launcher)
    debugImplementation(libs.androidx.compose.ui.tooling)
}