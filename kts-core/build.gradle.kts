/*
 * Copyright (c) 2022 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
import java.security.MessageDigest

plugins {
    kotlin("multiplatform")
//    id("com.android.kotlin.multiplatform.library")
//    id("kotlin-android-extensions")
    id("maven-publish")
    // The API reference of kts.macrofocus.org, which kts-api-reference aggregates
    id("org.jetbrains.dokka")
    // jtsCompat: JTS's tests remapped to KTS
    id("org.macrofocus.kts-remap")
}
// No dependency on anything from Macrofocus but KTS (checkStandalone)
apply(from = file("../gradle/standalone.gradle.kts"))
val ktsTargetAndroid = (project.findProperty("ktsTargetAndroid") as String?)?.toBoolean() ?: false
val ktsTargetiOS = (project.findProperty("ktsTargetiOS") as String?)?.toBoolean() ?: false
repositories {
    gradlePluginPortal()
    google()
    mavenCentral()
}
group = "org.macrofocus"
version = "0.31.0"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    // The public API in api/ (the JVM's and the klibs' of every target), checked by the check task: a change to it shows
    // in the dump, which ./gradlew updateKotlinAbi updates (with the iOS targets, on by default in kts) (README.md, "Building and testing")
    // Only with the iOS targets, which the dumps list: the Macrofocus superproject, which builds this module without them
    // unless asked, does not check it
    if (ktsTargetiOS) {
        @OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)
        abiValidation()
    }
    // Built with the JDK Gradle runs on, as the rest of the Macrofocus build, against the API of Java 17: in later JDKs
    // java.util.EnumSet is sealed, which the actual typealias of the abstract expect class EnumSet cannot be
    jvm() {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            freeCompilerArgs.add("-Xjdk-release=17")
        }
        if(!ktsTargetAndroid) {
    //        withJava()
        }
    }
    js {
        binaries.library()
        useEsModules()
        browser {

        }
    }
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        binaries.library()
        browser()
        nodejs()
    }
    if(ktsTargetAndroid) {
        androidTarget()
    }
    // iOS and iPadOS: the device and the simulator of Apple silicon, in the native source sets (nativeAndWasmMain)
    if(ktsTargetiOS) {
        iosArm64()
        iosSimulatorArm64()
    }

    // Share the pure-Kotlin actual declarations between the native and wasm targets
    applyDefaultHierarchyTemplate {
        common {
            group("nativeAndWasm") {
                group("native")
                withWasmJs()
            }
        }
    }

    linuxX64()
    linuxArm64()
    macosArm64()
    mingwX64()

    sourceSets {
        val commonMain = getByName("commonMain") {
            dependencies {
                implementation(kotlin("stdlib-common"))
            }
        }
        val commonTest = getByName("commonTest") {
            dependencies {
                implementation(kotlin("test-common"))
                implementation(kotlin("test-annotations-common"))
            }
        }
        val jvmMain = getByName("jvmMain") {
            dependencies {
                implementation(kotlin("stdlib-jdk8"))
            }
        }
        val jvmTest = getByName("jvmTest") {
            dependencies {
                implementation(kotlin("test-junit"))
            }
        }
        val jsMain = getByName("jsMain") {
            dependencies {
                implementation(kotlin("stdlib-js"))
            }
        }
        val jsTest = getByName("jsTest") {
            dependencies {
                implementation(kotlin("test-js"))
            }
        }

//        val macosMain = getByName("macosMain")
//        val macosTest = getByName("macosTest")

//        val nativeMain = getByName("nativeMain")
//        val nativeTest = getByName("nativeTest")

        nativeMain {
//            dependsOn(commonMain)
        }

        nativeTest {
//            dependsOn(commonTest)
        }

        if(ktsTargetAndroid) {
            val androidMain = getByName("androidMain") {
                dependencies {
                    implementation(kotlin("stdlib-common"))
                }
            }
            val androidTest = getByName("androidTest") {
                dependencies {
                    implementation(kotlin("test-junit"))
                    implementation("junit:junit:4.13.2")
                }
            }
        }

        if(ktsTargetiOS) {
            val iosMain = getByName("iosMain")
            val iosTest = getByName("iosTest")
        }

//        iosX64Main { dependsOn(nativeMain) }
//        iosArm64Main { dependsOn(nativeMain) }
//        iosSimulatorArm64Main { dependsOn(nativeMain) }
        linuxX64Main {
//            dependsOn(nativeMain)
        }
        linuxArm64Main {
//            dependsOn(nativeMain)
        }
        macosArm64Main {
//            dependsOn(nativeMain)
        }
        mingwX64Main {
//            dependsOn(nativeMain)
        }

        // Tests (optional)
//        iosX64Test { dependsOn(nativeTest) }
//        iosArm64Test { dependsOn(nativeTest) }
//        iosSimulatorArm64Test { dependsOn(nativeTest) }
//        linuxX64Test { dependsOn(nativeTest) }
//        linuxArm64Test { dependsOn(nativeTest) }
//        macosArm64Test { dependsOn(nativeTest) }
//        mingwX64Test { dependsOn(nativeTest) }
    }

    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries {
            // Static library (.a)
            staticLib {
                baseName = "kts"  // Name of your library
            }

            // Shared library (.so, .dylib, .dll)
            sharedLib {
                baseName = "kts"
            }

            // Optional: For Apple (iOS/macOS) — produces .framework
            if (name.startsWith("ios") || name.startsWith("macos")) {
                framework {
                    baseName = "kts"
                    // embedBitcode("bitcode") // for iOS
                }
            }
        }
    }
}
if(ktsTargetAndroid) {
//    android {
//        compileSdkVersion(35)
//        sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
//        defaultConfig {
//            minSdkVersion(24)
//            targetSdkVersion(29)
//            versionCode = 1
//            versionName = "1.0"
//        }
//        buildTypes {
//            getByName("release") {
//                isMinifyEnabled = false
//            }
//        }
//    }
}
//val packForXcode = tasks.create("packForXcode")(Sync::class) {
//    group = "build"
//    val mode = System.getenv("CONFIGURATION") ?: "DEBUG"
//    val sdkName = System.getenv("SDK_NAME") ?: "iphonesimulator"
//    val targetName = "ios" + if (sdkName.startsWith("iphoneos")) "Arm64" else "X64"
//    val framework = kotlin.targets.getByName<KotlinNativeTarget>(targetName).binaries.getFramework(mode)
//    inputs.property("mode", mode)
//    dependsOn(framework.linkTask)
//    val targetDir = File(buildDir, "xcode-frameworks")
//    from({ framework.outputDirectory })
//    into(targetDir)
//}
//tasks.getByName("build").dependsOn(packForXcode)

// The module name of the JVM jar, for the module path (kts-kotlin also declares the package org.macrofocus.kts: the two
// jars cannot both be named modules there, only on the class path)
tasks.named<Jar>("jvmJar") {
    manifest { attributes("Automatic-Module-Name" to "org.macrofocus.kts") }
}

tasks.getByName("jvmTest") {
    val skipTestsProvider = project.hasProperty("isProduction")
    onlyIf("mySkipTests property is not set") {
        !skipTestsProvider
    }
}
tasks.named<Test>("jvmTest") {
    // JUnit 3 base classes without test methods (from the JTS test suite)
    exclude("**/OverlayNGTestCase.class")
    // Known JTS failures and performance/robustness stress tests: they also fail with jts-core
    exclude("test/jts/fail/**", "test/jts/perf/**")
}

