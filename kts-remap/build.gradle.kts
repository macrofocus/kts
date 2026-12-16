/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
// Rewrites bytecode compiled against JTS (org.locationtech.jts) so that it runs on KTS (org.macrofocus.kts): a library
// (JtsRemapper), a command line (java -jar kts-remap.jar in.jar out.jar) and a Gradle plugin (org.macrofocus.kts-remap)
// with the artifact transform. In Java, with ASM as its only dependency, so that the plugin brings no Kotlin standard
// library of its own into Gradle, and nothing from Macrofocus besides KTS
import java.util.Properties

plugins {
    `java-gradle-plugin`
    `maven-publish`
}

group = "org.macrofocus"
version = "0.30.0"
description = "Rewrites bytecode compiled against JTS (org.locationtech.jts) so that it runs on KTS (org.macrofocus.kts)"

repositories {
    mavenCentral()
}

java {
    withSourcesJar()
}
tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
    options.encoding = "UTF-8"
}

val asmVersion = "9.11.1"
dependencies {
    implementation("org.ow2.asm:asm:$asmVersion")
    implementation("org.ow2.asm:asm-commons:$asmVersion")
    testImplementation(platform("org.junit:junit-bom:5.14.5"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

gradlePlugin {
    plugins {
        create("ktsRemap") {
            id = "org.macrofocus.kts-remap"
            implementationClass = "org.macrofocus.kts.remap.gradle.KtsRemapPlugin"
            displayName = "KTS remap"
            description = project.description
        }
    }
}

tasks.jar {
    manifest {
        attributes("Main-Class" to "org.macrofocus.kts.remap.Main", "Automatic-Module-Name" to "org.macrofocus.kts.remap")
    }
}

tasks.test {
    useJUnitPlatform()
}

// The command line on its own (java -jar kts-remap-<version>-cli.jar in.jar out.jar): the jar with ASM inside, published
// beside the library, whose ASM stays an ordinary dependency
val cliJar by tasks.registering(Jar::class) {
    archiveClassifier.set("cli")
    manifest.from(tasks.jar.get().manifest)
    from(sourceSets.main.map { it.output })
    from(configurations.runtimeClasspath.map { classpath -> classpath.map { zipTree(it) } }) {
        exclude("META-INF/*.SF", "META-INF/*.RSA", "META-INF/*.DSA", "META-INF/*.EC", "module-info.class", "META-INF/versions/*/module-info.class")
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}
tasks.assemble { dependsOn(cliJar) }

// From local.properties of the superproject, or else from the Gradle properties (~/.gradle/gradle.properties), as the
// publications of kts-core and kts-kotlin
val superprojectLocal = Properties().apply {
    val f = rootDir.resolve("../../local.properties")
    if (f.isFile) f.inputStream().use { load(it) }
}
publishing {
    repositories {
        maven("https://maven.macrofocus.com/releases") {
            credentials {
                username = superprojectLocal["reposilite.user"] as String? ?: providers.gradleProperty("reposilite.user").orNull
                password = superprojectLocal["reposilite.password"] as String? ?: providers.gradleProperty("reposilite.password").orNull
            }
        }
    }
    publications.withType<MavenPublication>().matching { it.name == "pluginMaven" }.configureEach {
        artifact(cliJar)
    }
    publications.withType<MavenPublication>().configureEach {
        pom {
            url.set("https://kts.macrofocus.com/")
            licenses {
                license {
                    name.set("Eclipse Public License 2.0")
                    url.set("https://www.eclipse.org/legal/epl-v20.html")
                }
                license {
                    name.set("Eclipse Distribution License 1.0")
                    url.set("https://www.eclipse.org/org/documents/edl-v10.php")
                }
            }
            organization {
                name.set("Macrofocus GmbH")
                url.set("https://www.macrofocus.com/")
            }
            scm {
                url.set("https://github.com/macrofocus/kts")
            }
        }
    }
}
