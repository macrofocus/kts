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
import com.vanniktech.maven.publish.GradlePlugin
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar

plugins {
    `java-gradle-plugin`
    `maven-publish`
    // Maven Central; its version is mavenPublishVersion of ../gradle.properties (settings.gradle.kts)
    id("com.vanniktech.maven.publish.base")
}

group = "org.macrofocus"
version = "0.31.0"
description = "Rewrites bytecode compiled against JTS (org.locationtech.jts) so that it runs on KTS (org.macrofocus.kts)"

repositories {
    mavenCentral()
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

// Published as kts-core and kts-kotlin (../README.md, "Publishing"): to Maven Central with ./gradlew
// publishToMavenCentral, to maven.macrofocus.com with ./gradlew publishAllPublicationsToMacrofocusRepository; the POM,
// the repository of Macrofocus and the signing from ../gradle/publishing.gradle.kts. The library with its sources, its
// Javadoc and the -cli jar, and the marker of the plugin.
mavenPublishing {
    configure(GradlePlugin(javadocJar = JavadocJar.Javadoc(), sourcesJar = SourcesJar.Sources()))
    publishToMavenCentral(automaticRelease = false)
    signAllPublications()
}
publishing {
    publications.withType<MavenPublication>().matching { it.name == "pluginMaven" }.configureEach {
        artifact(cliJar)
    }
}
apply(from = rootDir.resolve("../gradle/publishing.gradle.kts"))
// The CycloneDX SBOM of the library (pluginMaven: ASM, which the -cli jar bundles), published beside it
extra["sbomLicenseExpression"] = "EPL-2.0 OR BSD-3-Clause"
extra["sbomWebsite"] = "https://kts.macrofocus.org/"
extra["sbomVcs"] = "https://github.com/macrofocus/kts"
apply(from = rootDir.resolve("../gradle/sbom.gradle.kts"))