// Compatibility with JTS, checked with JTS's own tests, as JTS publishes them, unchanged. Each suite runs twice: as
// compiled by JTS against jts-core $jtsVersion (the baseline), and remapped to KTS by kts-remap (the same artifact
// transform that lets libraries compiled against JTS, such as GeoTools, run on KTS) against kts-core:
// - the unit tests: org.locationtech.jts:jts-core:$jtsVersion:tests from Maven Central (JtsCompatRunner);
// - the XML conformance suite, every file of modules/tests/src/test/resources/testxml, with JTS's runner
//   (org.locationtech.jtstest, modules/tests/src/main/java), neither of them published: from the archive of the release
//   tag on GitHub, checked against its SHA-256 (JtsXmlCompatRunner);
// - the API: every public or protected class and member of jts-core, and the serialized form of its Serializable
//   classes, compared with KTS's (JtsApiCompat).
// A test that passes with jts-core and not with kts-core, or an API difference, fails jtsCompat unless
// jtsCompat-known.txt lists it, with the reason. Run with: ./gradlew :kts-core:jtsCompat
val jtsVersion = "1.20.0"
val jtsSourceSha256 = "2262ccc4a08991b163e331af54916c69c6fb2bc847c9c3dd2f9847d377a40e48"
// The package of KTS, which JTS's tests are remapped to
val ktsPackage = "org.macrofocus.kts"
ktsRemap.targetPackage.set(ktsPackage)

