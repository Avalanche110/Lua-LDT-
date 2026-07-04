# Lua Development Tools Maintainer Notes

This checkout was cloned from the public SierraWireless mirror:

https://github.com/SierraWireless/org.eclipse.koneki.ldt

The original Eclipse project is archived as `technology.koneki`, licensed under
EPL-1.0, with `1.2.0` listed as the latest release in the Eclipse project API.

## Current State

- Build system: Maven/Tycho.
- Tycho version: `0.15.0`.
- Target platform: Eclipse Kepler, DLTK 4.0, RSE 3.4, Orbit.
- Required execution environment in bundles: `JavaSE-1.6`.
- Local workspace branch: `codex/ldt-stability-takeover`.

Builds are currently verified with a portable Maven 3.0.5 installation at:

`C:\Users\Avala\OneDrive\Documents\Codex\.tools\maven305\apache-maven-3.0.5`

and a portable JDK 7 installation at:

`C:\Users\Avala\OneDrive\Documents\Codex\.tools\jdk7\zulu7.56.0.11-ca-jdk7.0.352-win_x64`

JDK 8 is also present at:

`C:\Users\Avala\OneDrive\Documents\Codex\.tools\jdk8\jdk8u492-b09`

Use JDK 7 for the actual Tycho build. JDK 8 is useful only for prefetching old
Maven dependencies into `.codex-build/m2` when JDK 7 cannot negotiate modern
TLS with Maven Central. The current local cache was primed with Maven/Tycho
dependencies plus old plugin artifacts including `buildnumber-maven-plugin:1.1`,
`maven-assembly-plugin:2.3`, `junit:junit:4.10`,
`org.apache.maven:maven-plugin-api:2.0.1`, and
`org.apache.maven.scm:maven-scm-api:1.5`. The local cache also includes the
Tycho p2 repository and p2 publisher plugin artifacts needed by the restored
`repository` module.

## First Stability Patch

The first local patch focuses on editor code paths that execute while typing:

- Smart typing now ignores key events when the editor/source viewer/document is
  not ready, or when the selected range is invalid.
- Folding now returns quietly when parsing produces no Lua AST, an error AST, or
  incomplete internal Lua content.
- Semantic highlighting now aborts cleanly when parsing does not produce a
  traversable module declaration.
- Completion/model helpers now tolerate missing Lua source roots, missing API
  model content, null completion modules, null source buffers, invalid
  completion offsets, missing completion requestors, and malformed member
  completion operators instead of throwing from UI callbacks.
- Editor text helpers now ignore incomplete callback state in LuaDocumentor
  content assist, template variable resolution, documentation hovers,
  documentor auto-edit, double-click selection, and word lookup.
- The Lua source parser now returns a harmless error module for missing parser
  input, missing source contents, broken module-source callbacks, and syntax
  errors reported without a problem reporter.
- Source-element/model extraction now skips malformed AST items and record
  types, clamps invalid source ranges, and tolerates missing requestor or
  LuaFileAPI context while building outline/model entries.
- The Metalua loader now avoids unnecessary recompilation of current `.luac`
  bytecode, retries transient `.mlua` compilation failures when no bytecode is
  available, and falls back to existing bytecode if a refresh fails. This targets
  a first-open parser failure logged as `attempt to call local 'f' (a nil
  value)` while opening a large Lua file.

These changes are defensive. They should reduce crashes caused by transient
incomplete syntax while editing, but they still need to be tested inside the
actual Eclipse/LDT runtime.

## Build Recovery Notes

The old reactor now builds locally with:

```powershell
$env:JAVA_HOME='C:\Users\Avala\OneDrive\Documents\Codex\.tools\jdk7\zulu7.56.0.11-ca-jdk7.0.352-win_x64'
$env:Path="$env:JAVA_HOME\bin;C:\Users\Avala\OneDrive\Documents\Codex\.tools\maven305\apache-maven-3.0.5\bin;$env:Path"
mvn.bat -U -s .codex-build\maven-settings.xml -Dmaven.repo.local=.codex-build\m2 verify
```

Important recovery changes:

- Removed the dead WikiText p2 repository from the root target repositories.
- Added the DLTK 4.0 stable p2 repository.
- Added a local TM/RSE 3.4.1 p2 repository under `.tools/eclipse-p2`.
- Re-enabled the `repository` module and updated its category definition to
  publish the main, source, and optional remote LDT features.
- Replaced live Eclipse wiki help generation with deterministic placeholder
  help output. The old wiki page currently emits malformed XHTML and breaks
  unattended builds.
- Removed JavaScript from `libraries/luadbgpclient/build.xml`; the Ant runtime
  used by this JDK 7/Tycho path cannot create a JavaScript engine reliably.
- Normalized UI scanner test fixtures to `LF` in the test harness so scanner
  offsets do not depend on the local Git checkout line ending style.
- Ignored `.codex-build/`, which holds local Maven settings, cache, and logs.

The last successful verification run was a top-level reactor build on
2026-06-30:

```powershell
mvn.bat -s .codex-build\maven-settings-local-home.xml verify
```

It completed the full top-level reactor, including `luadocumentor`,
`luadbgpclient`, all plugin bundles, features, product feature, and existing
test bundles. It also produced an unsigned local p2 update site at:

`repository\target\repository-0.0.1-SNAPSHOT.zip`

The p2 repository assembly reports warnings about Java runtime packages such as
`javax.crypto` while mirroring dependencies, but the repository archive is still
created and the build exits successfully. The executed test suites passed:

- JNLua: 1 test.
- Metalua: 10 tests, including regression coverage for current `.luac` reuse
  and stale `.luac` fallback when `.mlua` refresh fails.
- Lua integration: 276 tests.
- Core: 83 tests, including parser regression coverage for missing input/source
  contents and syntax-error parsing without a problem reporter, plus
  source-element visitor coverage for malformed AST items/types.
- UI integration/scanner/editor guards: 62 tests, including regression coverage
  for completion callbacks with missing module/source/requestor state, invalid
  offsets, malformed member completion operators, folding callbacks with missing
  content/requestors/model elements, semantic-highlighting aborts for incomplete
  callback inputs, and text-helper callbacks with missing context/document/offset
  state.

A faster Metalua-focused verification command is:

```powershell
mvn.bat -s .codex-build\maven-settings-local-home.xml -pl features/org.eclipse.koneki.ldt-feature,tests/org.eclipse.koneki.ldt.metalua.tests -am verify
```

Include the main LDT feature in that targeted command. The old Tycho/Surefire
configuration installs `org.eclipse.koneki.ldt.feature.group` into the test
runtime; without the local feature in the reactor, Tycho may try to satisfy that
from old public p2 metadata and fail dependency resolution.

A faster UI-focused verification command is:

```powershell
mvn.bat -s .codex-build\maven-settings-local-home.xml -pl features/org.eclipse.koneki.ldt-feature,tests/org.eclipse.koneki.ldt.ui.tests -am verify
```

Use the same local-feature inclusion rule for this targeted UI test command.

## Local Product Bundle

A runnable Windows x86_64 product can be materialized with the legacy product
profile:

```powershell
$env:JAVA_HOME='C:\Users\Avala\OneDrive\Documents\Codex\.tools\jdk7\zulu7.56.0.11-ca-jdk7.0.352-win_x64'
$env:MAVEN_OPTS='-Duser.home=C:\Users\Avala\OneDrive\Documents\Codex\org.eclipse.koneki.ldt\.codex-build\home'
$env:Path="$env:JAVA_HOME\bin;C:\Users\Avala\OneDrive\Documents\Codex\.tools\maven305\apache-maven-3.0.5\bin;$env:Path"
mvn.bat -s .codex-build\maven-settings-local-home.xml -Pbuild-product -DskipTests package
```

The generated product is under:

`product\target\products\org.eclipse.koneki.ldt.product-product\win32\win32\x86_64`

For local use, a self-contained patched bundle was assembled at:

`C:\Users\Avala\OneDrive\Documents\Codex\org.eclipse.koneki.ldt\.codex-build\LuaDevelopmentTools-Patched-win64`

The latest stable installable candidate from this checkout is:

`C:\Users\Avala\OneDrive\Documents\Codex\org.eclipse.koneki.ldt\.codex-build\LuaDevelopmentTools-Patched-win64-stable-20260630`

with a matching zip archive at:

`C:\Users\Avala\OneDrive\Documents\Codex\org.eclipse.koneki.ldt\.codex-build\LuaDevelopmentTools-Patched-win64-stable-20260630.zip`

Stable candidate zip details:

- Size: `103168618` bytes.
- SHA-256: `819F26673F75E6669B4E46A9EE89735B37DFF3266F47F3CD64BDBE022396CC20`.

This stable candidate adds per-user install scripts and uses
`Documents\LDT\workspace` as the default workspace location so patched app
updates can replace the application folder without carrying the workspace with
it. The previous source-element visitor guard development bundle is:

`C:\Users\Avala\OneDrive\Documents\Codex\org.eclipse.koneki.ldt\.codex-build\LuaDevelopmentTools-Patched-win64-dev-20260630-visitorguards`

with a matching zip archive at:

`C:\Users\Avala\OneDrive\Documents\Codex\org.eclipse.koneki.ldt\.codex-build\LuaDevelopmentTools-Patched-win64-dev-20260630-visitorguards.zip`

That bundle includes a copied Java 7 JRE plus two launchers:

- `Start Lua Development Tools.cmd` starts the product with `javaw.exe` and
  exits immediately, so the app is not tied to PowerShell or a console window.
- `Start Lua Development Tools - Diagnostic Console.cmd` starts the same product
  with `java.exe -consoleLog` and keeps a console open for crash/startup logs.

## Product Update Policy

Patched standalone builds are maintained outside the retired public Koneki update
stream. The product branding defaults now disable the Eclipse p2 automatic update
scheduler, and the branding `p2.inf` no longer registers
`http://download.eclipse.org/koneki/releases/stable` as an update site.

Do not use Eclipse's in-product update prompt for the patched daily-use build.
Ship updates as controlled patched bundles from this checkout, then import or
reuse the user's workspace projects in the new bundle.

## Next Build Goals

1. Run a clean top-level `mvn verify` from the repository root after any build
   file change.
2. Add deeper regression coverage for real workbench editor flows on incomplete
   Lua snippets.
3. Test `repository\target\repository-0.0.1-SNAPSHOT.zip` in a throwaway
   Eclipse install before replacing a real daily-use LDT install.
4. Restore real user documentation from a checked-in source instead of a live
   wiki scrape.

## Crash Data Needed

The most useful file is the Eclipse workspace log:

`.metadata/.log`

For a precise fix, capture the stack trace immediately after a crash and note:

- Eclipse version.
- LDT version.
- Java version used by Eclipse.
- Whether the crash happens while typing, saving, opening completion, folding,
  outline sync, or formatting.
