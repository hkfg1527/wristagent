import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release signing credentials come from keystore.properties, which is git-ignored.
// Without it (CI, fresh clone) the release build type falls back to debug signing so
// the project still builds.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        FileInputStream(keystorePropertiesFile).use { load(it) }
    }
}
val releaseKeystoreFile = keystoreProperties.getProperty("storeFile")?.let { rootProject.file(it) }
val hasReleaseSigning = releaseKeystoreFile != null && releaseKeystoreFile.exists()

android {
    namespace = "com.example.myapplication"
    compileSdk {
        version = release(37)
    }

    // 实验包：-PcompatMinSdk=30 出给�?Wear OS / API 30 手表试装；默认仍�?33 的主�?
    val compatMinSdk = providers.gradleProperty("compatMinSdk").orNull?.toIntOrNull()

    defaultConfig {
        applicationId = "dev.ghr.wristagent"
        minSdk = compatMinSdk ?: 33
        targetSdk = 37
        manifestPlaceholders["wearableLibRequired"] = (compatMinSdk == null).toString()
        versionCode = 355
        versionName = "0.0.0.317"
        // 任何密钥都不参与构建：API key 只能由用户在应用设置里填，进 SharedPreferences�?
        buildConfigField("String", "DEEPSEEK_API_KEY", "\"\"")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            isMinifyEnabled = true
            // 少了这一行，isMinifyEnabled = true 只会�?AGP 默认规则 —�?仓库里那�?
            // proguard-rules.pro（coroutines ServiceLoader / Shizuku / AIDL �?keep�?*根本没生�?*�?
            // 这是 2026-11-17 全量审查（tests-build）抓出来的：配置写了、文件在、就是没接上�?
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    useLibrary("wear-sdk")
    buildFeatures {
        compose = true
        buildConfig = true
        // Shizuku UserService �?IUserService �?AIDL 生成 Stub，AGP 8+ 默认关闭该开关�?
        aidl = true
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    testOptions {
        // 单测直接构�?Application/AndroidViewModel：框架方法返回默认值而不是抛 Stub!
        unitTests.isReturnDefaultValues = true
        // Robolectric 要读 res/（Compose 语义里的中文文案全在 strings_settings.xml�?
        unitTests.isIncludeAndroidResources = true
        // Robolectric 运行时会自己�?Maven �?android-all（~200MB）；本机这个下载器连不上�?
        // 于是改成离线读本地目录，jar 由脚本预置（不在仓库里）�?
        //
        // 关键�?*目录不存在就别设离线**。CI（GitHub �?ubuntu-latest）没�?D 盘，
        // 写死这套属性会�?Robolectric 找不�?android-all �?所�?Robolectric 用例全红�?
        // 而本机行为完全不变（目录�?�?照旧离线、不下载）�?
        val robolectricDeps = file(
            providers.gradleProperty("robolectricDepsDir").getOrElse("D:/gradle-home/robolectric-deps")
        )
        unitTests.all { test ->
            if (robolectricDeps.isDirectory) {
                test.systemProperty("robolectric.offline", "true")
                test.systemProperty("robolectric.dependency.dir", robolectricDeps.absolutePath)
            }
        }
        // 实测�?maxParallelForks = 4�?0.3s �?1 fork 51.3s，差 2%（噪声内）�?
        // 原因很朴�?—�?1295 条测试真正执行只占约 10s，剩�?40s 是编译�?
        // 既然零收益，�?简洁优�?不引入这条配置�?
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.splashscreen)
    debugImplementation(libs.androidx.wear.tooling.preview)
    implementation(libs.compose.material3)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.play.services.wearable)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation(libs.nanohttpd)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // Robolectric：JVM 上渲�?Compose，让"控件点了到底有没有变"不必等真�?
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}