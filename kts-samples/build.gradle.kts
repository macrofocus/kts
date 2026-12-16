/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */

// The samples of the KTS Developer Guide (src/docs/asciidoc, served at kts.macrofocus.com/documentation/), which includes
// them by their tags: Kotlin in commonTest, run on the JVM, in Node (JS and Wasm) and natively; Java in jvmTest. Not
// published. The other JVM languages are in kts-samples-jvm.
plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization") version "2.5.0"
}
// No dependency on anything from Macrofocus but KTS (checkStandalone)
apply(from = file("../gradle/standalone.gradle.kts"))
repositories {
    mavenCentral()
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            freeCompilerArgs.add("-Xjdk-release=17")
        }
    }
    js {
        browser {
            testTask { enabled = false }
        }
        nodejs()
    }
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        nodejs()
    }
    macosArm64()
    linuxX64()

    sourceSets {
        commonMain {
            dependencies {
                implementation(project(":kts-core"))
                implementation(project(":kts-kotlin"))
            }
        }
        commonTest {
            dependencies {
                implementation(kotlin("test"))
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${project.property("coroutinesVersion")}")
            }
        }
        // The samples of the platforms (jsMain, nativeMain) see kts-core only when it is their own dependency too:
        // commonMain has no source
        jsMain {
            dependencies {
                implementation(project(":kts-core"))
            }
        }
        nativeMain {
            dependencies {
                implementation(project(":kts-core"))
            }
        }
        jvmTest {
            dependencies {
                implementation(kotlin("test-junit"))
            }
        }
    }
}

// The Java sample of the guide (src/jvmTest/java) at the release of the Kotlin code
tasks.withType<JavaCompile>().configureEach { options.release.set(17) }
