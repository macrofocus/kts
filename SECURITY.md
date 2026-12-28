Security Policy
===============

## Reporting a vulnerability

Please do not open a public issue. Report it privately, in one of two ways:

- on GitHub, with [Report a vulnerability](https://github.com/macrofocus/kts/security/advisories/new), which only you and
  the maintainers can read;
- by email to [info@macrofocus.com](mailto:info@macrofocus.com), with "KTS security" in the subject.

Tell us the version of KTS, the target (JVM, JavaScript, WebAssembly, native), what an attacker can do, and how to
reproduce it: the input or a few lines of code. Say also whether JTS has the same problem, if you know.

We confirm that we received the report, tell you whether we can reproduce it, and agree with you on when to publish it.
When the fix is released, we publish a security advisory that names you, unless you prefer otherwise. KTS is maintained
by a small team: if you have no answer after a week, please write again.

**If JTS is affected too.** KTS is a port of the [JTS Topology Suite](https://github.com/locationtech/jts), and a flaw
may be in both. We then coordinate with the JTS project before publishing anything. A flaw in JTS alone is to be
reported to the [Eclipse Foundation](https://www.eclipse.org/security/).

## Supported versions

Security fixes go into the latest release only. There are no fixes for older versions, so an update may bring other
changes too: [Versions and compatibility](README.md#versions-and-compatibility) says which releases may break the API.

## What counts as a vulnerability

Examples of what to report privately:

- reading a geometry makes KTS open a file or a network connection, or run code;
- `kts-remap` writes outside its output, or runs code of the jars it reads;
- a published artifact is not the one we built.

A wrong result, or an exception on malformed input, is an ordinary bug: please open an
[issue](https://github.com/macrofocus/kts/issues). So is a crash, or excessive use of memory or time, on a crafted
geometry, unless you think that publishing it would put users at risk. If in doubt, report it privately.

## Using KTS with untrusted input

KTS sets no general limit on memory, time or nesting. If your application reads WKT, WKB or GeoJSON from
people you do not trust:

- limit the size of the input, and read WKB with `WKBReader.read(ByteArray)` rather than from a stream;
- be ready for other exceptions than `ParseException`, such as `IllegalArgumentException`, and for deeply nested
  collections that exhaust the stack;
- limit the time and the memory of the operations: the overlay of two small but intricate polygons can be very large;
- do not deserialize Java objects from untrusted sources. Exchange geometries as WKB or WKT.

## Checking a release

From version 0.31.0, the artifacts are signed with the GPG key of Macrofocus GmbH, which is on
[keys.openpgp.org](https://keys.openpgp.org/):

```
F9A5 F7BE C152 4EEF EEBA  9115 549B 49DB 7BC9 2D65
```

Beside each artifact are its signature (`.asc`) and its list of dependencies (`-cyclonedx.json`, a CycloneDX SBOM).
