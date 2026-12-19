/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.remap.gradle;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import org.gradle.api.Project;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.DependencySubstitutions;
import org.gradle.api.artifacts.component.ComponentSelector;
import org.gradle.api.plugins.JavaBasePlugin;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.TaskProvider;

/** The {@code ktsRemap} extension of {@link KtsRemapPlugin}. */
public abstract class KtsRemapExtension {
    /** The modules of JTS that KTS replaces. */
    public static final List<String> JTS_MODULES = List.of(
            "org.locationtech.jts:jts-core", "org.locationtech.jts.io:jts-io-common");

    // The JVM classpaths of the targets that are not the JVM: none of them holds JVM jars of JTS
    private static final List<String> NON_JVM_PREFIXES = List.of(
            "js", "wasm", "metadata", "linux", "macos", "mingw", "ios", "tvos", "watchos", "android", "native", "common");
    private static final java.util.List<String> ANDROID_PARTS = java.util.List.of("debug", "release", "androidtest", "unittest");

    private final Project project;
    private TaskProvider<CheckNoJts> checkNoJts;

    public KtsRemapExtension(Project project) {
        this.project = project;
    }

    /** The package that JTS is moved to, {@code org.macrofocus.kts}. */
    public abstract Property<String> getTargetPackage();

    /** Makes the configuration resolve rewritten jars. */
    public void remap(Configuration configuration) {
        configuration.getAttributes().attribute(KtsRemapPlugin.REMAPPED, true);
    }

    /**
     * Makes every compile and runtime classpath of the JVM (of Java, and of the JVM targets of Kotlin
     * Multiplatform: jvm, compose, swing, ...) resolve rewritten jars, and registers {@code checkNoJts} over the
     * runtime classpaths, as part of {@code check}.
     */
    public void remapJvmClasspaths() {
        project.getConfigurations().configureEach(c -> {
            if (c.isCanBeResolved() && isJvmClasspath(c.getName())) remap(c);
        });
        registerCheckNoJts(c -> c.isCanBeResolved() && isJvmClasspath(c.getName())
                && c.getName().toLowerCase(Locale.ROOT).endsWith("runtimeclasspath"));
    }

    /**
     * Resolves jts-core (and jts-io-common) to KTS in every configuration: a project path ({@code :kts-core}) or module
     * coordinates ({@code org.macrofocus:kts-core:0.31.0}).
     */
    public void substituteJts(String replacement) {
        project.getConfigurations().configureEach(c -> c.getResolutionStrategy().dependencySubstitution(s -> {
            for (String module : JTS_MODULES) {
                s.substitute(s.module(module)).using(selector(s, replacement)).because("KTS replaces JTS");
            }
        }));
    }

    private static ComponentSelector selector(DependencySubstitutions s, String replacement) {
        return replacement.startsWith(":") ? s.project(replacement) : s.module(replacement);
    }

    static boolean isJvmClasspath(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (!lower.endsWith("compileclasspath") && !lower.endsWith("runtimeclasspath")) return false;
        for (String prefix : NON_JVM_PREFIXES) {
            if (lower.startsWith(prefix)) return false;
        }
        // The variants of the Android Gradle plugin (debugCompileClasspath, releaseUnitTestRuntimeClasspath,
        // freeDebugAndroidTestRuntimeClasspath, ...): the attribute requested there leaves AGP's selection of the
        // variants of projects ambiguous, and the libraries compiled against JTS that kts-remap is for run on the JVM
        for (String part : ANDROID_PARTS) {
            if (lower.contains(part)) return false;
        }
        return true;
    }

    private void registerCheckNoJts(Predicate<Configuration> selected) {
        if (checkNoJts != null) return;
        checkNoJts = project.getTasks().register("checkNoJts", CheckNoJts.class, t -> {
            t.setGroup("verification");
            t.setDescription("Checks that the runtime classpaths hold no JTS once remapped to KTS");
            t.getClasspath().from(project.provider(() -> {
                List<Configuration> list = new ArrayList<>();
                project.getConfigurations().matching(selected::test).forEach(list::add);
                return list;
            }));
            t.getReport().set(project.getLayout().getBuildDirectory().file("reports/checkNoJts.txt"));
        });
        project.getPlugins().withType(JavaBasePlugin.class, p ->
                project.getTasks().named(JavaBasePlugin.CHECK_TASK_NAME).configure(t -> t.dependsOn(checkNoJts)));
    }
}
