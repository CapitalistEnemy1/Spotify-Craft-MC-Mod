# SpotifyCraft V9

SpotifyCraft is a free, client-side Fabric mod. Follow synced lyrics in the Minecraft sky, control playback from your keyboard and switch to internet radio. Press **J** to open the dashboard.

[Releases](https://github.com/CapitalistEnemy1/Spotify-Craft-/releases) · [Report a bug](https://github.com/CapitalistEnemy1/Spotify-Craft-/issues) · [Build instructions](BUILDING.md)

## Install

1. Install Fabric Loader and Fabric API for your Minecraft version.
2. Put one matching SpotifyCraft JAR in your profile's mods folder.
3. Launch Minecraft and press **J**. Servers need no changes.

| Minecraft | Java to play |
| --- | --- |
| 1.21.11 | 21 |
| 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 | 25 |

Synced lyrics depend on a matching entry in [LRCLIB](https://lrclib.net/). Radio stations come from [Radio Browser](https://www.radio-browser.info/).

## Source

Each version directory contains its Java code and version-specific Fabric resources. Shared artwork, fonts, translations and audio libraries live in [shared/resources](shared/resources). The Gradle wrapper builds from source without the original mod JARs.

These sources were recovered from the V9 binaries. Some generated variable names remain. The old activation screen and unused redemption data have been removed.

## Virus check

You can inspect the code here and build your own JAR. Scan the exact file you plan to install. A report for another build does not verify your copy.

## Credits

The Fabric metadata lists MIT. See [Notices](NOTICES.md) for attribution and bundled components. SpotifyCraft is an unofficial project with no affiliation to Spotify, Mojang or Microsoft.
