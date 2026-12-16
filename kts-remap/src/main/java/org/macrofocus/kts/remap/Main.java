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

import java.nio.file.Path;

/**
 * Rewrites a jar compiled against JTS so that it runs on KTS:
 * {@code java -jar kts-remap.jar [--reverse] input.jar output.jar}. With {@code --reverse}, KTS is moved back to JTS.
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws Exception {
        boolean reverse = false;
        int i = 0;
        if (args.length > 0 && args[0].equals("--reverse")) {
            reverse = true;
            i++;
        }
        if (args.length - i != 2) {
            System.err.println("Usage: java -jar kts-remap.jar [--reverse] input.jar output.jar");
            System.exit(2);
        }
        JtsRemapper remapper = reverse ? JtsRemapper.ktsToJts() : JtsRemapper.jtsToKts();
        int changed = remapper.remapJar(Path.of(args[i]), Path.of(args[i + 1]));
        System.out.println(args[i + 1] + ": " + changed + " entries rewritten");
    }
}
