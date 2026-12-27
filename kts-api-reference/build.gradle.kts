/*
 * Copyright (c) 2026 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
// The API reference of kts.macrofocus.org/documentation/api/: kts-core and kts-kotlin in one Dokka publication.
// A project without sources, as Dokka leaves the aggregating project's own sources out.
// ./gradlew :kts-api-reference:dokkaGeneratePublicationHtml writes build/dokka/html
plugins {
    id("org.jetbrains.dokka")
}
// No dependency on anything from Macrofocus but KTS (checkStandalone)
apply(from = file("../gradle/standalone.gradle.kts"))

dependencies {
    dokka(project(":kts-core"))
    dokka(project(":kts-kotlin"))
}

dokka {
    moduleName.set("KTS")
    // The version of KTS, not that of the build that includes it (Macrofocus's)
    moduleVersion.set(provider { project(":kts-core").version.toString() })
    pluginsConfiguration.html {
        homepageLink.set("https://kts.macrofocus.org/")
        // The footer of every page, those of kts-core and kts-kotlin too (set in their builds)
        footerMessage.set(file("../gradle/api-reference-footer.html").readText().trim())
    }
}