repositories {
    // The archive of a tag of github.com/locationtech/jts, as the module locationtech:jts:<tag>@zip
    exclusiveContent {
        forRepository {
            ivy("https://github.com/") {
                name = "GitHub archives"
                patternLayout { artifact("[organisation]/[module]/archive/refs/tags/[revision].[ext]") }
                metadataSources { artifact() }
            }
        }
        filter { includeGroup("locationtech") }
    }
}

val jtsCompatJts = configurations.create("jtsCompatJts")
val jtsCompatJunit = configurations.create("jtsCompatJunit")
val jtsCompatXmlLibraries = configurations.create("jtsCompatXmlLibraries")
val jtsCompatUnitTests = configurations.create("jtsCompatUnitTests") { isTransitive = false }
val jtsCompatSource = configurations.create("jtsCompatSource") { isTransitive = false }
dependencies {
    jtsCompatJts("org.locationtech.jts:jts-core:$jtsVersion")
    jtsCompatJunit("junit:junit:4.13.2")
    // The libraries of JTS's modules/tests (JTS pins jdom2 2.0.6 and commons-lang3 3.7; later releases are compatible)
    jtsCompatXmlLibraries("org.jdom:jdom2:2.0.6.1")
    jtsCompatXmlLibraries("org.apache.commons:commons-lang3:3.22.0")
    jtsCompatUnitTests("org.locationtech.jts:jts-core:$jtsVersion:tests")
    jtsCompatSource("locationtech:jts:$jtsVersion@zip")
}
fun FileCollection.remappedToKts(): FileCollection = (this as Configuration).incoming.artifactView {
    attributes { attribute(org.macrofocus.kts.remap.gradle.KtsRemapPlugin.REMAPPED, true) }
}.files

val jtsCompatDir = layout.buildDirectory.dir("jtsCompat")

val extractJtsTests = tasks.register<Sync>("extractJtsTests") {
    description = "Extracts JTS's XML test runner and suite from the sources of JTS $jtsVersion"
    val archive: FileCollection = jtsCompatSource
    val sha256 = jtsSourceSha256
    inputs.files(archive)
    from({ zipTree(archive.singleFile) }) {
        include("*/modules/tests/src/main/java/**", "*/modules/tests/src/test/resources/testxml/**")
        // jts-<version>/modules/tests/src/main/java/... -> main/java/...
        eachFile { relativePath = RelativePath(true, *relativePath.segments.drop(4).toTypedArray()) }
        includeEmptyDirs = false
    }
    into(jtsCompatDir.map { it.dir("jts-tests") })
    doFirst {
        val digest = MessageDigest.getInstance("SHA-256").digest(archive.singleFile.readBytes())
        val actual = digest.joinToString("") { "%02x".format(it) }
        if (actual != sha256) {
            throw GradleException("${archive.singleFile} has SHA-256 $actual, not $sha256")
        }
    }
}
val jtsXmlSuiteDir = extractJtsTests.map { File(it.destinationDir, "test/resources/testxml") }

// The runners, with JTS's XML test runner, compiled against jts-core
val compileJtsCompat = tasks.register<JavaCompile>("compileJtsCompat") {
    description = "Compiles the runners of jtsCompat and JTS's XML test runner against jts-core $jtsVersion"
    source(extractJtsTests.map { File(it.destinationDir, "main/java") }, "src/jtsCompat/java")
    classpath = jtsCompatJts + jtsCompatJunit + jtsCompatXmlLibraries
    destinationDirectory.set(jtsCompatDir.map { it.dir("runner-classes") })
    options.encoding = "UTF-8"
    options.compilerArgs.add("-nowarn")
    options.release.set(17)
}
val jtsCompatRunnerJar = tasks.register<Jar>("jtsCompatRunnerJar") {
    from(compileJtsCompat)
    archiveFileName.set("jts-compat-runner.jar")
    destinationDirectory.set(jtsCompatDir)
}
val jtsCompatRunner = configurations.create("jtsCompatRunner")
dependencies { jtsCompatRunner(files(jtsCompatRunnerJar)) }

