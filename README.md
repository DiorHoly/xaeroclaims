<p align="center"><img src="artwork/xaeroclaims-icon-256.png" width="180" alt="Xaero Claims icon"></p>

<h1 align="center">Xaero Claims</h1>

<p align="center">Show MineColonies claimed chunks on Xaero's World Map.</p>

Xaero Claims is a lightweight **Minecraft 1.20.1 / Forge** mod. It highlights colony territory on Xaero's full-screen world map, with clear borders, colony colors, and chunk tooltips. It works with any modpack or server that uses MineColonies and Xaero's World Map.

## Features

- **Claimed chunk highlighting** — translucent filled areas with solid borders; adjacent chunks of the same colony share their inner borders so each territory reads as one region.
- **Colony colors and tooltips** — each colony uses its own color when available, with a fallback palette. Hover over a claimed chunk to see which colony or colonies own it.
- **Per-dimension display** — claims are tracked and rendered separately for each dimension.
- **Full map sync (optional server add-on)** — installing the same mod on the server sends the complete claim map to clients, including territory that has not been loaded on the client yet.
- **Client-only mode** — without the server add-on, the mod displays claims that MineColonies has sent to your client.
- **Read-only** — the mod only draws map overlays and tooltips. It never changes the world, chunks, saves, or colony data.

## Requirements

| | |
| --- | --- |
| Minecraft | 1.20.1 |
| Loader | Forge 47.x |
| Java | 17 |
| Dependencies | MineColonies `1.20.1-1.1.1197+`, Xaero's World Map `1.42.0+`, XaeroLib `1.5.0` |
| Installation | Required on the client; optional on the server for full map sync |

## Installation

1. Place `xaeroclaims-1.0.2.jar` in your client's `mods/` folder.
2. To show complete territory on a dedicated server, place the same JAR in the server's `mods/` folder as well. This step is optional.
3. Start the game, enter your world or server, and open Xaero's World Map with `M`.

## Building from source

The repository does not distribute third-party mod JARs. Place the following files in `libs/`:

```text
libs/xaeroworldmap-forge-1.20.1-1.42.0.jar
libs/minecolonies-1.20.1-1.1.1197.jar
libs/xaerolib-forge-1.20.1-1.5.0.jar
```

Then build with Java 17:

```bash
./gradlew clean build
```

The mod JAR is written to `build/libs/xaeroclaims-1.0.2.jar`.

## Limitations

- Built against Xaero's World Map 1.42.0. Newer Minecraft or Xaero versions may require an update.
- Only Xaero's full-screen world map is supported; Xaero's minimap is not.
- In client-only mode, territory that has never been sent to your client cannot be displayed.
- Not affiliated with or endorsed by the authors of MineColonies, Xaero's Map, or XaeroLib.

## Issues

Report bugs through [GitHub Issues](https://github.com/DiorHoly/xaeroclaims/issues). Please include your Minecraft, Forge, MineColonies, and Xaero's World Map versions, together with `logs/latest.log`.

## License

All Rights Reserved. Third-party mods and libraries remain the property of their respective authors and are not distributed in this repository.
