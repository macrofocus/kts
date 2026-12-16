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

import org.gradle.api.artifacts.transform.CacheableTransform;
import org.gradle.api.artifacts.transform.InputArtifact;
import org.gradle.api.artifacts.transform.TransformAction;
import org.gradle.api.artifacts.transform.TransformOutputs;
import org.gradle.api.artifacts.transform.TransformParameters;
import org.gradle.api.file.FileSystemLocation;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.Input;
import org.macrofocus.kts.remap.JtsRemapper;

/**
 * Rewrites a jar compiled against JTS so that it runs on KTS. A jar that does not name JTS is passed through
 * unchanged, so that only the libraries built against JTS cost a rewrite, once per version (Gradle caches the result).
 */
@CacheableTransform
public abstract class JtsToKtsTransform implements TransformAction<JtsToKtsTransform.Parameters> {
    public interface Parameters extends TransformParameters {
        /** The package of KTS in internal form, {@code org/macrofocus/kts}; that of JTS makes this a pass-through. */
        @Input
        Property<String> getTarget();
    }

    @InputArtifact
    @Classpath
    public abstract Provider<FileSystemLocation> getInputArtifact();

    @Override
    public void transform(TransformOutputs outputs) {
        File input = getInputArtifact().get().getAsFile();
        if (!input.isFile()) {
            if (input.isDirectory()) outputs.dir(input);
            return;
        }
        JtsRemapper remapper = JtsRemapper.toKts(getParameters().getTarget().get());
        try {
            if (remapper.isIdentity() || !remapper.jarReferences(input.toPath())) {
                outputs.file(input);
                return;
            }
            String name = input.getName();
            String base = name.endsWith(".jar") ? name.substring(0, name.length() - 4) : name;
            File output = outputs.file(base + "-kts.jar");
            remapper.remapJar(input.toPath(), output.toPath());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot remap " + input + " to KTS", e);
        }
    }
}
