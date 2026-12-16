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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.ModuleVisitor;
import org.objectweb.asm.Opcodes;

class JtsRemapperTest {
    private static final String JTS = JtsRemapper.JTS;
    private static final String GEOMETRY = JTS + "/geom/Geometry";
    private static final String KTS_GEOMETRY = "org/macrofocus/kts/geom/Geometry";
    private final JtsRemapper remapper = JtsRemapper.jtsToKts();

    @Test
    void names() {
        assertEquals(KTS_GEOMETRY, remapper.mapInternalName(GEOMETRY));
        assertEquals("org/macrofocus/kts", remapper.mapInternalName(JTS));
        assertEquals("org/macrofocus/kts/geom/Point", remapper.mapInternalName("com/vividsolutions/jts/geom/Point"));
        // Neither JTS's test runner nor proj4j
        assertEquals("org/locationtech/jtstest/function/FunctionsUtil",
                remapper.mapInternalName("org/locationtech/jtstest/function/FunctionsUtil"));
        assertEquals("org/locationtech/proj4j/CRSFactory", remapper.mapInternalName("org/locationtech/proj4j/CRSFactory"));
        assertEquals("org.macrofocus.kts", remapper.mapDottedName("org.locationtech.jts"));
    }

    @Test
    void strings() {
        assertEquals("org.macrofocus.kts.geom.Point", remapper.mapString("org.locationtech.jts.geom.Point"));
        assertEquals("Lorg/macrofocus/kts/geom/Point;", remapper.mapString("Lorg/locationtech/jts/geom/Point;"));
        assertEquals("cast to org.macrofocus.kts.geom.Polygon and org.macrofocus.kts.geom.Point",
                remapper.mapString("cast to org.locationtech.jts.geom.Polygon and org.locationtech.jts.geom.Point"));
        assertEquals("org.locationtech.jtstest.Foo", remapper.mapString("org.locationtech.jtstest.Foo"));
        assertEquals("module org.macrofocus.kts", remapper.mapString("module org.locationtech.jts"));
        String untouched = "nothing to see";
        assertEquals(untouched, remapper.mapString(untouched));
    }

    @Test
    void references() {
        assertTrue(remapper.references(bytes("xLorg/locationtech/jts/geom/Point;")));
        assertTrue(remapper.references(bytes("org.locationtech.jts")));
        assertFalse(remapper.references(bytes("org/locationtech/jtstest/Foo")));
        assertFalse(remapper.references(bytes("org.locationtech.proj4j")));
    }

    @Test
    void classWithoutJtsIsLeftAlone() {
        assertNull(remapper.remapClass(classBytes("test/Plain", "java/lang/Object", "hello")));
    }

    @Test
    void classIsRewritten() {
        byte[] remapped = remapper.remapClass(
                classBytes("test/Uses", GEOMETRY, "org.locationtech.jts.geom.Point"));
        assertNotNull(remapped);
        assertFalse(remapper.references(remapped), "no name of JTS left, constant pool included");
        Map<String, Object> seen = inspect(remapped);
        assertEquals(KTS_GEOMETRY, seen.get("super"));
        assertEquals("L" + KTS_GEOMETRY + ";", seen.get("field"));
        assertEquals("(L" + KTS_GEOMETRY + ";)L" + KTS_GEOMETRY + ";", seen.get("method"));
        assertEquals("org.macrofocus.kts.geom.Point", seen.get("ldc"));
        assertEquals(KTS_GEOMETRY, seen.get("checkcast"));
        assertTrue(((String) seen.get("smap")).contains("org/macrofocus/kts/geom/Geometry"));
        assertEquals(List.of("Lorg/macrofocus/kts/geom/Geometry;", "Point"), seen.get("d2"));
        assertEquals(List.of("\u0000binary"), seen.get("d1"));
    }

    @Test
    void stringsCanBeKept() {
        JtsRemapper namesOnly = new JtsRemapper(Map.of(JTS, JtsRemapper.KTS), false);
        Map<String, Object> seen = inspect(namesOnly.remapClass(
                classBytes("test/Uses", GEOMETRY, "org.locationtech.jts.geom.Point")));
        assertEquals(KTS_GEOMETRY, seen.get("super"));
        assertEquals("org.locationtech.jts.geom.Point", seen.get("ldc"));
    }