// The unit tests unpacked: they read their data (testdata/*.wkt) as files
fun registerUnpack(name: String, jars: FileCollection, dir: String) = tasks.register<Sync>(name) {
    from({ jars.files.map { zipTree(it) } })
    into(jtsCompatDir.map { it.dir(dir) })
}
val unpackJtsUnitTests = registerUnpack("unpackJtsUnitTests", jtsCompatUnitTests, "unit-tests-jts")
val unpackKtsUnitTests = registerUnpack("unpackKtsUnitTests", jtsCompatUnitTests.remappedToKts(), "unit-tests-kts")

val ktsImplementation = files(tasks.named("jvmJar")) + configurations["jvmRuntimeClasspath"]

fun registerJtsCompatRun(name: String, main: String, input: Provider<File>, classpath: FileCollection, workingDirectory: Provider<File>? = null) =
    tasks.register<JavaExec>(name) {
        description = "Runs $main for jtsCompat"
        val results = jtsCompatDir.map { it.file("$name.txt") }
        val log = jtsCompatDir.map { it.file("$name.log") }
        inputs.files(input, classpath)
        outputs.files(results, log)
        this.classpath = classpath
        mainClass.set(main)
        workingDir = (workingDirectory ?: input).get()
        maxHeapSize = "2g"
        argumentProviders.add(CommandLineArgumentProvider {
            listOf(input.get().path, results.get().asFile.path, log.get().asFile.path)
        })
    }
val runner = files(jtsCompatRunnerJar)
val runnerKts = jtsCompatRunner.remappedToKts()
val unitJts = registerJtsCompatRun("unit-jts", "JtsCompatRunner", unpackJtsUnitTests.map { it.destinationDir },
    files(unpackJtsUnitTests) + runner + jtsCompatJunit + jtsCompatJts, provider { projectDir })
val unitKts = registerJtsCompatRun("unit-kts", "JtsCompatRunner", unpackKtsUnitTests.map { it.destinationDir },
    files(unpackKtsUnitTests) + runnerKts + jtsCompatJunit + ktsImplementation, provider { projectDir })
val xmlJts = registerJtsCompatRun("xml-jts", "JtsXmlCompatRunner", jtsXmlSuiteDir,
    runner + jtsCompatXmlLibraries + jtsCompatJts)
val xmlKts = registerJtsCompatRun("xml-kts", "JtsXmlCompatRunner", jtsXmlSuiteDir,
    runnerKts + jtsCompatXmlLibraries + ktsImplementation)
val apiCompat = tasks.register<JavaExec>("api") {
    description = "Compares the API and the serialized forms of jts-core $jtsVersion and kts-core"
    val results = jtsCompatDir.map { it.file("api.txt") }
    val jts: FileCollection = jtsCompatJts
    inputs.files(jts, runner, ktsImplementation)
    outputs.file(results)
    classpath = runner + ktsImplementation
    mainClass.set("JtsApiCompat")
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(jts.singleFile.path, ktsPackage, results.get().asFile.path)
    })
}
listOf(unitJts, unitKts, xmlJts, xmlKts, apiCompat).forEach { task ->
    task.configure { group = null; onlyIf("isProduction is not set") { !project.hasProperty("isProduction") } }
}

