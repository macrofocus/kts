/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.remap;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.AnnotationRemapper;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

/**
 * Moves classes between the packages of JTS ({@code org.locationtech.jts}, and {@code com.vividsolutions.jts} of JTS
 * 1.15 and earlier) and those of KTS ({@code org.macrofocus.kts}), by rewriting their bytecode: class names in the
 * constant pool, descriptors, generic signatures, annotations, module descriptors, and (optionally) string constants,
 * which covers {@code Class.forName} and the {@code d2} names of Kotlin's {@code @kotlin.Metadata}. Only packages
 * change: every class keeps its simple name, so code compiled against JTS links against KTS.
 * <p>
 * A prefix matches a whole package name: {@code org.locationtech.jts} and its subpackages, never
 * {@code org.locationtech.jtstest} (JTS's test runner) or {@code org.locationtech.proj4j}.
 * <p>
 * The prefixes are built at run time so that this class holds no reference that a remapper would rewrite.
 */
public final class JtsRemapper {
    /** The package of JTS, in internal form (slashes). */
    public static final String JTS = "org" + "/locationtech/jts";
    /** The package of JTS 1.15 and earlier, in internal form. */
    public static final String VIVIDSOLUTIONS = "com" + "/vividsolutions/jts";
    /** The package of KTS, in internal form. */
    public static final String KTS = "org" + "/macrofocus/kts";

    /**
     * The packages of kts-core directly below {@link #KTS} (those of JTS, and legacy), and the class in {@link #KTS}
     * itself. Other packages share the prefix of KTS (kts-kotlin's org.macrofocus.kts, org.macrofocus.kts.benchmarks,
     * ...), so moving KTS back to JTS ({@link #ktsToJts()}) moves only these.
     */
    public static final List<String> KTS_CORE_NAMES = List.of(
            "algorithm", "awt", "clean", "coverage", "densify", "dissolve", "edgegraph", "generator", "geom", "geomgraph",
            "index", "io", "legacy", "linearref", "math", "noding", "operation", "planargraph", "precision", "shape",
            "simplify", "triangulate", "util", "JTSVersion");

    private static final String KOTLIN_METADATA = "Lkotlin/Metadata;";

    private final Map<String, String> prefixes;
    private final boolean rewriteStrings;

    /**
     * @param prefixes       package prefixes in internal form, without trailing slash, mapped to their replacement
     * @param rewriteStrings whether string constants and annotation values naming the packages are rewritten too
     */
    public JtsRemapper(Map<String, String> prefixes, boolean rewriteStrings) {
        this.prefixes = Collections.unmodifiableMap(new LinkedHashMap<>(prefixes));
        this.rewriteStrings = rewriteStrings;
    }

    /** JTS (both generations) to KTS: for libraries compiled against JTS that run on KTS. */
    public static JtsRemapper jtsToKts() {
        return toKts(KTS);
    }

    /** JTS (both generations) to the given package in internal form; {@link #JTS} gives a remapper that changes nothing. */
    public static JtsRemapper toKts(String target) {
        Map<String, String> p = new LinkedHashMap<>();
        if (!target.equals(JTS)) {
            p.put(JTS, target);
        }
        p.put(VIVIDSOLUTIONS, target);
        return new JtsRemapper(p, true);
    }

    /**
     * The packages and class of kts-core ({@link #KTS_CORE_NAMES}) back to JTS: for code compiled against KTS that runs
     * on jts-core, or a jar of KTS that replaces jts-core for code that only knows JTS.
     */
    public static JtsRemapper ktsToJts() {
        Map<String, String> p = new LinkedHashMap<>();
        for (String name : KTS_CORE_NAMES) {
            p.put(KTS + "/" + name, JTS + "/" + name);
        }
        return new JtsRemapper(p, true);
    }

    public Map<String, String> getPrefixes() {
        return prefixes;
    }

