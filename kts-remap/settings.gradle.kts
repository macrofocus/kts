// kts-remap is its own build so that other builds can take its Gradle plugin through includeBuild: kts (for jtsCompat)
// and the Macrofocus superproject (for the libraries compiled against JTS)
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
    // The version of com.vanniktech.maven.publish of kts (../gradle.properties), which this build shares
    val mavenPublishVersion = java.util.Properties().apply {
        settingsDir.resolve("../gradle.properties").inputStream().use { load(it) }
    }.getProperty("mavenPublishVersion")
    plugins {
        id("com.vanniktech.maven.publish.base") version mavenPublishVersion
    }
}
rootProject.name = "kts-remap"
