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

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.type.ArtifactTypeDefinition;
import org.gradle.api.attributes.Attribute;
import org.macrofocus.kts.remap.JtsRemapper;

/**
 * {@code org.macrofocus.kts-remap}: registers the artifact transform that rewrites jars compiled against JTS so that
 * they run on KTS, and the {@code ktsRemap} extension, which says which configurations see the rewritten jars
 * ({@link KtsRemapExtension#remapJvmClasspaths()}), substitutes jts-core with KTS
 * ({@link KtsRemapExtension#substituteJts(String)}) and checks that no JTS is left ({@code checkNoJts}).
 */
public class KtsRemapPlugin implements Plugin<Project> {
    /** {@code true} on the jars the transform produced, {@code false} on every other jar. */
    public static final Attribute<Boolean> REMAPPED = Attribute.of("org.macrofocus.kts.remapped", Boolean.class);

    // The configurations of a Java project whose secondary variants (classes, resources) are its directories
    private static final java.util.Set<String> ELEMENTS = java.util.Set.of("apiElements", "runtimeElements");

    @Override
    public void apply(Project project) {
        KtsRemapExtension extension = project.getExtensions().create("ktsRemap", KtsRemapExtension.class, project);
        extension.getTargetPackage().convention(JtsRemapper.KTS.replace('/', '.'));

        project.getDependencies().getAttributesSchema().attribute(REMAPPED);
        // Every jar starts as not remapped, so that a configuration requesting REMAPPED=true goes through the transform
        // (a variant without the attribute would match the request as it is)
        // The jar type is created by the JVM plugins (jvm-ecosystem), which may be applied after this one
        project.getDependencies().getArtifactTypes()
                .matching(type -> ArtifactTypeDefinition.JAR_TYPE.equals(type.getName()))
                .configureEach(type -> type.getAttributes().attribute(REMAPPED, false));
        // The class and resource directories of a Java project (the secondary variants classes and resources of its
        // apiElements and runtimeElements) are not remapped either. Left without the attribute, both match a runtime
        // classpath of Kotlin Multiplatform as they are (it does not ask for jars), which then cannot choose between
        // them; marked, the project's jar, remapped, is the only match. The registry of artifact types does not reach
        // them (they name their type themselves): marked on the variants
        project.getConfigurations().matching(c -> ELEMENTS.contains(c.getName())).configureEach(c ->
                c.getOutgoing().getVariants().configureEach(v -> v.getAttributes().attribute(REMAPPED, false)));
        project.getDependencies().registerTransform(JtsToKtsTransform.class, spec -> {
            spec.getFrom().attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, ArtifactTypeDefinition.JAR_TYPE)
                    .attribute(REMAPPED, false);
            spec.getTo().attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, ArtifactTypeDefinition.JAR_TYPE)
                    .attribute(REMAPPED, true);
            spec.parameters(p -> p.getTarget().set(extension.getTargetPackage().map(t -> t.replace('.', '/'))));
        });
    }
}
