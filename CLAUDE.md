# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Fabric mod for Minecraft 1.21.4. Mod ID: `cool-mode`. Group: `com.drew`. Uses Fabric Loom with split client/server source sets and data generation enabled.

- Minecraft: 1.21.4
- Yarn mappings: 1.21.4+build.8
- Fabric Loader: 0.19.2
- Fabric API: 0.119.4+1.21.4
- Java: 21
- Gradle: 9.5.0

## Development Environment

The user runs and tests the mod in IntelliJ IDEA. You do not need to run, build, or test the mod yourself — leave that to the user.

## Commands

```powershell
# Build the mod jar
./gradlew build

# Run the Minecraft client with the mod loaded
./gradlew runClient

# Run the dedicated server with the mod loaded
./gradlew runServer

# Generate sources (decompile Minecraft — do this first after cloning)
./gradlew genSources

# Run data generation (triggers CoolModeDataGenerator)
./gradlew runDatagen
```

## Architecture

The project uses Loom's split environment source sets:

- `src/main/` — common (server + client) code. Entrypoint: `CoolMode` implements `ModInitializer`.
- `src/client/` — client-only code. Entrypoints: `CoolModeClient` (implements `ClientModInitializer`) and `CoolModeDataGenerator` (implements `DataGeneratorEntrypoint`).

### Mixins

Two mixin configs are registered in `fabric.mod.json`:

- `cool-mode.mixins.json` — common mixins, package `com.Drew.coolMode.mixin`
- `cool-mode.client.mixins.json` — client-only mixins, package `com.drew.coolMode.mixin.client`

Add new common mixins to `src/main/java/com/drew/coolMode/mixin/` and register them in `cool-mode.mixins.json`. Add client mixins to `src/client/java/com/drew/coolMode/mixin/client/` and register them in `cool-mode.client.mixins.json`.

### Data Generation

`CoolModeDataGenerator` is the entrypoint for generating data packs (recipes, loot tables, tags, advancements, etc.). Add providers via `pack.addProvider(...)` inside `onInitializeDataGenerator`. Run with `./gradlew runDatagen`; output lands in `src/main/generated/`.

### Identifier API (1.21+)

Always use the factory methods — the `new Identifier()` constructor was removed:

```java
// single string (namespace:path)
Identifier id = Identifier.of("cool-mode:my_thing");

// two-arg form
Identifier id = Identifier.of(CoolMode.MOD_ID, "my_thing");

// also valid for two-arg
Identifier id = Identifier.fromNamespaceAndPath(CoolMode.MOD_ID, "my_thing");
```

### Key files

- `gradle.properties` — all version pins; update here to bump MC/Fabric versions.
- `src/main/resources/fabric.mod.json` — mod metadata, entrypoints, mixin configs, dependencies.
