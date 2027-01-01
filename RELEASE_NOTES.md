KTS Release Notes
=================

Group `org.macrofocus`, on <https://maven.macrofocus.com/releases>.

## 2027.1.0 (2027-01-01)

- **The release that 2027.0.0 was the pre-release of.** The code and the API are those of 2027.0.0, itself those of
  0.32.0: nothing to change but the version and, coming from Maven Central, the repository.
- **On maven.macrofocus.com only, no longer on Maven Central**, which keeps 2027.0.0. Add
  `maven("https://maven.macrofocus.com/releases")` to the repositories of the build, and to those of `pluginManagement` for
  the Gradle plugin `org.macrofocus.kts-remap`.
- The javadoc jars of the platforms, such as `kts-core-jvm`, have a README that leads to the API reference, which only those
  of `kts-core` and `kts-kotlin` contain.
- For coding assistants: [llms.txt](https://kts.macrofocus.org/llms.txt) and
  [llms-full.txt](https://kts.macrofocus.org/llms-full.txt), a summary of the library whose code is compiled with the samples.
- The guide corrected: of GML 2, only the writer is ported.

## 2027.0.0 (2026-12-28), pre-release

- **The first version on Maven Central**: `kts-core`, `kts-kotlin`, `kts-remap` and its Gradle plugin, for every target,
  iOS included. No repository to add.
- **A pre-release of 2027.1.0**, planned for 1 January 2027, with the calendar versions KTS uses from then on
  ([Versions and compatibility](README.md#versions-and-compatibility)).

## 0.32.0 (2026-12-28)

- **Security fix: `KMLReader` (JVM) no longer reads external entities.** A crafted KML could make it read a local file or
  open a network connection, in 0.31.0 and earlier. It now refuses a KML with a document type (`DOCTYPE`), which KML does
  not need, with a `ParseException`, and always uses the XML parser of the JDK. JTS 1.20.0 has the same flaw, fixed for its
  next release.
- **Faster, with the same results**: many operations avoid work whose result was thrown away, and allocate less. The
  results are the same to the last bit, in the same order, and nothing changes in the API.
  - Distances (`DistanceOp`, `IndexedFacetDistance`, the discrete Hausdorff and Fréchet distances, linear referencing),
    snapping, noding and `KdTree` compute the exact distance only where a bound cannot decide.
  - The sorted map and the priority queue that kts-core uses instead of Java's (union, overlay of points, buffers,
    nearest neighbours of `STRtree`), the building of an `STRtree`, and the lookup of equal edges in buffers and overlays.
  - Delaunay triangulations, Voronoi diagrams and concave hulls; the simplifiers (Visvalingam-Whyatt no longer scans the
    line for each vertex removed); coverages, polygonizing and validation; reading and writing WKT and WKB.
- These shortcuts rely on `Coordinate.distance` being the planar distance and on `Coordinate.compareTo` comparing x, then
  y, as documented. A subclass of `Coordinate` that redefines them may get other results than before. The coordinates of
  an `Edge` must not change once it is in an `EdgeList`.

## 0.31.0 (2026-12-20)

- `GeometryExtracter` (`org.macrofocus.kts.geom.util`) is ported, on every target. It extracts the components of a
  geometry by type name, such as `Geometry.TYPENAME_LINESTRING`. On the JVM it also has JTS's deprecated constructor
  and `extract` methods that take a `java.lang.Class`, so code compiled against JTS links to it. JTS's
  `GeometryExtracterTest` runs again.
- **JTS's protected and public fields are fields on the JVM**, next to JTS's getters and setters, where KTS had
  Kotlin properties: code compiled against JTS that reads or writes them now links. This covers 38 members, among
  them `Geometry`'s `factory`, `SRID` and `envelope`, `AbstractSTRtree.root`, `LineIntersector`'s `isProper` and
  `precisionModel`, the labels, edges and nodes of `geomgraph` and `planargraph`, and the bounds of the index nodes.
  - In Kotlin the properties keep their names (`geometry.factory`, `edge.label`), and JTS's getters and setters
    are there too (`getFactory()`, `getLabel()`, `setSRID(…)`).
  - Where JTS's getter computes something, the Kotlin property now means JTS's field and the getter keeps the
    computation: `LineIntersector.isProper()` (the property is the flag alone), `AbstractSTRtree.getRoot()` (builds
    the tree first), `Polygonizer.getDangles()` (polygonizes first) and `HCoordinate.getX()`/`getY()` (divided by
    `w`; the properties `x` and `y` are the homogeneous values).
  - The getters and setters are open where JTS's are, in the classes that are open.
  - `LinearRing.reverseInternal()` and `geomgraph.Edge.computeIM(…)` are public, as in JTS.
  - Two more of JTS's unit tests pass (`STRtreeTest`, whose subclass reads `root`): 2,086 of 2,201.
- **Opened for GeoTools**: `GeometryFactory.createPolygon()`, `createPolygon(LinearRing)` and
  `coordinateSequenceFactory`, which GeoTools' `CurvedGeometryFactory` overrides, and `CoordinateSequences`, which
  GeoTools extends. `CoordinateSequences` is a class with its functions in a companion object rather than a Kotlin
  object: Kotlin code that imported its functions one by one imports them from `CoordinateSequences.Companion`.
- **Fixed**: `HCoordinate(HCoordinate, HCoordinate)` read the other coordinates divided by `w` rather than their
  homogeneous values, as JTS does, which gave wrong results when `w` was not 1.
- **Fixed in kts-remap**: a JVM target of Kotlin Multiplatform could not depend on a Java (or `kotlin("jvm")`) project
  of the same build. Its runtime classpath failed with "cannot choose between the following variants" (`classes`,
  `resources`): the plugin marked jars as not remapped, but not these directories. Now the project's jar, remapped,
  is used.

## 0.30.0 (2026-12-16)

### Breaking: KTS now has its own package

Up to 0.25.0, kts-core declared its classes in JTS's own packages (`org.locationtech.jts`). That made it a drop-in
replacement for jts-core, but the two libraries could not both be on a classpath, and KTS looked as if it were part of
JTS. From 0.30.0, kts-core is in **`org.macrofocus.kts`**, alongside kts-kotlin:

| Up to 0.25.0                            | From 0.30.0                           |
|-----------------------------------------|---------------------------------------|
| `org.locationtech.jts.geom.Geometry`    | `org.macrofocus.kts.geom.Geometry`    |
| `org.locationtech.jts.io.WKTReader`     | `org.macrofocus.kts.io.WKTReader`     |
| `org.locationtech.jts.index.strtree.*`  | `org.macrofocus.kts.index.strtree.*`  |

Only the package prefix changes. The subpackages, class names, members and signatures are the same as before, and
still those of JTS 1.20.0. On the JVM, the jar of kts-core is the automatic module `org.macrofocus.kts`.

### Migrating

1. **Your own code**: replace `org.locationtech.jts` with `org.macrofocus.kts` in its imports and fully qualified
   names. A textual replacement is enough:

   ```shell
   grep -rl 'org\.locationtech\.jts' src | xargs sed -i '' 's/org\.locationtech\.jts/org.macrofocus.kts/g'   # macOS
   grep -rl 'org\.locationtech\.jts' src | xargs sed -i 's/org\.locationtech\.jts/org.macrofocus.kts/g'      # Linux
   ```

2. **Libraries compiled against JTS** (GeoTools, Kotlin DataFrame's `dataframe-geo` and the like) no longer link
   against kts-core as they are. On the JVM, apply the Gradle plugin, which rewrites them as they are resolved and
   resolves `jts-core` to KTS:

   ```kotlin
   plugins { id("org.macrofocus.kts-remap") version "0.30.0" }
   ktsRemap {
       remapJvmClasspaths()
       substituteJts("org.macrofocus:kts-core-jvm:0.30.0")
   }
   ```

   Without Gradle, rewrite each jar once: `java -jar kts-remap-0.30.0-cli.jar library.jar library-kts.jar`.

3. **Builds that excluded `jts-core`** to avoid duplicate classes with kts-core can drop those excludes:
   `substituteJts` does the job.

4. **Strings that name JTS classes.** Some code that the remapper rewrites (one of your libraries compiled against
   JTS, say) names JTS classes on purpose, for example to read old serialized data. Mark its class with an annotation
   named `KeepJtsNames` (declare it yourself, in any package). The transform then leaves its string constants alone,
   and `checkNoJts` accepts them.

5. **Java serialization.** Streams now name the classes `org.macrofocus.kts.*`. The serialVersionUIDs are unchanged:
   13 classes that had none now declare the value they had before the rename, among them `DD`, the exceptions, the
   quadtree nodes and `SIRtree`.
   - **Streams written by KTS 0.25.0 and earlier** can be read by an `ObjectInputStream` whose `resolveClass` maps
     `org.locationtech.jts.` to `org.macrofocus.kts.`.
   - **Streams written by JTS itself** cannot be read that way for most geometries. The serialized fields of
     `Envelope`, `GeometryFactory`, `PrecisionModel`, `Point`, `LineString` and the packed coordinate sequences
     differ from JTS's (`SERIAL-FIELDS` in `kts-core/jtsCompat-known.txt`). Exchange such data as WKB or WKT
     instead.

Code that runs at run time and loads jars compiled against JTS (plug-ins, for instance) has no automatic remapping
yet: rewrite those jars with the command line first. A Java agent and a remapping class loader are planned.

### New

- **`kts-remap`** (`org.macrofocus:kts-remap`, Java, depends only on ASM 9.11.1) rewrites bytecode compiled against
  JTS so that it runs on KTS. It covers:
  - class names, descriptors, generic signatures and annotations;
  - module descriptors and string constants;
  - the SMAP, and the `d2` names of `@kotlin.Metadata`;
  - service files, manifests and the paths of jar entries;
  - `com.vividsolutions.jts` (JTS 1.15 and earlier) as well as `org.locationtech.jts`.

  Jar signatures are dropped. A `d1` or a `.kotlin_module` that names JTS is refused rather than corrupted.
  `--reverse` maps KTS back to JTS, for kts-core's packages only. kts-remap comes in three forms:
  - a library;
  - a command line (`-cli` jar, with ASM inside);
  - the Gradle plugin **`org.macrofocus.kts-remap`**, with an artifact transform, `remapJvmClasspaths()`,
    `substituteJts()` and the `checkNoJts` task.

  The plugin does not remap Android variants.
- **`jtsCompat`**: the build runs JTS's own test suites against KTS, unchanged and as JTS publishes them. Each runs
  once compiled against jts-core and once remapped onto kts-core, and the results are compared test by test:
  - the unit tests of `jts-core:1.20.0:tests` (2,201 tests): jts-core passes 2,145 and kts-core 2,083;
  - the XML conformance suite, all 127 files (10,297 tests): both pass the same 10,152.

  `JtsApiCompat` compares the two APIs as the JVM links them. Every difference is listed with its reason in
  `kts-core/jtsCompat-known.txt`. Most are classes and methods that are final in KTS but open in JTS (579 of them).
- **`checkStandalone`**: KTS depends on nothing from Macrofocus except itself.

### Fixed

- `IsSimpleOp`: a multipoint with an empty element is simple, as in JTS. It used to throw a `NullPointerException`.
  JTS's XML suite found this (`general/TestSimple.xml`, case 5).

### Known differences from JTS

These are the main ones; `kts-core/jtsCompat-known.txt` has the full list.

- 579 classes and methods are final in KTS (Kotlin's default) but open in JTS. Subclasses compiled against JTS fail
  to link.
- JTS's protected fields are Kotlin properties in KTS (86 members are less visible), for example
  `AbstractSTRtree.root`.
- Some classes are not ported: the GML 2 reader, `LocationIndexedLine`, `util.PriorityQueue`, the AWT classes and
  `GeometryExtracter`.
- `Cloneable` is missing on the geometries. The Java serialized forms of the main geometry classes differ from
  JTS's, so a stream written by JTS cannot be read by KTS.

## 0.25.0 (2026-12-10)

- `InlineEnumSet` is a `@JvmInline` value class: it replaces the deprecated `inline` modifier and compiles to the same
  class files.

## 0.24.0 (2026-12-09)

- Kotlin 2.5.0. The `macosX64` target is dropped.
- Fixes found by the compiler's warnings:
  - the GML separators threw on their first use;
  - `Debug` failed without its system property;
  - `QuadEdgeTriangle` skipped edges without a triangle;
  - `GeometryEditor` created a polygon when the operation returned null;
  - the `sym` of `PolygonizeGraph` was not nullable.

## 0.23.0 (2026-11-27)

- iOS targets, available from source with `-PktsTargetiOS=true`.
- `kts-kotlin`: the Kotlin extensions (DSL, `PackedRTree`, `PointLocator`, `RegionLocator`, GeoJSON, geography,
  concurrent bulk operations, serializers).
- `TreeSet.higher` and `lower` work off the JVM, and `Math.round(NaN)` matches the JVM there.

## 0.22.0 (2026-11-13)

- kts-core is built with the JDK that Gradle runs on rather than a JDK 17 toolchain. It still produces Java 17
  bytecode, compiled against the API of Java 17 (`-Xjdk-release=17`, `javac --release 17`). This keeps it building
  on later JDKs, where `java.util.EnumSet` is sealed.

## 0.21.0 (2026-10-30)

- **WebAssembly**: a new `wasmJs` target, as a library for the browser and Node.js. The pure-Kotlin implementations
  of the platform classes are shared between the native and WebAssembly targets (`nativeAndWasmMain`).
- **Binary compatibility with jts-core 1.20.0 on the JVM.** Code compiled against JTS now runs unchanged on kts-core,
  which at the time still shared JTS's packages. The Java tests of JTS, compiled against the official jts-core jar,
  give the same results with kts-core as with jts-core. This required:
  - `@JvmStatic` on about 320 methods that are static in JTS, and `@JvmField` on about 90 fields that are public or
    protected in JTS;
  - `Coordinate.z` as a public field with open `getZ()`/`setZ()`, and `Coordinate.setX`/`setY`;
  - on the JVM, `Writer`, `PrintWriter` and `StringWriter` as type aliases of the `java.io` classes, so that
    `WKTWriter.write(Geometry, java.io.Writer)` and its like match JTS;
  - `RelatePredicate` as an interface with static methods; `Bintree` items typed `Any`; `STRtree` and
    `AbstractSTRtree` taking and returning `ArrayList<ItemBoundable>`;
  - new members: `LineSegment.midPoint()`, `Triangle.length()`, `GraphComponent.getData`/`setData`, the `MAJOR`,
    `MINOR` and `PATCH` of `JTSVersion`, `Dimensions.setCentre` and `KMLWriter.write(Geometry, StringBuffer)`;
  - the classes that are commonly subclassed made open: the geometries, `GeometryFactory`, the coordinates and
    coordinate sequences, `PrecisionModel`, `GeometryEditor`, `AffineTransformation`, the WKT and WKB readers and
    writers, `Quadtree` and others, along with the methods JTS leaves non-final.
- The new `:kts-core:jtsCompat` task compiles JTS's Java tests against jts-core and runs them against both libraries.
  It fails on any test that fails only with kts-core.

## 0.20.0 (2026-10-21)

- **In step with JTS 1.20.0** (from 1.19.0). This brings in every change to JTS's core between the two releases:
  - the `operation.relateng` and `coverage` packages, and `GeometryRelate`;
  - `PolygonNodeTopology` (moved from `operation.valid.PolygonNode`);
  - `OffsetCurve` and `OffsetCurveSection`, `ConvexHull`, `HPRtree`;
  - `PolygonHoleJoiner` and `PolygonNoder`;
  - the handling of rings in the simplifiers, and alpha shapes in `ConcaveHull`.

  `JTSVersion` says 1.20.0. The Java tests of JTS 1.20.0 run on the JVM, including the coverage and
  `PolygonNodeTopology` tests.
- **Fixed:**
  - OverlayNG failed with "Ring edge missing" or "no outgoing edge found" on simple inputs. A Java `break` inside a
    `switch` in `MaximalEdgeRing` had been ported as a `break` that left the enclosing loop.
  - `EnumSet.remove()` added the element instead of removing it (JVM and Android).
  - `@Synchronized` methods were not synchronized on the JVM: it is now `kotlin.jvm.Synchronized` rather than an
    annotation that did nothing. `IndexedPointInAreaLocator.createIndex` is synchronized again, and
    `SortedPackedIntervalRTree.root` is `@Volatile`, as in JTS.
- The JavaScript library is still built as a single file (whole-program output).

## Earlier versions

The earlier versions are not in the Maven repository of Macrofocus.

- **0.2.1** (2026-03-22) and **0.2.0** (2025-07-21) cover the work since 0.1.0:
  - in step with JTS 1.19.0 (November 2022);
  - an Android target, built from source;
  - `MinimumAreaRectangle`, `Rectangle` and `CleanDuplicatePoints`;
  - `InlineEnumSet`, a set of enum values held in a single `Long`, with `EnumSet` reworked for Kotlin 1.5 on JS;
  - compatibility with Java 21;
  - Kotlin 2.x.
- **0.1.0** (2020-10-30) is the first version. It ported JTS 1.17 to Kotlin Multiplatform for the JVM, JavaScript
  (browser), native macOS and Linux, and iOS, in JTS's own packages (`org.locationtech.jts`).
