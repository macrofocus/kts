/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */

// The benchmarks of kts.macrofocus.org: one harness in commonMain, run on the JVM (against kts-core and, with the same
// class files moved back to the packages of JTS, against the official jts-core jar), on Node (Kotlin/JS and Kotlin/Wasm)
// and natively. Not published. See README.md for the data and for the Python side (polars-st and Shapely).
plugins {
    kotlin("multiplatform")
    // benchmarkJts: the benchmarks moved back to the packages of JTS
    id("org.macrofocus.kts-remap")
}
// No dependency on anything from Macrofocus but KTS (checkStandalone)
apply(from = file("../gradle/standalone.gradle.kts"))
repositories {
    mavenCentral()
}

val jtsVersion = "1.20.0"
val jts: Configuration by configurations.creating

dependencies {
    jts("org.locationtech.jts:jts-core:$jtsVersion")
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            freeCompilerArgs.add("-Xjdk-release=17")
        }
    }
    js {
        nodejs()
        binaries.executable()
    }
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        nodejs()
        binaries.executable()
    }
    macosArm64 {
        binaries.executable {
            entryPoint = "org.macrofocus.kts.benchmarks.main"
        }
    }
    linuxX64 {
        binaries.executable {
            entryPoint = "org.macrofocus.kts.benchmarks.main"
        }
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(project(":kts-core"))
                implementation(project(":kts-kotlin"))
            }
        }
    }
}

val dataDir = providers.gradleProperty("kts.benchmark.data").orElse(layout.projectDirectory.dir("data").asFile.path)
val rounds = providers.gradleProperty("kts.benchmark.rounds").orElse("5")

fun benchArgs(implementation: String, mode: String) = listOf(dataDir.get(), implementation, mode, rounds.get())

val jvmJar = tasks.named<Jar>("jvmJar")
val jvmRuntime = configurations.named("jvmRuntimeClasspath")

// KTS on the JVM: kts-core and the Kotlin extensions
tasks.register<JavaExec>("benchmarkKtsJvm") {
    group = "benchmark"
    dependsOn(jvmJar)
    classpath = files(jvmJar) + jvmRuntime.get()
    mainClass.set("org.macrofocus.kts.benchmarks.Benchmarks")
    maxHeapSize = "8g"
    argumentProviders.add(CommandLineArgumentProvider { benchArgs("KTS (JVM)", "all") })
}

// The same benchmarks against the official jts-core jar instead of kts-core: the class files, compiled against KTS
// (org.macrofocus.kts), moved back to the packages of JTS by kts-remap
val jvmJarForJts = tasks.register("jvmJarForJts") {
    val input = jvmJar.flatMap { it.archiveFile }
    val output = layout.buildDirectory.file("libs/kts-benchmarks-jvm-for-jts.jar")
    inputs.file(input)
    outputs.file(output)
    doLast {
        org.macrofocus.kts.remap.JtsRemapper.ktsToJts().remapJar(input.get().asFile.toPath(), output.get().asFile.toPath())
    }
}
tasks.register<JavaExec>("benchmarkJts") {
    group = "benchmark"
    classpath = files(jvmJarForJts) + jvmRuntime.get().filter { !it.name.startsWith("kts-") } + jts
    mainClass.set("org.macrofocus.kts.benchmarks.Benchmarks")
    maxHeapSize = "8g"
    argumentProviders.add(CommandLineArgumentProvider { benchArgs("JTS $jtsVersion (JVM)", "core") })
}
