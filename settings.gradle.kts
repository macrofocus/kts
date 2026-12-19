pluginManagement {
    // org.macrofocus.kts-remap, for jtsCompat of kts-core
    includeBuild("kts-remap")
    repositories {
        mavenCentral()
        gradlePluginPortal()
        google()
    }

    val kotlinVersion: String by settings
    val dokkaVersion: String by settings
    val versionsVersion: String by settings
    val mavenPublishVersion: String by settings

    plugins {
        kotlin("multiplatform") version kotlinVersion apply false
        id("org.jetbrains.dokka") version dokkaVersion apply false
        id("io.github.ben-manes.versions") version versionsVersion apply false
        // Maven Central (build.gradle.kts, README.md "Publishing")
        id("com.vanniktech.maven.publish.base") version mavenPublishVersion apply false
    }
}

rootProject.name = "kts"
include("kts-core")
include("kts-kotlin")
// The API reference of kts.macrofocus.com: kts-core and kts-kotlin in one Dokka publication (not published to Maven)
include("kts-api-reference")
// The benchmarks of kts.macrofocus.com (not published)
include("kts-benchmarks")
// The samples of the developer guide (not published)
include("kts-samples")
include("kts-samples-jvm")
