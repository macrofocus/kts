/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
// A CycloneDX SBOM (software bill of materials, JSON, CycloneDX 1.6) published beside every Maven publication of the
// project, as its artifact with the classifier "cyclonedx" (kts-core-jvm-0.31.0-cyclonedx.json), signed with the rest.
// Its users (manufacturers under the EU Cyber Resilience Act from 11 December 2027) then take the dependencies of KTS
// or MOLAP from it instead of working them out. Each publication gets its own, since the targets of Kotlin
// Multiplatform depend on different things: the dependencies that publication brings to its users and nothing of the
// build (Dokka, the compilers, the tests), which the plugin's own cyclonedxDirectBom would list, as it reads every
// configuration:
//   kotlinMultiplatform (the root module)   metadataCompileClasspath, the dependencies of commonMain
//   jvm, js, wasmJs (and androidJvm)        <target>RuntimeClasspath
//   the native targets (iosArm64...)        <target>CompileKlibraries (a klib has no runtime classpath)
//   a Java project (kts-remap)              runtimeClasspath
// The SBOMs describe the artifacts as built: a library jar or klib is published as Gradle makes it, so their hashes and
// those of the dependencies stay right (no shading, no signing of the binaries, no shrinking).
//
// ./gradlew :kts-core:cyclonedxPublicationBoms writes them all (build/reports/cyclonedx-publications/<publication>.json);
// publishing runs them. Set by the project before it applies this script (extra properties), all optional:
//   sbomLicenseExpression   an SPDX licence expression ("EPL-2.0 OR BSD-3-Clause")
//   sbomLicenseName         else the name of the licence (a commercial one), with sbomLicenseUrl
//   sbomWebsite             the site of the library
//   sbomVcs                 its public repository (else none: the plugin would give the remote of the local clone)
// The same file is in the Macrofocus superproject (gradle/sbom.gradle.kts, for MOLAP and its build of KTS): keep the
// two the same.
import org.cyclonedx.gradle.CyclonedxDirectTask
import org.cyclonedx.model.Component
import org.cyclonedx.model.ExternalReference
import org.cyclonedx.model.License
import org.cyclonedx.model.LicenseChoice
import org.cyclonedx.model.OrganizationalEntity
import org.cyclonedx.model.license.Expression

buildscript {
    repositories {
        gradlePluginPortal()
    }
    dependencies {
        classpath("org.cyclonedx:cyclonedx-gradle-plugin:3.6.1")
    }
}

apply<org.cyclonedx.gradle.CyclonedxPlugin>()

fun setting(name: String): String? = if (extra.has(name)) extra[name]?.toString() else null
val licenseExpression = setting("sbomLicenseExpression")
val licenseName = setting("sbomLicenseName")
val licenseUrl = setting("sbomLicenseUrl")
val website = setting("sbomWebsite")
val vcs = setting("sbomVcs")

// The configuration whose dependencies a publication brings to its users
fun configurationOf(publication: String): String = when {
    publication == "kotlinMultiplatform" -> "metadataCompileClasspath"
    configurations.findByName("${publication}RuntimeClasspath") != null -> "${publication}RuntimeClasspath"
    configurations.findByName("${publication}CompileKlibraries") != null -> "${publication}CompileKlibraries"
    else -> "runtimeClasspath"
}

fun CyclonedxDirectTask.describe(artifactId: Provider<String>, configuration: Provider<String>) {
    includeConfigs.set(configuration.map { listOf(Regex.escape(it)) })
    testConfigs.set(emptyList())
    failOnUnresolvedDependencies.set(true)
    componentName.set(artifactId)
    componentDescription.set(provider { project.description })
    projectType.set(Component.Type.LIBRARY)
    includeBuildSystem.set(false)
    organizationalEntity.set(OrganizationalEntity().apply {
        name = "Macrofocus GmbH"
        urls = listOf("https://www.macrofocus.com/")
    })
    if (licenseExpression != null || licenseName != null) {
        licenseChoice.set(LicenseChoice().apply {
            if (licenseExpression != null) {
                expression = Expression(licenseExpression)
            } else {
                addLicense(License().apply {
                    name = licenseName
                    url = licenseUrl
                })
            }
        })
    }
    externalReferences.set(listOfNotNull(
        website?.let { ExternalReference().apply { type = ExternalReference.Type.WEBSITE; url = it } },
        vcs?.let { ExternalReference().apply { type = ExternalReference.Type.VCS; url = it } },
    ))
    xmlOutput.unsetConvention()
}

