/*
 * Copyright (c) 2026 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
// What the published modules of kts (kts-core, kts-kotlin, kts-remap) share when kts publishes them itself (README.md,
// "Publishing"): the POM that Maven Central requires (name, description, URL, licences, developers, SCM), the
// repository of Macrofocus (maven.macrofocus.com, named "macrofocus"), and the signing through gpg. Applied by the
// root build.gradle.kts to kts-core and kts-kotlin, and by kts-remap to itself, after com.vanniktech.maven.publish.base,
// which adds Maven Central (publishToMavenCentral) and signs every publication. The Macrofocus superproject, which
// builds kts-core and kts-kotlin as its own projects, does not apply it: it publishes them to maven.macrofocus.com
// with its own POM (the same licences and SCM) and never to Maven Central.
import java.util.Properties

// From local.properties of the superproject, or else from the Gradle properties (~/.gradle/gradle.properties)
val superprojectLocal = Properties().apply {
    val f = rootDir.resolve(if (rootProject.name == "kts-remap") "../../local.properties" else "../local.properties")
    if (f.isFile) f.inputStream().use { load(it) }
}
fun secret(name: String): String? = superprojectLocal[name] as String? ?: providers.gradleProperty(name).orNull

configure<PublishingExtension> {
    repositories {
        // ./gradlew publishAllPublicationsToMacrofocusRepository
        maven("https://maven.macrofocus.com/releases") {
            name = "macrofocus"
            credentials {
                username = secret("reposilite.user")
                password = secret("reposilite.password")
            }
        }
    }
    publications.withType<MavenPublication>().configureEach {
        val publication = this
        pom {
            name.set(provider { publication.artifactId })
            description.set(provider { project.description })
            url.set("https://kts.macrofocus.org/")
            inceptionYear.set("2022")
            licenses {
                license {
                    name.set("Eclipse Public License 2.0")
                    url.set("https://www.eclipse.org/legal/epl-2.0/")
                    distribution.set("repo")
                }
                license {
                    name.set("Eclipse Distribution License 1.0")
                    url.set("https://www.eclipse.org/org/documents/edl-v10.php")
                    distribution.set("repo")
                }
            }
            organization {
                name.set("Macrofocus GmbH")
                url.set("https://www.macrofocus.com/")
            }
            developers {
                developer {
                    id.set("macrofocus")
                    name.set("Macrofocus GmbH")
                    email.set("info@macrofocus.com")
                    organization.set("Macrofocus GmbH")
                    organizationUrl.set("https://www.macrofocus.com/")
                }
                developer {
                    id.set("luc.girardin")
                    name.set("Luc Girardin")
                    url.set("https://www.girardin.org/luc/")
                    organization.set("Macrofocus GmbH")
                    organizationUrl.set("https://www.macrofocus.com/")
                }
            }
            scm {
                url.set("https://github.com/macrofocus/kts")
                connection.set("scm:git:https://github.com/macrofocus/kts.git")
                developerConnection.set("scm:git:ssh://git@github.com/macrofocus/kts.git")
            }
        }
    }
}

// The key: in memory (signingInMemoryKey, signingInMemoryKeyPassword, as a CI would give them through
// ORG_GRADLE_PROJECT_ variables), which com.vanniktech.maven.publish reads itself; else through gpg, with Gradle's own
// properties signing.gnupg.keyName, .passphrase and .homeDir (~/.gradle/gradle.properties: the key "Macrofocus GmbH
// (Maven Central)" of ~/.macrofocus/signing/gpg). Without either, the publications are not signed, which Maven Central
// refuses but maven.macrofocus.com and mavenLocal accept.
plugins.withId("signing") {
    val inMemory = providers.gradleProperty("signingInMemoryKey").isPresent
    val gpg = providers.gradleProperty("signing.gnupg.keyName").isPresent
    configure<SigningExtension> {
        if (!inMemory && gpg) useGpgCmd()
        isRequired = inMemory || gpg
    }
}
