import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// ---- 서명 키 (TRD.md 6장 규칙 1) ----
// 디버그 빌드도 내 키로 서명한다. 키 파일과 비밀번호는 저장소 밖(keystore.properties, .gitignore 대상)에 둔다.
// 파일이 없으면 안드로이드 기본 디버그 키로 서명될 수 있으므로 빌드를 멈춘다.
val keystoreProps = Properties().also { props ->
    val f = rootProject.file("keystore.properties")
    check(f.exists()) {
        "keystore.properties가 없습니다. 서명 키를 PC 밖 보관 장소에서 저장소 루트로 복사하세요(TRD.md 6장 규칙 1). " +
            "기본 디버그 키로 설치하면 나중에 덮어 설치가 안 됩니다."
    }
    f.inputStream().use { props.load(it) }
}

android {
    namespace = "kr.biho.matjip"
    // Android 17은 37.0/37.1/37.2처럼 작은 버전이 있다. 2026-12 Compose·Coil 안정판이 37.1 이상을 요구해 37.2로 컴파일한다.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "kr.biho.matjip"   // 설치 후 바꾸면 다른 앱이 되어 기록이 이어지지 않는다(TRD.md 5장)
        minSdk = 29                         // Android 10 이상
        targetSdk = 36                      // 실행 동작 기준. 컴파일 SDK와 따로 올린다
        versionCode = 1
        versionName = "0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("matjip") {
            storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("matjip")
        }
        release {
            signingConfig = signingConfigs.getByName("matjip")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

// Room 스키마를 app/schemas/에 기록해 커밋한다(TRD.md 6장 규칙 3).
room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room3.runtime)
    implementation(libs.androidx.sqlite.bundled)   // Room 3은 드라이버가 필수. 폰 버전과 무관하게 같은 SQLite를 쓴다
    ksp(libs.androidx.room3.compiler)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.exifinterface)
    implementation(libs.coil.compose)   // 네트워크 모듈 없음(TRD.md 2장)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    // 폰에서 도는 시험: DB 왕복, 마이그레이션
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.room3.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
