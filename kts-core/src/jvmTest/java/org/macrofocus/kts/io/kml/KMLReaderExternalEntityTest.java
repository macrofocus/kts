/*
 * Copyright (c) 2026 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */

package org.macrofocus.kts.io.kml;

import com.sun.net.httpserver.HttpServer;
import junit.framework.TestCase;
import org.macrofocus.kts.geom.Geometry;
import org.macrofocus.kts.io.ParseException;

import java.io.File;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A KML cannot make {@link KMLReader} open a file or a network connection.
 *
 * @author Luc Girardin
 */
public class KMLReaderExternalEntityTest extends TestCase {
    private static final String SECRET = "12.5,42.25";

    private File file;
    private HttpServer server;
    private final AtomicInteger requests = new AtomicInteger();

    public KMLReaderExternalEntityTest(String name) {
        super(name);
    }

    @Override
    protected void setUp() throws Exception {
        file = File.createTempFile("kml", ".txt");
        Files.write(file.toPath(), SECRET.getBytes(StandardCharsets.UTF_8));
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            requests.incrementAndGet();
            byte[] body = SECRET.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @Override
    protected void tearDown() {
        server.stop(0);
        file.delete();
    }

    private String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/x";
    }

    /** The KML is refused, without showing the secret in the message nor reaching the server. */
    private void assertRefused(String kml) {
        try {
            Geometry geometry = new KMLReader(Collections.singletonList("altitudeMode")).read(kml);
            fail(kml + ": " + geometry + " " + geometry.getUserData());
        } catch (ParseException e) {
            assertFalse(kml, String.valueOf(e.getMessage()).contains("42.25"));
        }
        assertEquals(kml, 0, requests.get());
    }

    private static String point(String doctype, String altitudeMode, String coordinates) {
        return "<?xml version=\"1.0\"?>" + doctype + "<Point><altitudeMode>" + altitudeMode + "</altitudeMode><coordinates>" +
                coordinates + "</coordinates></Point>";
    }

    public void testExternalEntityInAttribute() {
        for (String uri : new String[]{file.toURI().toString(), url()}) {
            assertRefused(point("<!DOCTYPE Point [<!ENTITY x SYSTEM \"" + uri + "\">]>", "&x;", "1.0,1.0"));
        }
    }

    public void testExternalEntityInCoordinates() {
        for (String uri : new String[]{file.toURI().toString(), url()}) {
            assertRefused(point("<!DOCTYPE Point [<!ENTITY x SYSTEM \"" + uri + "\">]>", "absolute", "&x;"));
        }
    }

    public void testExternalDocumentType() {
        assertRefused(point("<!DOCTYPE Point SYSTEM \"" + url() + "\">", "absolute", "1.0,1.0"));
        assertRefused(point("<!DOCTYPE Point PUBLIC \"-//x//y\" \"" + url() + "\">", "absolute", "1.0,1.0"));
    }

    public void testExternalParameterEntity() {
        assertRefused(point("<!DOCTYPE Point [<!ENTITY % x SYSTEM \"" + url() + "\"> %x;]>", "absolute", "1.0,1.0"));
    }

    public void testAnyDocumentType() {
        assertRefused(point("<!DOCTYPE Point>", "absolute", "1.0,1.0"));
        assertRefused(point("<!DOCTYPE Point [<!-- see [1] -->]>", "absolute", "1.0,1.0"));
        // A point in the text of an entity
        assertRefused(point("<!DOCTYPE Point [<!ENTITY x \"]><Point><coordinates>9,9</coordinates></Point>\">]>", "absolute", "1.0,1.0"));
    }

    public void testEntitiesOfTheDocumentAreNotExpanded() {
        assertRefused(point("<!DOCTYPE Point [<!ENTITY x \"5\">]>", "absolute", "&x;,1.0"));
        StringBuilder doctype = new StringBuilder("<!DOCTYPE Point [<!ENTITY a0 \"1.0,1.0 \">");
        for (int i = 1; i < 30; i++) {
            doctype.append("<!ENTITY a").append(i).append(" \"&a").append(i - 1).append(";&a").append(i - 1).append(";\">");
        }
        assertRefused(point(doctype.append("]>").toString(), "absolute", "&a29;"));
    }

    public void testPredefinedEntitiesAndCharacters() throws ParseException {
        Geometry geometry = new KMLReader(Collections.singletonList("altitudeMode"))
                .read(point("", "a &amp; b", "1&#46;5,2.0"));
        assertEquals("POINT (1.5 2)", geometry.toText());
        assertEquals(Collections.singletonMap("altitudeMode", "a & b"), geometry.getUserData());
    }
}
