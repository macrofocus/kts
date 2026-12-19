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
