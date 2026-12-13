plugins { id("com.android.application") }
android {
 signingConfigs {
   getByName("debug") {
     storeFile = file(providers.gradleProperty("weradyusKeystore").getOrElse("../../signing/WeRadyus-dev.keystore"))
     storePassword = System.getenv("WERADYUS_STORE_PASSWORD")
     keyAlias = "weradyus"
     keyPassword = System.getenv("WERADYUS_KEY_PASSWORD")
   }
 }
 namespace = "com.trasys.weradyus"; compileSdk = 36
 defaultConfig { applicationId="com.trasys.weradyus"; minSdk=23; targetSdk=36; versionCode=47; versionName="0.191" }

}
dependencies {
 implementation("androidx.core:core-ktx:1.17.0")
 implementation("androidx.activity:activity:1.11.0")
 implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
 implementation("androidx.media3:media3-common:1.11.1")
 implementation("androidx.media3:media3-exoplayer:1.11.1")
 implementation("androidx.media3:media3-exoplayer-hls:1.11.1")
 implementation("androidx.media3:media3-session:1.11.1")
}
