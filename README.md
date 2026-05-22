# cool-mode

A Fabric mod for Minecraft 1.21.4 that lets you silently ghost-swap the **MS Painted** resource pack in and out — no loading screen, no interruption.

## What it does

Loads the MS Painted texture pack into memory at startup and lets you toggle it on/off with keybindings. The vanilla reload splash overlay is suppressed, so the swap happens invisibly in the background.

| Key | Action |
|-----|--------|
| Numpad 1 | Enable MS Painted textures |
| Numpad 0 | Disable MS Painted textures (return to default) |

## Setup

1. Download the mod jar and place it in your `mods/` folder.
2. Drop `MS Painted for 1.21-1.21.4 (v2.29.1).zip` into your `resourcepacks/` folder (or one level above your game directory).
3. Launch Minecraft — the pack is loaded automatically on startup.

## Known limitations

> **Does not work with resource packs that use non-standard texture sizes or are built for a different Minecraft version.**
> This is a known issue and is planned to be fixed in a future update (TBD).

## Requirements

- Minecraft 1.21.4
- Fabric Loader 0.19.2+
- Fabric API 0.119.4+1.21.4

## Building

```powershell
./gradlew build
```

Output jar will be in `build/libs/`.
