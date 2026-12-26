// 최상위 빌드 파일. 플러그인 버전은 gradle/libs.versions.toml에서만 정한다.
// AGP 9는 Kotlin 컴파일을 내장하므로 org.jetbrains.kotlin.android 플러그인은 쓰지 않는다.
// Kotlin 버전은 compose 플러그인에 적힌 버전으로 맞춰진다(안드로이드 공식 안내).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}
