/*
 * Copyright (c) 2026 Macrofocus GmbH. All Rights Reserved.
 */
package org.macrofocus.kts.remap.gradle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KtsRemapExtensionTest {
    @Test
    void jvmClasspaths() {
        for (String name : new String[] {"compileClasspath", "runtimeClasspath", "testRuntimeClasspath",
                "jvmCompileClasspath", "jvmTestRuntimeClasspath", "composeRuntimeClasspath"}) {
            assertTrue(KtsRemapExtension.isJvmClasspath(name), name);
        }
        for (String name : new String[] {"jsCompileClasspath", "wasmJsRuntimeClasspath", "metadataCompileClasspath",
                "macosArm64CompileKlibraries", "androidDebugCompileClasspath", "debugCompileClasspath",
                "releaseUnitTestRuntimeClasspath", "freeDebugAndroidTestRuntimeClasspath", "implementation"}) {
            assertFalse(KtsRemapExtension.isJvmClasspath(name), name);
        }
    }
}
