plugins {
    id("com.android.library")
}

android {
    namespace = "com.swordfish.lemuroid.ext"
}

dependencies {
    implementation(project(":retrograde-util"))
    implementation(project(":retrograde-app-shared"))

    implementation(deps.libs.retrofit)
    implementation(deps.libs.okHttp3)
    implementation(deps.libs.androidx.ktx.core)
    implementation(deps.libs.kotlinxCoroutinesAndroid)
}
