import com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinMultiplatform
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import com.vanniktech.maven.publish.SourcesJar

plugins {
    kotlin("multiplatform") apply false
    id("com.android.kotlin.multiplatform.library") version "9.1.0" apply false
    id("org.jetbrains.dokka") apply false
    id("io.github.ben-manes.versions")
    id("com.vanniktech.maven.publish.base") apply false
}
group = "org.macrofocus"
version = "2027.0.0"
tasks.withType<DependencyUpdatesTask> {
    // kts-core's JTS sources come from a GitHub tag archive, which lists no versions; their version is jts-core's
    filterConfigurations = Spec { it.name != "jtsCompatSource" }
}
repositories {
    mavenCentral()
}

// Publishing kts-core and kts-kotlin (README.md, "Publishing"; kts-remap configures itself the same way): to Maven
// Central with ./gradlew publishToMavenCentral (a deployment to check and publish in the Central Portal), to
// maven.macrofocus.com with ./gradlew publishAllPublicationsToMacrofocusRepository. Every target, with a
// sources jar and a javadoc jar, all of them signed (gradle/publishing.gradle.kts). The API reference of Dokka is in the
// javadoc jar of the root publication alone (kts-core, kts-kotlin); those of the platforms have a README that leads to it:
// a copy in each was 150 of the 197 MB of 2027.0.0, over the size that Maven Central allows a publisher per month. Only in
// this build: the Macrofocus superproject builds kts-core and kts-kotlin as its own projects without this.
val publishedDescriptions = mapOf(
    "kts-core" to "The JTS Topology Suite ported to Kotlin Multiplatform, in org.macrofocus.kts with the subpackages " +
        "and class names of JTS: the geometry model, predicates, overlay, buffers, measures, simplification, validity, " +
        "spatial indexes, triangulation, coverages and the readers and writers of WKT, WKB and GeoJSON",
    "kts-kotlin" to "Kotlin extensions to kts-core: a DSL to build geometries, operators, allocation-free spatial " +
        "indexes and locators, spatial joins and bulk operations on coroutines and flows, geography on the sphere, " +
        "GeoJSON and kotlinx.serialization",
)
subprojects {
    val publishedDescription = publishedDescriptions[name] ?: return@subprojects
    description = publishedDescription
    apply(plugin = "com.vanniktech.maven.publish.base")
    configure<MavenPublishBaseExtension> {
        publishToMavenCentral(automaticRelease = false)
        signAllPublications()
    }
    // Once both plugins are applied (Dokka's task is looked up when the javadoc jar is made)
    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        pluginManager.withPlugin("org.jetbrains.dokka") {
            configure<MavenPublishBaseExtension> {
                configure(KotlinMultiplatform(javadocJar = JavadocJar.Empty(), sourcesJar = SourcesJar.Sources()))
            }
            // One jar task per publication, named after it
            tasks.withType<com.vanniktech.maven.publish.tasks.JavadocJar>().configureEach {
                if (name.startsWith("kotlinMultiplatform")) from(tasks.named("dokkaGeneratePublicationHtml"))
                else from(rootProject.file("gradle/javadoc/README.txt"))
            }
        }
    }
    apply(from = rootProject.file("gradle/publishing.gradle.kts"))
    // The CycloneDX SBOM of each publication, published beside it (classifier cyclonedx). EDL 1.0 is the BSD 3-Clause
    // licence, which SPDX names so
    extra["sbomLicenseExpression"] = "EPL-2.0 OR BSD-3-Clause"
    extra["sbomWebsite"] = "https://kts.macrofocus.org/"
    extra["sbomVcs"] = "https://github.com/macrofocus/kts"
    apply(from = rootProject.file("gradle/sbom.gradle.kts"))
}