    @Test
    void classMarkedKeepJtsNamesKeepsItsStrings() {
        ClassWriter cw = new ClassWriter(0);
        new ClassReader(classBytes("test/Uses", GEOMETRY, "org.locationtech.jts.geom.Point")).accept(new ClassVisitor(Opcodes.ASM9, cw) {
            @Override
            public void visitEnd() {
                cw.visitAnnotation("Lcom/example/KeepJtsNames;", false).visitEnd();
                super.visitEnd();
            }
        }, 0);
        byte[] marked = cw.toByteArray();
        assertTrue(JtsRemapper.keepsJtsNames(marked));
        Map<String, Object> seen = inspect(JtsRemapper.jtsToKts().remapClass(marked));
        assertEquals(KTS_GEOMETRY, seen.get("super"));
        assertEquals("org.locationtech.jts.geom.Point", seen.get("ldc"));
        assertFalse(JtsRemapper.keepsJtsNames(classBytes("test/Uses", GEOMETRY, "x")));
    }

    @Test
    void kotlinBinaryMetadataNamingJtsIsRefused() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/K", null, GEOMETRY, null);
        AnnotationVisitor av = cw.visitAnnotation("Lkotlin/Metadata;", true);
        AnnotationVisitor d1 = av.visitArray("d1");
        d1.visit(null, "\u0001" + GEOMETRY);
        d1.visitEnd();
        av.visitEnd();
        cw.visitEnd();
        assertThrows(IllegalStateException.class, () -> remapper.remapClass(cw.toByteArray()));
    }

    @Test
    void moduleDescriptor() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_MODULE, "module-info", null, null, null);
        ModuleVisitor mv = cw.visitModule("consumer", 0, null);
        mv.visitRequire("org.locationtech.jts", 0, null);
        mv.visitUse(GEOMETRY);
        mv.visitEnd();
        cw.visitEnd();
        byte[] remapped = remapper.remapClass(cw.toByteArray());
        List<String> requires = new ArrayList<>();
        List<String> uses = new ArrayList<>();
        new ClassReader(remapped).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public ModuleVisitor visitModule(String name, int access, String version) {
                return new ModuleVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitRequire(String module, int a, String v) {
                        requires.add(module);
                    }

                    @Override
                    public void visitUse(String service) {
                        uses.add(service);
                    }
                };
            }
        }, 0);
        assertEquals(List.of("org.macrofocus.kts"), requires);
        assertEquals(List.of(KTS_GEOMETRY), uses);
    }

    @Test
    void reverse() {
        JtsRemapper reverse = JtsRemapper.ktsToJts();
        byte[] kts = classBytes("test/Uses", KTS_GEOMETRY, "org.macrofocus.kts.geom.Point");
        Map<String, Object> seen = inspect(reverse.remapClass(kts));
        assertEquals(GEOMETRY, seen.get("super"));
        assertEquals("org.locationtech.jts.geom.Point", seen.get("ldc"));
        // Only the packages of kts-core: those of kts-kotlin and of the benchmarks stay
        assertEquals("org/macrofocus/kts/GeometryExtensionsKt", reverse.mapInternalName("org/macrofocus/kts/GeometryExtensionsKt"));
        assertEquals("org/macrofocus/kts/benchmarks/Benchmarks", reverse.mapInternalName("org/macrofocus/kts/benchmarks/Benchmarks"));
        assertEquals(JTS + "/JTSVersion", reverse.mapInternalName("org/macrofocus/kts/JTSVersion"));
        assertEquals("org.macrofocus.kts.remap.Main", reverse.mapString("org.macrofocus.kts.remap.Main"));
        // And back again: names of the original
        Map<String, Object> roundTrip = inspect(remapper.remapClass(reverse.remapClass(kts)));
        assertEquals(KTS_GEOMETRY, roundTrip.get("super"));
    }

    @Test
    void identity() {
        JtsRemapper identity = JtsRemapper.toKts(JTS);
        assertTrue(new JtsRemapper(Map.of(JTS, JTS), true).isIdentity());
        assertEquals(GEOMETRY, identity.mapInternalName(GEOMETRY));
        assertFalse(identity.references(bytes(GEOMETRY)));
    }

    @Test
    void jar(@TempDir Path dir) throws IOException {
        Path in = dir.resolve("lib.jar");
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("META-INF/MANIFEST.MF", bytes("Manifest-Version: 1.0\r\nAutomatic-Module-Name: org.locationtech.jts\r\n"));
        entries.put("META-INF/SIGNER.SF", bytes("signature"));
        entries.put("META-INF/SIGNER.RSA", bytes("signature"));
        entries.put("META-INF/services/" + GEOMETRY.replace('/', '.') + "Factory", bytes("org.locationtech.jts.geom.impl.Factory\n"));
        entries.put("test/Uses.class", classBytes("test/Uses", GEOMETRY, "x"));
        entries.put("test/Plain.class", classBytes("test/Plain", "java/lang/Object", "x"));
        entries.put("org/locationtech/jts/data.txt", bytes("data"));
        entries.put("test/lib.kotlin_module", bytes("\u0000test"));
        write(in, entries);

        assertTrue(remapper.jarReferences(in));
        Path out = dir.resolve("lib-kts.jar");
        remapper.remapJar(in, out);
        Map<String, byte[]> result = read(out);

        assertFalse(result.containsKey("META-INF/SIGNER.SF"));
        assertFalse(result.containsKey("META-INF/SIGNER.RSA"));
        assertEquals("org.macrofocus.kts.geom.impl.Factory\n",
                new String(result.get("META-INF/services/org.macrofocus.kts.geom.GeometryFactory"), StandardCharsets.UTF_8));
        assertTrue(new String(result.get("META-INF/MANIFEST.MF"), StandardCharsets.UTF_8)
                .contains("Automatic-Module-Name: org.macrofocus.kts"));
        assertEquals(KTS_GEOMETRY, inspect(result.get("test/Uses.class")).get("super"));
        assertArrayEquals(entries.get("test/Plain.class"), result.get("test/Plain.class"));
        assertArrayEquals(bytes("data"), result.get("org/macrofocus/kts/data.txt"));
        assertFalse(remapper.jarReferences(out));

        Path plain = dir.resolve("plain.jar");
        write(plain, Map.of("test/Plain.class", classBytes("test/Plain", "java/lang/Object", "x")));
        assertFalse(remapper.jarReferences(plain));
    }

    @Test
    void kotlinModuleOfJtsIsRefused(@TempDir Path dir) throws IOException {
        Path in = dir.resolve("relocated.jar");
        write(in, Map.of("META-INF/jts.kotlin_module", bytes("\u0000org/locationtech/jts/geom")));
        assertThrows(IOException.class, () -> remapper.remapJar(in, dir.resolve("out.jar")));
    }

    // -----------------------------------------------------------------------------------------------------------

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    /** A class extending {@code superName}, with a field, a method, a constant, a cast, an SMAP and Kotlin metadata. */
    private static byte[] classBytes(String name, String superName, String constant) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, superName, null);
        cw.visitSource("Uses.kt", "SMAP\nUses.kt\nKotlin\n*S Kotlin\n*F\n+ 1 Geometry.kt\n" + superName + "\n*E\n");
        AnnotationVisitor av = cw.visitAnnotation("Lkotlin/Metadata;", true);
        AnnotationVisitor d1 = av.visitArray("d1");
        d1.visit(null, "\u0000binary");
        d1.visitEnd();
        AnnotationVisitor d2 = av.visitArray("d2");
        d2.visit(null, "L" + superName + ";");
        d2.visit(null, "Point");
        d2.visitEnd();
        av.visitEnd();
        FieldVisitor fv = cw.visitField(Opcodes.ACC_PUBLIC, "geometry", "L" + superName + ";", null, null);
        fv.visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "apply", "(L" + superName + ";)L" + superName + ";", null, null);
        mv.visitCode();
        mv.visitLdcInsn(constant);
        mv.visitInsn(Opcodes.POP);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitTypeInsn(Opcodes.CHECKCAST, superName);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static Map<String, Object> inspect(byte[] bytes) {
        Map<String, Object> seen = new LinkedHashMap<>();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                seen.put("super", superName);
            }

            @Override
            public void visitSource(String source, String debug) {
                seen.put("smap", debug);
            }

            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public AnnotationVisitor visitArray(String name) {
                        List<Object> values = new ArrayList<>();
                        seen.put(name, values);
                        return new AnnotationVisitor(Opcodes.ASM9) {
                            @Override
                            public void visit(String n, Object value) {
                                values.add(value);
                            }
                        };
                    }
                };
            }

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                seen.put("field", descriptor);
                return null;
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                seen.put("method", descriptor);
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitLdcInsn(Object value) {
                        seen.put("ldc", value);
                    }

                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                        seen.put("checkcast", type);
                    }
                };
            }
        }, 0);
        return seen;
    }

    private static void write(Path jar, Map<String, byte[]> entries) throws IOException {
        try (OutputStream raw = Files.newOutputStream(jar); ZipOutputStream out = new ZipOutputStream(raw)) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
    }

    private static Map<String, byte[]> read(Path jar) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(jar))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                entries.put(e.getName(), in.readAllBytes());
            }
        }
        return entries;
    }
}
