import com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask

plugins {
    kotlin("multiplatform") apply false
    id("com.android.kotlin.multiplatform.library") version "9.1.0" apply false
    id("org.jetbrains.dokka") apply false
    id("io.github.ben-manes.versions")
}
group = "org.macrofocus"
version = "0.30.0"
tasks.withType<DependencyUpdatesTask> {
    // kts-core's JTS sources come from a GitHub tag archive, which lists no versions; their version is jts-core's
    filterConfigurations = Spec { it.name != "jtsCompatSource" }
}
repositories {
    mavenCentral()
}
