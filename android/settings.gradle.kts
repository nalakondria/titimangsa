val hasSdk = System.getenv("ANDROID_HOME") != null || System.getenv("ANDROID_SDK_ROOT") != null ||
    file("local.properties").takeIf { it.exists() }?.readText()?.contains("sdk.dir") == true

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (hasSdk) google()
        mavenCentral()
    }
}
rootProject.name = "titimangsa"
include(":core")

// The Android app needs the Android SDK. Without one (e.g. a plain JVM box)
// only the pure-Kotlin calendar core is built and tested.
if (hasSdk) include(":app")
