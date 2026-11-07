# Finality Gradle Plugin

`finality-gradle` packages a JVM Gradle project into a standard `.jar` consumed by Finality Loader.

## Apply

```groovy
plugins {
    id 'java'
    id 'team.rainfall.finality.gradle'
}

finality {
    name = 'Example Plugin'
    id = 'example'
    version = '1.0.0'
    description = 'An example plugin'
    mainClass = 'com.example.ExamplePlugin'
    // Explicit entries are optional; @Mixin classes are discovered automatically.
    mixins = ['com.example.LegacyMixin']
    strategy = 'eject'
}
```

Run `./gradlew packagePlugin`. The archive is written to
`build/plugins/example-1.0.0.jar` and contains the compiled plugin classes together
with `manifest.json` and `patch.json` at the JAR root.

## Patch metadata

`packagePlugin` generates `patch.json` from `finality.mixins` and all compiled
classes annotated with `team.rainfall.lumipatch.Mixin`. Entries are merged and
deduplicated. To provide a custom patch document, add
`src/main/resources/patch.json`; the loader reads this document from the JAR root.

## Conflict strategy

`finality.strategy` is written to `manifest.json` and accepts:

- `warn-only`: log a conflict and load the plugin normally.
- `crash`: abort the launch when a matching conflict is found.
- `eject`: skip the plugin declaring the conflict and continue loading other plugins.

The default is `eject`. The strategy applies to both dependencies and conflicts.
Targets continue to use the existing `finality.dependencies` and
`finality.conflicts` lists of plugin ids or version requirements.
