# Finality Gradle Plugin

## Purpose

This project is a Gradle plugin that packages a JVM project into a standard
plugin JAR consumable by Finality Loader. It generates `manifest.json` and
`patch.json`, and automatically discovers classes annotated with
`team.rainfall.lumipatch.Mixin`.

## Build

From this directory, run:

```sh
./gradlew build
```

The artifact is written to `build/libs/finality-gradle-1.0.0.jar`. Other
projects can place this JAR in their `libs/` directory and reference it with
`classpath files('libs/finality-gradle-1.0.0.jar')`.

## License

This project is licensed under the GNU Lesser General Public License v3.0
(LGPLv3). See [LICENSE](LICENSE).
