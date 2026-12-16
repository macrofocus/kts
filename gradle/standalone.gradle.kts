/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
// KTS depends on nothing from Macrofocus besides KTS itself, macrofocus-common in particular: checkStandalone (part of
// check) fails on a dependency declared in any configuration on a project outside kts or on a module of com.macrofocus
// or named macrofocus-*, and on an import of com.macrofocus in the sources. Applied by every module of kts, so that it
// also runs when the Macrofocus superproject builds kts-core and kts-kotlin as its own projects.
import org.gradle.api.artifacts.ProjectDependency

val checkStandalone = tasks.register("checkStandalone") {
    group = "verification"
    description = "Checks that ${project.name} depends on nothing from Macrofocus besides KTS (no macrofocus-common)"
    // Read when the task is configured, once every build script has declared its dependencies. The Kotlin plugin's
    // swiftPMDependencies* configurations are left out: it puts every project of the build with an Apple target in them
    // to write the lock files of SwiftPM (overplot-native in the superproject), which are no dependencies of kts.
    val declared = configurations.filterNot { it.name.startsWith("swiftPMDependencies") }
        .flatMap { c -> c.dependencies.map { c.name to it } }.mapNotNull { (configuration, d) ->
        when {
            d is ProjectDependency -> d.path.takeUnless { it.startsWith(":kts-") }?.let { "$configuration: project $it" }
            (d.group ?: "").startsWith("com.macrofocus") || d.name.startsWith("macrofocus-") ->
                "$configuration: ${d.group}:${d.name}"
            else -> null
        }
    }.distinct()
    val sources = fileTree("src") { include("**/*.kt", "**/*.java", "**/*.kts", "**/*.scala", "**/*.groovy") }
    inputs.files(sources)
    inputs.property("declared", declared)
    val marker = layout.buildDirectory.file("checkStandalone.txt")
    outputs.file(marker)
    doLast {
        val imports = sources.files.flatMap { f ->
            f.readLines().filter { it.trimStart().startsWith("import com.macrofocus.") }.map { "$f: ${it.trim()}" }
        }
        val problems = declared + imports
        if (problems.isNotEmpty()) {
            throw GradleException("kts must not depend on anything from Macrofocus but KTS:\n" + problems.joinToString("\n"))
        }
        marker.get().asFile.writeText("OK\n")
    }
}
tasks.matching { it.name == "check" }.configureEach { dependsOn(checkStandalone) }
