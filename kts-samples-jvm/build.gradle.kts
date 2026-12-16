/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */

// The samples of the KTS Developer Guide in the other languages of the JVM: Scala, Groovy, Clojure, and Python through
// JPype. Each is a program that checks its own results; `check` runs them all (Python only with -Pkts.python=<python
// with JPype1>). Not published.
plugins {
    scala
    groovy
}
// No dependency on anything from Macrofocus but KTS (checkStandalone)
apply(from = file("../gradle/standalone.gradle.kts"))
repositories {
    mavenCentral()
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

val clojure: Configuration by configurations.creating

dependencies {
    implementation(project(":kts-core"))
    // Scala 3 LTS: the Scala plugin of Gradle 9.9 asks the compiler for Java 8 bytecode, which Scala 3.8 and later refuse
    implementation("org.scala-lang:scala3-library_3:3.3.9")
    implementation("org.apache.groovy:groovy:5.1.4")
    clojure("org.clojure:clojure:1.12.8")
}


val runScala = tasks.register<JavaExec>("runScalaSample") {
    group = "verification"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("org.macrofocus.kts.samples.ScalaQuickStart")
}
val runGroovy = tasks.register<JavaExec>("runGroovySample") {
    group = "verification"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("org.macrofocus.kts.samples.GroovyQuickStart")
}
val runClojure = tasks.register<JavaExec>("runClojureSample") {
    group = "verification"
    classpath = clojure + configurations.runtimeClasspath.get()
    mainClass.set("clojure.main")
    args(file("src/main/clojure/quickstart.clj").path)
}
// The JVM started by JPype finds kts-core and the Kotlin standard library on KTS_CLASSPATH
val python = providers.gradleProperty("kts.python")
val runPython = tasks.register<Exec>("runPythonSample") {
    group = "verification"
    onlyIf { python.isPresent }
    executable = python.getOrElse("python3")
    args("-I", file("src/main/python/quickstart.py").path)
    doFirst { environment("KTS_CLASSPATH", configurations.runtimeClasspath.get().joinToString(File.pathSeparator)) }
}
tasks.named("check") { dependsOn(runScala, runGroovy, runClojure, runPython) }
