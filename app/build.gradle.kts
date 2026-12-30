import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    // AGP 9 起不再声明 kotlin-android：Kotlin 编译已内置，只保留 Compose 编译器插件
    alias(libs.plugins.kotlin.compose)
}

val appVersionName = "1.3.6-rc1"

android {
    namespace = "com.dotexpc.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    // 显式锁定 build-tools：避免 AGP 按自己的默认值去下载我们没装的版本
    buildToolsVersion = libs.versions.buildTools.get()

    defaultConfig {
        applicationId = "com.dotexpc.app"
        minSdk = 24
        targetSdk = libs.versions.targetSdk.get().toInt()
        // 内部版本号规则：Major 直接拼（不补位，到 10 自然占两位） + Minor 三位补零 + Patch 两位补零。
        // 例：1.3.2 → 1 + 003 + 02 = 100302；1.3.0 → 1 + 003 + 00 = 100300。升级版本只需改 appVersionName。
        // 预发布后缀（如 -rc1）只体现在 versionName，不参与内部版本号计算。
        val baseVersion = appVersionName.substringBefore('-')
        val verParts = baseVersion.split('.')
        versionCode = (
            verParts.getOrElse(0) { "0" }.toInt().toString() +
                verParts.getOrElse(1) { "0" }.toInt().toString().padStart(3, '0') +
                verParts.getOrElse(2) { "0" }.toInt().toString().padStart(2, '0')
            ).toInt()
        versionName = appVersionName
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // 侧载用：沿用项目内的 debug keystore，签名与调试版一致，可直接覆盖安装。
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    // miuix-nav 0.9.4 以 JVM 21 编译，内联它的函数要求本模块同样产出 21 字节码
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.graphics.shapes)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.ui.tooling.preview)

    implementation(libs.miuix.ui)
    implementation(libs.miuix.nav)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.preference)

    debugImplementation(libs.compose.ui.tooling)
}
