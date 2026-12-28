Contributing to KTS
===================

Bug reports, questions and pull requests are welcome. KTS is maintained by a small team at
[Macrofocus GmbH](https://www.macrofocus.com/), so an answer may take a few days.

- **A security problem**: do not open an issue. See [SECURITY.md](SECURITY.md).
- **A bug or a question**: open an [issue](https://github.com/macrofocus/kts/issues). For a bug, give the version of KTS,
  the target (JVM, JavaScript, WebAssembly, native), the geometries as WKT or WKB, and what you expected. Say whether
  JTS gives the same result, if you know.
- **A larger change**, such as a new class or a change of the API: open an issue first, so that we agree on it before
  you spend time on it.

## Building and testing

You need a JDK, version 17 or later. Gradle downloads the rest. The JVM tests are the quickest check:

```shell
./gradlew :kts-core:jvmTest :kts-kotlin:jvmTest
```

Before a pull request, run those, and the lines below that apply to your change:

| Command | What it checks | It needs |
|---|---|---|
| `./gradlew checkKotlinAbi` | The public API against the dumps in `api/` | |
| `./gradlew :kts-core:wasmJsNodeTest` | WebAssembly | |
| `./gradlew :kts-core:jsTest` | JavaScript | Chrome |
| `./gradlew :kts-core:linuxX64Test` | Native; `mingwX64Test` or `macosArm64Test` on the other systems | Linux x64, Windows x64 or a Mac with Apple silicon |
| `./gradlew :kts-core:jtsCompat` | JTS's own tests and API against KTS | About half an hour |

For a change in `kts-kotlin`, put `:kts-kotlin` in place of `:kts-core` in the tests of each target. For one in
`kts-remap`, run `./gradlew :kts-remap:test` and `jtsCompat`.

`./gradlew check` runs the whole table, but not the tests of `kts-remap`. There is no continuous integration yet: say in
the pull request what you ran, and on which system. We run the rest.

A test in `kts-core/src/commonTest` or `kts-kotlin/src/commonTest` runs on every target, so prefer it to one in `jvmTest`.
A bug fix comes with a test that fails without it.

## Staying compatible with JTS

`kts-core` is a port of JTS 1.20.0. Code compiled against JTS runs on it once its packages are renamed, and `jtsCompat`
checks that.

- Keep the subpackages, class names, member names and signatures of JTS, under `org.macrofocus.kts`. On the JVM, use
  `@JvmField`, `@JvmStatic` and `@JvmOverloads` where Java code needs them, and `open` where JTS's class or method can
  be overridden.
- Keep its results too. If JTS has the same bug, say so in the issue: it may have to be fixed there as well.
- A deliberate difference is listed in [`kts-core/jtsCompat-known.txt`](kts-core/jtsCompat-known.txt), with its reason.
- What JTS does not have goes to `kts-kotlin`.

## The public API

`checkKotlinAbi` fails when the public API changes. If the change is intended, run `./gradlew updateKotlinAbi` and commit
the changed files of `kts-core/api` and `kts-kotlin/api` with it. This works on any system, but not with
`-PktsTargetiOS=false`.

[Versions and compatibility](README.md#versions-and-compatibility) says which releases may break the API.

## Code

- The [official Kotlin style](https://kotlinlang.org/docs/coding-conventions.html).
- Common code first: platform code only where the common library is not enough, and then for every target.
- No new dependency without an issue about it. `kts-core` has none but the Kotlin standard library.
- A change that users will notice gets a line under _Unreleased_ in [RELEASE_NOTES.md](RELEASE_NOTES.md).

## Licence and sign-off

KTS is under the [Eclipse Public License 2.0](LICENSE_EPLv2.txt) and the
[Eclipse Distribution License 1.0](LICENSE_EDLv1.txt). Your contribution is under both, and you keep your copyright.
There is no contributor licence agreement to sign.

Instead, sign off each commit, which `git commit -s` does:

```
Signed-off-by: Your Name <you@example.com>
```

By this line you certify the [Developer Certificate of Origin](https://developercertificate.org/): in short, that you
wrote the change or have the right to submit it under these licences. The name and address stay public in the history.

**Headers.** A new source file starts with the licence header of the others, with your copyright line or that of your
employer. A file ported from JTS keeps JTS's copyright lines and `@author` tags; add yours below them.

**Code from elsewhere.** Say in the pull request where it comes from and under which licence, and keep its notices.
Code under the MIT, BSD or Apache licences is fine. We cannot take code under the EPL alone, as KTS is also under the
EDL, nor under the GPL or the LGPL. This includes OpenJDK, translated to Kotlin or not, and its documentation. Test data needs a known origin and a licence that allows us to redistribute it.