tasks.register("jtsCompat") {
    group = "verification"
    description = "Checks kts-core against JTS's own tests and API (jts-core $jtsVersion)"
    dependsOn(unitJts, unitKts, xmlJts, xmlKts, apiCompat)
    val dir = jtsCompatDir.map { it.asFile }
    val knownFile = file("jtsCompat-known.txt")
    val ktsPrefix = "$ktsPackage."
    inputs.file(knownFile)
    val skip = project.hasProperty("isProduction")
    onlyIf("isProduction is not set") { !skip }
    doLast {
        // suite -> globs of test ids or API differences that may fail with kts-core only, from jtsCompat-known.txt
        val known = knownFile.readLines().map { it.substringBefore(" #").trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { it.substringBefore(' ') to it.substringAfter(' ').trim() }
        fun globRegex(glob: String) = Regex(glob.split('*').joinToString(".*") { Regex.escape(it) })
        val knownRegexes = known.map { (suite, glob) -> Triple(suite, glob, globRegex(glob)) }
        fun isKnown(suite: String, id: String) = knownRegexes.any { it.first == suite && it.third.matches(id) }
        val usedKnown = mutableSetOf<Pair<String, String>>()
        fun markUsed(suite: String, id: String) = knownRegexes.filter { it.first == suite && it.third.matches(id) }
            .forEach { usedKnown += it.first to it.second }

        // test id -> outcome (PASS, FAIL, EXC, IGNORED), the classes of KTS named as those of JTS
        fun outcomes(name: String): Map<String, String> = File(dir.get(), "$name.txt").readLines()
            .filter { it.isNotBlank() }
            .associate { line ->
                val fields = line.split('\t')
                fields[1].replace(ktsPrefix, "org.locationtech.jts.") to fields[0]
            }
        val unknown = mutableListOf<String>()
        for (suite in listOf("unit", "xml")) {
            val jts = outcomes("$suite-jts")
            val kts = outcomes("$suite-kts")
            val regressions = (jts.keys + kts.keys).filter { id ->
                val k = kts[id]
                val j = jts[id]
                k != "PASS" && k != "IGNORED" && j != k && !(j == null && k == null)
            }.sorted()
            val improvements = kts.filter { (id, k) -> k == "PASS" && jts[id] != null && jts[id] != "PASS" }.keys.sorted()
            logger.lifecycle("$suite: ${jts.size} tests, jts-core passes ${jts.values.count { it == "PASS" }}, " +
                "kts-core passes ${kts.values.count { it == "PASS" }}; ${regressions.size} fail only with kts-core " +
                "(${regressions.count { isKnown(suite, it) }} known), ${improvements.size} pass only with kts-core")
            regressions.forEach { if (isKnown(suite, it)) markUsed(suite, it) else unknown += "$suite $it (jts-core: ${jts[it] ?: "absent"}, kts-core: ${kts[it] ?: "absent"})" }
            if (improvements.isNotEmpty()) logger.info("Passing only with kts-core ($suite):\n" + improvements.joinToString("\n"))
        }
        val ktsSlashed = ktsPrefix.replace('.', '/')
        val api = File(dir.get(), "api.txt").readLines().filter { it.isNotBlank() }
            .map { it.replace('\t', ' ').replace(ktsPrefix, "org.locationtech.jts.").replace(ktsSlashed, "org/locationtech/jts/") }
        logger.lifecycle("api: ${api.size} differences (${api.count { isKnown("api", it) }} known)")
        api.forEach { if (isKnown("api", it)) markUsed("api", it) else unknown += "api $it" }

        val stale = known.filter { it !in usedKnown }
        if (stale.isNotEmpty()) {
            logger.lifecycle("No longer needed in jtsCompat-known.txt (${stale.size}):\n" +
                stale.joinToString("\n") { "${it.first} ${it.second}" })
        }
        if (unknown.isNotEmpty()) {
            File(dir.get(), "unknown.txt").writeText(unknown.joinToString("\n", postfix = "\n"))
            throw GradleException("${unknown.size} incompatibilities with JTS that jtsCompat-known.txt does not list " +
                "(all in build/jtsCompat/unknown.txt, logs in build/jtsCompat/*.log):\n" + unknown.take(40).joinToString("\n"))
        }
    }
}
tasks.named("check") { dependsOn("jtsCompat") }

// The description of the module in the API reference (kts-api-reference)
dokka {
    dokkaSourceSets.configureEach { includes.from("Module.md") }
    pluginsConfiguration.html {
        homepageLink.set("https://kts.macrofocus.org/")
        footerMessage.set(file("../gradle/api-reference-footer.html").readText().trim())
    }
}
