KTS Topology Suite
==================

KTS is a port of the [JTS Topology Suite](https://github.com/locationtech/jts) to Kotlin Multiplatform. It provides
planar geometry following the Simple Features model of the Open Geospatial Consortium:

- spatial predicates (intersects, contains, touches, relate, ...);
- overlay (union, intersection, difference), buffers and simplification;
- triangulation, spatial indexes, linear referencing and polygonal coverages;
- WKT and WKB.

**Website: [kts.macrofocus.org](https://kts.macrofocus.org/)**, with the
[developer guide](https://kts.macrofocus.org/documentation/), the
[API reference](https://kts.macrofocus.org/documentation/api/), [examples](https://kts.macrofocus.org/examples/) and
[benchmarks](https://kts.macrofocus.org/benchmarks/).

KTS covers JTS 1.20.0 and runs on these targets:

| Platform                       | Kotlin target                   | Published                   |
|--------------------------------|---------------------------------|-----------------------------|
| JVM (Java 17 and later)        | `jvm`                           | yes                         |
| JavaScript (browser, Node.js)  | `js`                            | yes                         |
| WebAssembly (browser, Node.js) | `wasmJs`                        | yes                         |
| macOS (Apple silicon)          | `macosArm64`                    | yes                         |
| Linux                          | `linuxX64`, `linuxArm64`        | yes                         |
| Windows                        | `mingwX64`                      | yes                         |
| iOS and iPadOS                 | `iosArm64`, `iosSimulatorArm64` | yes                         |
| Android                        | `jvm` (`androidTarget` from source) | through the JVM artifact |

KTS is developed by [Macrofocus GmbH](https://www.macrofocus.com/) and [Luc Girardin](https://www.girardin.org/luc/).
It is not a project of the Eclipse Foundation or of LocationTech, and JTS is a trademark of the Eclipse Foundation.

KTS does the spatial computation of [MOLAP](https://www.molap.org/), the data frame library of Kotlin Multiplatform
by Macrofocus: its geometry columns hold KTS geometries, and its spatial and nearest joins, overlay, clip, dissolve and
buffer, its reprojection and its GeoParquet and WKB columns are computed with KTS, on every target MOLAP runs on.

## How KTS differs from JTS

- **The same algorithms on every Kotlin target.** One common Kotlin code base gives the same geometry on the JVM, in
  the browser and in native executables. It replaces a JVM-only library, or several ports (JTS, JSTS, GEOS) that
  differ from one another.
- **The API of JTS, in its own package.** KTS keeps the subpackages, class names and method signatures of JTS:
  `org.locationtech.jts.geom.Geometry` becomes `org.macrofocus.kts.geom.Geometry`. JTS's documentation, JavaDoc and
  Stack Overflow answers apply to KTS.
- **Binary compatibility with jts-core on the JVM, checked by the build.** A library compiled against JTS, such as
  GeoTools or the geo module of Kotlin DataFrame, runs on KTS without being recompiled once `kts-remap` has moved its
  bytecode to KTS's packages. On every build, `:kts-core:jtsCompat` runs JTS's own test suites against KTS and
  compares the two APIs (see [Compatibility with JTS](#compatibility-with-jts)).
- **Kotlin extensions** (`kts-kotlin`): a DSL to build geometries, operators, faster structures (a packed Hilbert
  R-tree, point and region locators), concurrent bulk operations with coroutines, geography on the sphere, GeoJSON,
  drawing to any path API, and `kotlinx.serialization` serializers.

## Installation

KTS is on Maven Central from version 2027.0.0, group `org.macrofocus`: no repository to add. Versions 0.32.0 and
earlier are only in the Maven repository of Macrofocus, `https://maven.macrofocus.com/releases`.

2027.0.0 is a pre-release of 2027.1.0, planned for 1 January 2027: it is complete and tested, but its number does not
say that it is a pre-release, and build tools treat it as any other version.

| Artifact                           | Contents                                              |
|------------------------------------|-------------------------------------------------------|
| `org.macrofocus:kts-core`          | The port of `jts-core`                                |
| `org.macrofocus:kts-kotlin`        | The Kotlin extensions                                 |
| `org.macrofocus:kts-remap`         | The bytecode remapper (library and `-cli` jar)        |
| plugin `org.macrofocus.kts-remap`  | The Gradle plugin that runs the remapper              |

### Gradle, Kotlin Multiplatform

```kotlin
repositories {
    mavenCentral()
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("org.macrofocus:kts-core:2027.0.0")
            implementation("org.macrofocus:kts-kotlin:2027.0.0") // optional: the Kotlin extensions
        }
    }
}
```

Gradle selects each target's variant from the module metadata (`kts-core-jvm`, `kts-core-js`, `kts-core-wasm-js`,
`kts-core-macosarm64`, and so on). In a JVM-only Gradle build, depend on `org.macrofocus:kts-core:2027.0.0` the same way.

### Maven

Maven does not read Gradle module metadata, so depend on the JVM artifact directly:

```xml
<dependency>
  <groupId>org.macrofocus</groupId>
  <artifactId>kts-core-jvm</artifactId>
  <version>2027.0.0</version>
</dependency>
```

## Quick start

```kotlin
import org.macrofocus.kts.io.WKTReader

val reader = WKTReader()
val a = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
val b = reader.read("POLYGON ((5 5, 15 5, 15 15, 5 15, 5 5))")

a.intersects(b)            // true
a.intersection(b).area     // 25.0
a.union(b).buffer(1.0)     // a polygon around both squares
a.distance(b)              // 0.0
```

The [developer guide](kts-samples/src/docs/asciidoc/KTS%20Developer%20Guide.adoc) has the same examples in Java,
Scala, Groovy, Clojure and Python, along with chapters on geometry, operations, each platform and the Kotlin
extensions.

## Replacing JTS

Your own code only changes its imports, from `org.locationtech.jts` to `org.macrofocus.kts`. Libraries compiled
against JTS need their bytecode moved too. `kts-remap` handles them in one of two ways.

**In a Gradle build**, use the plugin `org.macrofocus.kts-remap`. It is an artifact transform that rewrites the jars
that name JTS as Gradle resolves them:

The plugin is on Maven Central, not on the Gradle Plugin Portal, so `settings.gradle.kts` lists Maven Central among the
repositories of the plugins:

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}
```

```kotlin
// build.gradle.kts
plugins { id("org.macrofocus.kts-remap") version "2027.0.0" }
ktsRemap {
    remapJvmClasspaths()                                // the compile and runtime classpaths of the JVM
    substituteJts("org.macrofocus:kts-core-jvm:2027.0.0") // jts-core and jts-io-common resolve to KTS
}
```

`checkNoJts` (part of `check`) then fails if a runtime classpath still holds or names JTS, for example a library that
bundles its own copy. Android variants are left alone.

Some code names JTS on purpose in strings, for instance the class names of serialized data. Mark such a class with an
annotation named `KeepJtsNames`, declared by you in any package. The transform then keeps its strings, and
`checkNoJts` accepts them.

**On a single jar**, run the command line:

```shell
java -jar kts-remap-2027.0.0-cli.jar library.jar library-kts.jar   # --reverse moves KTS back to JTS
```

`kts-remap` rewrites class names, descriptors, signatures, annotations, module descriptors, string constants, the
SMAP and the Kotlin metadata. It also maps `com.vividsolutions.jts` (JTS 1.15 and earlier). It is written in Java,
with ASM as its only dependency.

## Compatibility with JTS

`./gradlew :kts-core:jtsCompat` runs JTS's own tests, as JTS publishes them and without changes:

- the unit tests (`org.locationtech.jts:jts-core:1.20.0:tests`, from Maven Central): 2,201 tests;
- the XML conformance suite, all of its files, with JTS's test runner (from the sources of the 1.20.0 tag, checked
  against their SHA-256): 10,297 tests.

Each suite runs twice: once compiled against jts-core, and once remapped by `kts-remap` and run against kts-core.
The task also compares the API of jts-core with that of KTS as the JVM links it: classes, members, supertypes,
finality and serialized forms. It fails on any test that fails only with KTS, and on any API difference, unless
[`kts-core/jtsCompat-known.txt`](kts-core/jtsCompat-known.txt) lists it with a reason.

With 0.31.0, both libraries pass the same 10,152 XML tests. jts-core passes 2,145 unit tests and kts-core 2,086; all
of the difference is listed as known. These are the known differences:

- **Final classes and methods** (556). They are final in KTS, as is Kotlin's default, but open in JTS, so a subclass
  compiled against JTS fails to link. The JTS-based libraries we checked subclass or override none of them: GeoTools
  35 (gt-api, gt-main, gt-referencing, gt-metadata, gt-shapefile, gt-xml) and Kotlin DataFrame's `dataframe-geo`
  1.0.0. In those, every reference to JTS links against KTS, apart from the two classes named below.
- **Less visible members** (47). 43 are the constructors of JTS's static utility classes, such as `Orientation`, which
  are Kotlin objects in KTS. The others are `CoordinateXYM.m` and `PackedCoordinateSequence`'s `dimension` and
  `measures`, which are Kotlin properties overriding those of the coordinate interfaces rather than protected
  fields, and `LinearLocation.clone()`.
- **Classes and members not ported yet**: the GML 2 reader, `LocationIndexedLine`, `util.PriorityQueue`, the AWT
  classes (`ShapeWriter`, and `ShapeReader`, which GeoTools' `JTS.toGeometry(Shape)` uses) and a few others. The
  readers and writers of `jts-io-common`, such as GeoJSON's, are not part of KTS either: `dataframe-geo`'s geocoder
  uses `GeoJsonReader`.
- **Other differences**: `Cloneable` is missing on the geometries. The Java serialized forms of `Envelope`,
  `GeometryFactory`, `PrecisionModel`, `Point`, `LineString` and the packed coordinate sequences differ from JTS's, so
  exchange geometries with JTS as WKB or WKT.

## Kotlin extensions (kts-kotlin)

`kts-kotlin` adds an API for Kotlin on top of `kts-core` (package `org.macrofocus.kts`), for every target of `kts-core`:

```kotlin
val factory = geometryFactory(srid = 4326, storage = CoordinateStorage.PackedDouble)
val shape = factory.build {
    polygon {
        xy(0, 0); xy(10, 0); xy(10, 10); xy(0, 10)          // rings are closed automatically
        hole { xy(2, 2); xy(4, 2); xy(4, 4) }
    }
}
val ring = shape - shape.buffer(-1.0) { join = Join.Mitre }  // + - and or xor
val all = parcels.unionAll()                                 // cascaded union
shape.forEachXY { x, y -> /* no Coordinate allocated */ }
val mercator = shape.transformCoordinates { y = ln(tan(PI / 4 + y * PI / 360)) * 180 / PI }
```

These features are about performance:

* **The DSL** packs vertices in a `DoubleArray`. With `CoordinateStorage.PackedDouble`, that array becomes the
  coordinate sequence, without a `Coordinate` per vertex. This is about 2x faster than
  `createLineString(Array<Coordinate>)`.
* **`PackedRTree`** is a static Hilbert-packed R-tree, after Flatbush. On 1,000,000 boxes it builds 3x faster than
  `HPRtree` and 15x faster than `STRtree`. Its queries take about as long as `HPRtree`'s and are 3x faster than
  `STRtree`'s. It also offers an inline `query` that builds no list, and k-nearest `neighbors`.
* **`PointLocator`** tells which side of a polygon a point is on. It keeps the segments packed in horizontal bands and
  allocates nothing per point. It is 8-9x faster than `IndexedPointInAreaLocator` and 10x faster than
  `PreparedGeometry.contains(Point)`. It uses the same robust orientation, so the results are identical.

The following features also have coroutine and `Flow` variants of their bulk operations, which run on
`Dispatchers.Default` by default. Times were measured on a 20-core Mac.

* **`RegionLocator<T>`** finds the region under a point, for hit testing on a map. It combines a `PackedRTree`, a
  `PointLocator` per polygon and a tolerance for lines and points. When several regions match, it returns the first
  in the order given.
  - 1,000,000 points among 2,500 polygons take 487 ms, against 925 ms for `STRtree` plus `PreparedGeometry`.
  - `locateAll(xs, ys)` runs concurrently and takes 38 ms.
  - `Flow.locateIn(locator)` pairs a stream of points with their regions.
* **`emitPath(sink, transform, tolerance, clip)`** sends geometries to any `PathSink`, such as a Compose or Skia path,
  straight from the coordinate sequences. It skips vertices closer than the tolerance on screen, holes smaller than
  it, and parts outside the clip. A `PackedPath` records the result for cheap replay, and `toPackedPaths` records many
  concurrently.
* **Geography in degrees**: `haversineDistance`, `geodesicLength` and `geodesicArea`, `WebMercator` (a `ViewTransform`
  that composes with `then`), `geoEnvelopeAround(lon, lat, meters)`, `splitAtAntimeridian()` and `bufferMeters()`.
* **`GeoJson`** reads and writes GeoJSON straight into packed arrays. It reads 4.2 MB in 29 ms, against 55 ms for
  kotlinx's `parseToJsonElement`, which builds no geometry. `features()` reads a collection lazily as a `Sequence`, and
  `featureFlow()` parses it off the collecting thread.
* **`spatialJoin(left, right, predicate)`** prepares the right side once and tests the converse predicate.
  - 200,000 points against 2,500 polygons take 264 ms, or 43 ms with `spatialJoinConcurrently`.
  - `spatialJoinFlow` emits pairs as each chunk finishes.
  - `PackedRTree.join` pairs two trees.
* **`unionAllConcurrently()`** groups geometries along the Hilbert curve before unioning them. 2,500 polygons take
  173 ms, against 756 ms for `unionAll()`.
* **Also:**
  - `userData<T>()`;
  - `labelPoint()`, the pole of inaccessibility;
  - `equalsNormalized` and `shapeDistance`, for tests;
  - kotlinx.serialization serializers: `GeometryGeoJsonSerializer` (a GeoJSON object in JSON),
    `GeometryWktSerializer` and `EnvelopeSerializer`.

To run the benchmarks: `./gradlew :kts-kotlin:jvmTest -Pkts.benchmark=true --tests '*Benchmark*'`

## Building and testing

```shell
git clone https://github.com/macrofocus/kts.git
cd kts
./gradlew publishToMavenLocal           # ~/.m2/repository/org/macrofocus/kts-core/
./gradlew :kts-core:jvmTest             # KTS's tests and the Java tests of JTS, on the JVM
./gradlew :kts-core:jtsCompat           # JTS's own tests and API, against kts-core
./gradlew :kts-core:jsTest              # JavaScript
./gradlew :kts-core:wasmJsNodeTest      # WebAssembly
./gradlew :kts-core:macosArm64Test      # native, on a Mac with Apple silicon (linuxX64Test on Linux, mingwX64Test on Windows)
./gradlew checkKotlinAbi                # the public API against the dumps in kts-core/api and kts-kotlin/api
```

The public API of kts-core and kts-kotlin is recorded in their `api/` folders: the JVM's in `<module>.api`, every
target's klib in `<module>.klib.api`. `check` fails when the API differs from them. A deliberate change is recorded
with `./gradlew updateKotlinAbi`, and the changed dumps are committed with it, which shows every change of the API in review.

The iOS targets are built by default (`ktsTargetiOS=true` in `gradle.properties`; `-PktsTargetiOS=false` leaves them
out, but the API check then fails, as the dumps list them), and `-PktsTargetAndroid=true` adds an Android target. `kts-remap` is a
separate build (`kts-remap/`), included by this one.

To build only the library distributions:

| Target      | Command                                                     | Output                                     |
|-------------|-------------------------------------------------------------|--------------------------------------------|
| JVM         | `./gradlew :kts-core:jvmJar`                                | `kts-core/build/libs/kts-core-jvm.jar`     |
| JavaScript  | `./gradlew :kts-core:jsBrowserProductionLibraryDistribution`     | `kts-core/build/dist/js/productionLibrary`     |
| WebAssembly | `./gradlew :kts-core:wasmJsBrowserProductionLibraryDistribution` | `kts-core/build/dist/wasmJs/productionLibrary` |
| Native      | `./gradlew :kts-core:assemble`                              | `kts-core/build/bin/`                      |

KTS depends on nothing from Macrofocus except itself. `checkStandalone`, part of `check`, fails otherwise.

## Publishing

For the maintainers. `./publish.sh macrofocus|central|all` publishes kts-core, kts-kotlin and kts-remap (with the
marker of its Gradle plugin) in the version of `build.gradle.kts`, every target included (iOS too), from
a Mac with Apple silicon, the one host where Kotlin/Native builds them all. Maven Central never takes a version twice, so
a release there is complete or not made.

| Where                | Gradle task                                      | What it needs (`~/.gradle/gradle.properties`)              |
|----------------------|--------------------------------------------------|-------------------------------------------------------------|
| Maven Central        | `publishToMavenCentral`                          | `mavenCentralUsername`, `mavenCentralPassword`: a user token of the Central Portal account of the namespace `org.macrofocus`; the signing key (below) |
| maven.macrofocus.com | `publishAllPublicationsToMacrofocusRepository`   | `reposilite.user`, `reposilite.password`                     |

The publications are set up by `com.vanniktech.maven.publish.base` (`build.gradle.kts`, `kts-remap/build.gradle.kts`)
and `gradle/publishing.gradle.kts`: the POM that Central requires, a sources jar and a javadoc jar (Dokka's HTML for
kts-core and kts-kotlin, Javadoc for kts-remap) beside every artifact, and a GPG signature of every file. The key is
taken from `signingInMemoryKey` (and `signingInMemoryKeyPassword`), as a CI gives it through
`ORG_GRADLE_PROJECT_signingInMemoryKey`, or else through `gpg` from `signing.gnupg.keyName`, `signing.gnupg.passphrase`
and `signing.gnupg.homeDir`. Without a key nothing is signed, which `publishToMavenLocal` accepts and Central does not.

Beside every artifact is also its SBOM, `<artifact>-<version>-cyclonedx.json` (CycloneDX 1.6, `gradle/sbom.gradle.kts`):
the dependencies that publication brings to its users, for each target its own (`./gradlew cyclonedxPublicationBoms`
writes them to `build/reports/cyclonedx-publications/`).

`publishToMavenCentral` uploads a deployment per build (kts, kts-remap) that waits, validated, in
<https://central.sonatype.com/publishing/deployments> until *Publish* is pressed there (or *Drop*);
`publishAndReleaseToMavenCentral` publishes it without asking.

## Versions and compatibility

From 2027, KTS uses calendar versions, `YYYY.R.patch`, as [MOLAP](https://www.molap.org/) does: the year, the number of
the release within that year, starting at 1, and the number of the patch. `2027.0.0`, the pre-release of `2027.1.0`, follows 0.32.0. They are not
semantic versions, and KTS counts its own releases: the same number does not mean that it goes with that release of
MOLAP.

- **During 2027**, the API may still change in a feature release (`2027.2.0`, `2027.3.0`, …). The release notes list
  every breaking change. Patches only fix.
- **From 2028**, breaking changes come only in the first release of a year (`2028.1.0`).

## Releases

See [RELEASE_NOTES.md](RELEASE_NOTES.md). Version 0.30.0 moves KTS out of the packages of JTS, which breaks existing
users; the notes explain how to migrate.

## Licence

KTS is open source and, like JTS, dual-licensed under:

* the [Eclipse Public License 2.0](https://www.eclipse.org/legal/epl-v20.html) ([LICENSE_EPLv2.txt](LICENSE_EPLv2.txt));
* the [Eclipse Distribution License 1.0](https://www.eclipse.org/org/documents/edl-v10.php), a BSD-style licence
  ([LICENSE_EDLv1.txt](LICENSE_EDLv1.txt)).

KTS is a derivative work of JTS. The copyright of the original JTS code remains with its authors.
