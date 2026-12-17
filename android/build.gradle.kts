// Plugins are put on the classpath here, not via `plugins {}` aliases, so the
// Android Gradle plugin is only resolved when an Android SDK is present.
buildscript {
    val hasSdk = System.getenv("ANDROID_HOME") != null || System.getenv("ANDROID_SDK_ROOT") != null ||
        file("local.properties").takeIf { it.exists() }?.readText()?.contains("sdk.dir") == true
    repositories {
        if (hasSdk) google()
        mavenCentral()
        gradlePluginPortal()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.get()}")
        classpath("org.jetbrains.kotlin:compose-compiler-gradle-plugin:${libs.versions.kotlin.get()}")
        if (hasSdk) classpath("com.android.tools.build:gradle:${libs.versions.agp.get()}")
    }
}