    public boolean isIdentity() {
        for (Map.Entry<String, String> e : prefixes.entrySet()) {
            if (!e.getKey().equals(e.getValue())) return false;
        }
        return true;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Names and strings

    /** Maps an internal name (a class or a package, with slashes), or returns it unchanged. */
    public String mapInternalName(String name) {
        for (Map.Entry<String, String> e : prefixes.entrySet()) {
            String from = e.getKey();
            if (name.startsWith(from) && (name.length() == from.length() || name.charAt(from.length()) == '/')) {
                return e.getValue() + name.substring(from.length());
            }
        }
        return name;
    }

    /** Maps a dotted name (a class, a package or a module), or returns it unchanged. */
    public String mapDottedName(String name) {
        String internal = name.replace('.', '/');
        String mapped = mapInternalName(internal);
        return mapped.equals(internal) ? name : mapped.replace('/', '.');
    }

    /** Replaces every occurrence of a prefix, dotted or with slashes, that is followed by a non-identifier character. */
    public String mapString(String s) {
        String result = s;
        for (Map.Entry<String, String> e : prefixes.entrySet()) {
            result = replaceWhole(result, e.getKey(), e.getValue());
            result = replaceWhole(result, e.getKey().replace('/', '.'), e.getValue().replace('/', '.'));
        }
        return result;
    }

    private static String replaceWhole(String s, String from, String to) {
        if (from.equals(to)) return s;
        int i = s.indexOf(from);
        if (i < 0) return s;
        StringBuilder sb = new StringBuilder(s.length());
        int last = 0;
        while (i >= 0) {
            int end = i + from.length();
            if (end == s.length() || !Character.isJavaIdentifierPart(s.charAt(end))) {
                sb.append(s, last, i).append(to);
                last = end;
            }
            i = s.indexOf(from, end);
        }
        return sb.append(s, last, s.length()).toString();
    }

    /**
     * Whether the bytes (a class file, a resource) name one of the packages: a prefix, dotted or with slashes, followed
     * by a byte that cannot continue a Java identifier. A fast check before any parsing.
     */
    public boolean references(byte[] bytes) {
        for (Map.Entry<String, String> e : prefixes.entrySet()) {
            if (e.getKey().equals(e.getValue())) continue;
            byte[] slashed = e.getKey().getBytes(StandardCharsets.UTF_8);
            byte[] dotted = e.getKey().replace('/', '.').getBytes(StandardCharsets.UTF_8);
            if (containsWhole(bytes, slashed) || containsWhole(bytes, dotted)) return true;
        }
        return false;
    }

    private static boolean containsWhole(byte[] bytes, byte[] needle) {
        outer:
        for (int i = 0, max = bytes.length - needle.length; i <= max; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (bytes[i + j] != needle[j]) continue outer;
            }
            int end = i + needle.length;
            if (end == bytes.length) return true;
            int c = bytes[end] & 0xff;
            boolean identifierPart = c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_' || c == '$';
            if (!identifierPart) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Classes

    /**
     * Rewrites a class file, or returns {@code null} when it does not name the packages.
     *
     * @throws IllegalStateException if the binary part of its Kotlin metadata ({@code d1}) names the packages, which a
     *                               string replacement would corrupt
     */
    public byte[] remapClass(byte[] bytes) {
        if (!references(bytes)) return null;
        ClassReader reader = new ClassReader(bytes);
        // Without the reader: ClassWriter(reader, ...) copies the old constant pool, names of JTS included
        ClassWriter writer = new ClassWriter(0);
        boolean strings = rewriteStrings && !keepsJtsNames(bytes);
        reader.accept(new Rewriter(writer, new NameRemapper(strings), reader.getClassName()), 0);
        return writer.toByteArray();
    }

    /**
     * The simple name of the annotation that keeps the string constants of a class as they are: a class that names JTS
     * on purpose (reading or writing the names of JTS' classes in serialized data) declares an annotation of this name,
     * in any package and of any retention but SOURCE, so that it needs no dependency on kts-remap. Its types are
     * still remapped.
     */
    public static final String KEEP_JTS_NAMES = "KeepJtsNames";

    /** Whether the class file carries an annotation named {@link #KEEP_JTS_NAMES}. */
    public static boolean keepsJtsNames(byte[] bytes) {
        boolean[] found = {false};
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                if (descriptor.equals("L" + KEEP_JTS_NAMES + ";") || descriptor.endsWith("/" + KEEP_JTS_NAMES + ";")) {
                    found[0] = true;
                }
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return found[0];
    }

    private final class NameRemapper extends Remapper {
        private final boolean strings;

        NameRemapper(boolean strings) {
            super(Opcodes.ASM9);
            this.strings = strings;
        }

        @Override
        public String map(String internalName) {
            return mapInternalName(internalName);
        }

        @Override
        public String mapPackageName(String name) {
            return mapInternalName(name);
        }

        @Override
        public String mapModuleName(String name) {
            return mapDottedName(name);
        }

        @Override
        public Object mapValue(Object value) {
            if (strings && value instanceof String s) {
                return mapString(s);
            }
            return super.mapValue(value);
        }
    }

    private final class Rewriter extends ClassRemapper {
        private final String className;

        Rewriter(ClassVisitor cv, Remapper remapper, String className) {
            super(Opcodes.ASM9, cv, remapper);
            this.className = className;
        }

        @Override
        public void visitSource(String source, String debug) {
            // The SMAP of Kotlin's inline functions names the classes they come from
            super.visitSource(source, debug == null ? null : mapString(debug));
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor annotationVisitor) {
            if (KOTLIN_METADATA.equals(descriptor)) {
                return new KotlinMetadataRemapper(annotationVisitor, remapper, className);
            }
            return super.createAnnotationRemapper(descriptor, annotationVisitor);
        }
    }

    /**
     * {@code d2} (the string table, where Kotlin keeps class names) is rewritten like any string; {@code d1} is
     * protobuf in strings, left alone, and checked not to name the packages.
     */
    private final class KotlinMetadataRemapper extends AnnotationRemapper {
        private final String className;

        KotlinMetadataRemapper(AnnotationVisitor av, Remapper remapper, String className) {
            super(Opcodes.ASM9, KOTLIN_METADATA, av, remapper);
            this.className = className;
        }

        @Override
        public AnnotationVisitor visitArray(String name) {
            if ("d1".equals(name)) {
                AnnotationVisitor target = av == null ? null : av.visitArray(name);
                return new AnnotationVisitor(Opcodes.ASM9, target) {
                    @Override
                    public void visit(String n, Object value) {
                        if (value instanceof String s && references(s.getBytes(StandardCharsets.UTF_8))) {
                            throw new IllegalStateException("The Kotlin metadata (d1) of " + className
                                    + " names " + prefixes.keySet() + ": not supported");
                        }
                        super.visit(n, value);
                    }
                };
            }
            return super.visitArray(name);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Jars

    /** Whether any entry of the jar names the packages: its classes, its services, its manifest. */
    public boolean jarReferences(Path jar) throws IOException {
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(jar))) {
            for (ZipEntry entry; (entry = in.getNextEntry()) != null; ) {
                String name = entry.getName();
                if (!mapEntryName(name).equals(name)) return true;
                if (entry.isDirectory()) continue;
                if (name.endsWith(".class") || isService(name) || name.equals("META-INF/MANIFEST.MF")
                        || name.endsWith(".kotlin_module")) {
                    if (references(in.readAllBytes())) return true;
                }
            }
        }
        return false;
    }

    /**
     * Rewrites a jar: its classes, the names and contents of its {@code META-INF/services} files, its manifest
     * (module name, OSGi packages), and the paths of its entries in the packages. Signature files are dropped, since
     * the rewrite invalidates them.
     *
     * @return the number of entries changed
     * @throws IOException if a {@code .kotlin_module} names the packages: Kotlin code declared in them (a relocated JTS
     *                     or KTS itself) is not supported
     */
    public int remapJar(Path input, Path output) throws IOException {
        int changed = 0;
        try (InputStream raw = Files.newInputStream(input);
             ZipInputStream in = new ZipInputStream(raw);
             OutputStream rawOut = Files.newOutputStream(output);
             ZipOutputStream out = new ZipOutputStream(rawOut)) {
            java.util.Set<String> written = new java.util.HashSet<>();
            for (ZipEntry entry; (entry = in.getNextEntry()) != null; ) {
                String name = entry.getName();
                if (isSignature(name)) {
                    changed++;
                    continue;
                }
                String newName = mapEntryName(name);
                byte[] bytes = entry.isDirectory() ? null : in.readAllBytes();
                byte[] newBytes = bytes;
                if (bytes != null) {
                    if (name.endsWith(".class")) {
                        byte[] remapped = remapClass(bytes);
                        if (remapped != null) newBytes = remapped;
                    } else if (isService(name) || name.equals("META-INF/MANIFEST.MF")) {
                        String text = new String(bytes, StandardCharsets.UTF_8);
                        String mapped = mapString(text);
                        if (!mapped.equals(text)) newBytes = mapped.getBytes(StandardCharsets.UTF_8);
                    } else if (name.endsWith(".kotlin_module") && references(bytes)) {
                        throw new IOException(input + ": " + name + " declares Kotlin code in "
                                + prefixes.keySet() + ", which is not supported");
                    }
                }
                if (!newName.equals(name) || newBytes != bytes) changed++;
                if (!written.add(newName)) continue;
                ZipEntry copy = new ZipEntry(newName);
                copy.setTime(entry.getTime());
                if (entry.getComment() != null) copy.setComment(entry.getComment());
                out.putNextEntry(copy);
                if (newBytes != null) out.write(newBytes);
                out.closeEntry();
            }
        }
        return changed;
    }

    private String mapEntryName(String name) {
        String versions = "";
        String path = name;
        if (path.startsWith("META-INF/versions/")) {
            int slash = path.indexOf('/', "META-INF/versions/".length());
            if (slash > 0) {
                versions = path.substring(0, slash + 1);
                path = path.substring(slash + 1);
            }
        }
        if (path.startsWith("META-INF/services/")) {
            return versions + "META-INF/services/" + mapDottedName(path.substring("META-INF/services/".length()));
        }
        boolean directory = path.endsWith("/");
        String bare = directory ? path.substring(0, path.length() - 1) : path;
        String mapped = mapInternalName(bare);
        return mapped.equals(bare) ? name : versions + mapped + (directory ? "/" : "");
    }

    private static boolean isService(String name) {
        return name.startsWith("META-INF/services/") && !name.endsWith("/");
    }

    private static boolean isSignature(String name) {
        if (!name.startsWith("META-INF/") || name.indexOf('/', "META-INF/".length()) >= 0) return false;
        String upper = name.toUpperCase(java.util.Locale.ROOT);
        return upper.endsWith(".SF") || upper.endsWith(".RSA") || upper.endsWith(".DSA") || upper.endsWith(".EC")
                || upper.startsWith("META-INF/SIG-");
    }

}
