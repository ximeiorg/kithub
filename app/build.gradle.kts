import java.util.Base64
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

// 签名配置（与 Xime CI 同一约定）：app/keystore.properties 存在时启用 release 签名。
// 本地：storeFile=*** keystore 路径；CI：keyBase64 由 secrets 注入解码。
val keystorePropertiesFile = rootProject.file("app/keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(keystorePropertiesFile.inputStream())
}

val keystoreStoreFile: java.io.File? = run {
    val storeFileProp = keystoreProperties.getProperty("storeFile")?.let { file(it) }
    val keyBase64 = keystoreProperties.getProperty("keyBase64")
    when {
        storeFileProp != null && storeFileProp.exists() -> storeFileProp
        !keyBase64.isNullOrBlank() -> {
            val ks = File(layout.buildDirectory.get().asFile, "release-keystore.jks")
            // 干净 checkout（CI 首次构建）时 build 目录还不存在，先建父目录
            ks.parentFile?.mkdirs()
            ks.writeBytes(Base64.getDecoder().decode(keyBase64.replace("\n", "").trim()))
            ks
        }
        else -> null
    }
}

android {
    namespace = "com.kingzcheung.kithub"
    compileSdk = 37
    // 平台按小版本安装（SDK 里是 platforms;android-37.2），不写 minor 时 AGP 会去找 android-37.0
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.kingzcheung.kithub"
        minSdk = 24
        targetSdk = 35
        versionCode = 20261210
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // JVM 单测中未 mock 的 Android 框架方法（如 android.util.Log）返回默认值而非抛异常
    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    signingConfigs {
        create("release") {
            if (keystoreStoreFile != null) {
                storeFile = keystoreStoreFile
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // 只有解析到可用 keystore 时才签名，否则保持未签名包
            if (keystoreStoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    implementation(libs.coil.compose)
    implementation(libs.coil)
    implementation(libs.kotlinx.coroutines.core)

    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.datastore.preferences)
    implementation(libs.markwon.core)
    implementation(libs.markwon.image.coil)
    implementation(libs.markwon.ext.tables)
    implementation(libs.markwon.html)

    // 液态玻璃背景效果（Android 12+ 生效，lens 需 13+）
    implementation(libs.backdrop)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("io.mockk:mockk:1.13.10")
    testImplementation("app.cash.turbine:turbine:1.0.0")
    testImplementation("androidx.arch.core:core-testing:2.2.0")
    
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}