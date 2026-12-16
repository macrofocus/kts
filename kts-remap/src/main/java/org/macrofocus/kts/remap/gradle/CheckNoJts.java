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

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.SetProperty;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.macrofocus.kts.remap.JtsRemapper;

/**
 * Fails when a classpath, once remapped, still holds classes of JTS (a library that shades it, which substitution
 * cannot replace) or classes that name its packages (a jar the remapping did not reach).
 */
@CacheableTask
public abstract class CheckNoJts extends DefaultTask {
    @Classpath
    public abstract ConfigurableFileCollection getClasspath();

    /** File names (of jars or directories) to ignore. */
    @Input
    public abstract SetProperty<String> getIgnored();

    @OutputFile
    public abstract RegularFileProperty getReport();

    @TaskAction
    public void check() throws IOException {
        JtsRemapper remapper = JtsRemapper.jtsToKts();
        TreeSet<String> problems = new TreeSet<>();
        for (File file : getClasspath().getFiles()) {
            if (getIgnored().get().contains(file.getName())) continue;
            if (file.isFile() && file.getName().endsWith(".jar")) {
                try (ZipInputStream in = new ZipInputStream(Files.newInputStream(file.toPath()))) {
                    for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                        check(remapper, file.getName(), e.getName(), e.isDirectory() ? null : in.readAllBytes(), problems);
                    }
                }
            } else if (file.isDirectory()) {
                Path root = file.toPath();
                try (Stream<Path> paths = Files.walk(root)) {
                    paths.filter(Files::isRegularFile).forEach(p -> {
                        try {
                            check(remapper, file.getName(), root.relativize(p).toString().replace(File.separatorChar, '/'),
                                    Files.readAllBytes(p), problems);
                        } catch (IOException ex) {
                            throw new UncheckedIOException(ex);
                        }
                    });
                }
            }
        }
        List<String> lines = new ArrayList<>(problems);
        Files.write(getReport().get().getAsFile().toPath(), lines, StandardCharsets.UTF_8);
        if (!lines.isEmpty()) {
            throw new GradleException("JTS is still on the classpath (" + lines.size() + " entries, see "
                    + getReport().get().getAsFile() + "):\n" + String.join("\n", lines.subList(0, Math.min(20, lines.size()))));
        }
    }

    private static void check(JtsRemapper remapper, String origin, String entry, byte[] bytes, TreeSet<String> problems) {
        if (!remapper.mapInternalName(stripVersions(entry)).equals(stripVersions(entry))) {
            problems.add(origin + ": contains " + entry);
        } else if (bytes != null && entry.endsWith(".class") && remapper.references(bytes)
                && !JtsRemapper.keepsJtsNames(bytes)) {
            problems.add(origin + ": " + entry + " names JTS");
        }
    }

    private static String stripVersions(String entry) {
        if (entry.startsWith("META-INF/versions/")) {
            int slash = entry.indexOf('/', "META-INF/versions/".length());
            if (slash > 0) return entry.substring(slash + 1);
        }
        return entry;
    }
}