// The plugin names the projects of the build (this one and those it depends on, kts-core for kts-kotlin) by the
// project's name with a qualifier project_path=:kts-core that means nothing outside the build: they become the
// artifacts that the users of this publication get, the same target's (kts-core-jvm for kts-kotlin-jvm). A lambda that
// refers to nothing of the script, so that the configuration cache can keep the tasks' actions
val publishedNames: (File, String, String) -> Unit = { file, projectName, artifactId ->
    val suffix = artifactId.removePrefix(projectName)
    @Suppress("UNCHECKED_CAST")
    val bom = groovy.json.JsonSlurper().parse(file) as MutableMap<String, Any?>
    val renamed = mutableMapOf<String, String>()
    fun rename(component: MutableMap<String, Any?>) {
        val purl = component["purl"] as String?
        if (purl == null || !purl.contains("?project_path=")) return
        val name = component["name"] as String
        val published = if (name.endsWith(suffix)) name else name + suffix
        val newPurl = purl.substringBefore('?').replace("/$name@", "/$published@")
        component["name"] = published
        component["purl"] = newPurl
        (component["bom-ref"] as String?)?.let { renamed[it] = newPurl }
        component["bom-ref"] = newPurl
    }
    @Suppress("UNCHECKED_CAST")
    (bom["metadata"] as MutableMap<String, Any?>?)?.get("component")?.let { rename(it as MutableMap<String, Any?>) }
    @Suppress("UNCHECKED_CAST")
    (bom["components"] as List<MutableMap<String, Any?>>?)?.forEach { rename(it) }
    @Suppress("UNCHECKED_CAST")
    (bom["dependencies"] as List<MutableMap<String, Any?>>?)?.forEach { dependency ->
        dependency["ref"] = renamed[dependency["ref"]] ?: dependency["ref"]
        (dependency["dependsOn"] as List<String>?)?.let { refs -> dependency["dependsOn"] = refs.map { renamed[it] ?: it } }
    }
    file.writeText(groovy.json.JsonOutput.prettyPrint(groovy.json.JsonOutput.toJson(bom)) + "\n")
}

val publicationBoms = tasks.register("cyclonedxPublicationBoms") {
    group = "reporting"
    description = "Writes the CycloneDX SBOM of every Maven publication (gradle/sbom.gradle.kts)"
}

plugins.withId("maven-publish") {
    configure<PublishingExtension> {
        publications.withType<MavenPublication>().configureEach {
            val publication = this
            // The markers of the Gradle plugins are a POM each, with no code
            if (publication.name.endsWith("PluginMarkerMaven")) return@configureEach
            val task = tasks.register<CyclonedxDirectTask>("cyclonedx${publication.name.replaceFirstChar { it.uppercase() }}Bom") {
                group = "reporting"
                description = "Writes the CycloneDX SBOM of the ${publication.name} publication"
                describe(provider { publication.artifactId }, provider { configurationOf(publication.name) })
                jsonOutput.set(layout.buildDirectory.file("reports/cyclonedx-publications/${publication.name}.json"))
                val projectName = project.name
                val artifactId = provider { publication.artifactId }
                val bom = jsonOutput
                val rewrite = publishedNames
                doLast { rewrite(bom.get().asFile, projectName, artifactId.get()) }
            }
            publicationBoms.configure { dependsOn(task) }
            publication.artifact(task.flatMap { it.jsonOutput }) {
                classifier = "cyclonedx"
                extension = "json"
                builtBy(task)
            }
        }
    }
}
