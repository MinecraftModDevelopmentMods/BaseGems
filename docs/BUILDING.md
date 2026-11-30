# Building Base Gems for Minecraft 1.16.5

Use Java 17 to run Gradle 9.6.1, Java 25 for ForgeGradle's Mavenizer, and
Java 8 for compilation and Minecraft. Put Java 17 on your command path and
make the other JDKs available to Gradle's toolchain detection. Python 3
stages the pinned OreSpawn and Base Metals jars, checks their SHA-256
and generates the resource pack and data pack.

Use Python 3.10 or later. If Eclipse cannot find it on its PATH, create an
ignored `local-build.properties` in the project root:

```properties
pythonExecutable=C:/path/to/python.exe
```

That setting applies to both Gradle refreshes in Eclipse and terminal builds.
An explicit `-PpythonExecutable=...` still takes precedence.

From the inner Git checkout on Windows:

```powershell
python gradle/stage-legacy-dependencies.py .gradle/legacy-dependencies
.\gradlew.bat check build verify116ReleaseArtifacts write116ReleaseChecksums prepareEclipse
```

On Linux or macOS, use `python3` and `./gradlew`. The game jar is
`build/libs/BaseGems-2.5.0.116051.jar`. The build uses Forge 36.2.34 and
official 1.16.5 mappings. Model, recipe, tag, language and advancement data
is generated during resource processing.

`prepareEclipse` generates the Eclipse project and Java 8 launches with
processed resources and the pinned runtime dependencies. Use the same
Gradle cache for Eclipse and command-line builds.
The optional metal integration uses the published Base Metals 3.1.2.116051 and Modern Metals 3.0.0.116051.
Run `prepareEclipse` again after changing sources or resources.

Use a fresh test world when checking the OreSpawn defaults. In Low
Fantasy, try mining and trading a gem, then check that storage blocks are
still craftable and equipment recipes have gone. See [ore generation](ORE_GENERATION.md)
for the placement rules and config overrides.

`prepareEclipse` generates standalone, Base Metals, Modern Metals and combined
clients. Each has its own run folder. Replaced
companion jars are retained under `.gradle/retired-compatibility-jars`; saves,
config and unrelated mods are preserved.

The local companion hooks remain available for future target-native builds.
A local override must be pinned by player and mapped SHA-256 and is rejected
in release mode. The published dependencies supply both companion profiles.

Use `D:/GradleCaches/minecraft-mods-shared` for this checkout in both Eclipse
and the terminal, matching the existing Base Metals 1.16 setup. Older version
ports use a different cache and must not write into this one concurrently.

`runProbeServer` and `runProbeClient` are explicit automated checks. Use a
new `-PprobeDirectory=run/verification/<case>` for each scenario and keep
their receipts. Ordinary launches exclude these test mods.
See [manual testing](MANUAL_TESTING.md) and [porting notes](PORTING_116.md).
