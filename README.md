# 🎵 SpotifyCraft - Ribbon

**Bring your music into Minecraft!** Display lyrics in the sky, control your music, customise your HUD and listen to internet radio without leaving the game.

SpotifyCraft is a **free, client-side Fabric mod**. Press **`J`** to open the dashboard. Servers do not need to install the mod.

[⬇️ Downloads](https://github.com/CapitalistEnemy1/Spotify-Craft-/releases) · [🧰 Installation](#-installation) · [⌨️ Keybinds](#-default-keybinds) · [🐛 Report an issue](https://github.com/CapitalistEnemy1/Spotify-Craft-/issues)

## Build from source

Use JDK 25 and Python 3.11 or newer. Run the wrapper from this folder to prepare dependencies, compile and verify the JAR.

| Platform | Build for Minecraft 26.1.2 |
| --- | --- |
| Windows PowerShell | `.\gradlew.bat "-Pmc=26.1.2" clean build` |
| Linux or macOS | `bash ./gradlew -Pmc=26.1.2 clean build` |

Find the finished file in `26.1.2/build/libs/`. Omit the `-Pmc` argument to build all seven versions. See [BUILDING.md](BUILDING.md) for setup and GitHub Actions.

## ✨ Features

- 🎤 **Sky Lyrics** – Display synced lyrics above your Minecraft world. Customise their font, size, colour, glow and animation.
- 🎵 **Music Controls** – View your current track and control playback from Minecraft.
- 📻 **Internet Radio** – Search and listen to thousands of stations (26.x builds).
- 🖥️ **Redesigned Dashboard** – A new interface with Now Playing, quick access and customisable layouts (26.x builds).
- 🌌 **Custom Skies** – Choose from 15 skies, including Aurora, Nebula, Synthwave and Cosmos.
- 🎧 **Cosmetics & HUD** – Customise your hotbar, crosshair and player cosmetics.
- ⚔️ **Chill & PvP Profiles** – Switch profiles with `F8`.
- ⚙️ **Settings Import/Export** – Back up and transfer your settings (26.x builds).

## 📦 Minecraft versions

Download the JAR that matches your Minecraft version from the [Releases page](https://github.com/CapitalistEnemy1/Spotify-Craft-/releases).

| Minecraft | Java | Minimum Fabric Loader | File |
| --- | --- | --- | --- |
| 1.21.11 | 21+ | 0.17.3 | `SpotifyCraft-1.21.11.jar` |
| 26.1 | 25+ | 0.17.3 | `SpotifyCraft-26.1.jar` |
| 26.1.1 | 25+ | 0.17.3 | `SpotifyCraft-26.1.1.jar` |
| 26.1.2 | 25+ | 0.19.3 | `SpotifyCraft-26.1.2.jar` |
| 26.2 | 25+ | 0.17.3 | `SpotifyCraft-26.2.jar` |
| 26.3 | 25+ | 0.17.3 | `SpotifyCraft-26.3.jar` |
| 26.4 | 25+ | 0.17.3 | `SpotifyCraft-26.4.jar` |

**All versions require Fabric API** for the matching Minecraft version. Minecraft 26.1.2 requires Fabric API `0.154.2+26.1.2` or newer for that version.

> 🚧**Version updates:** 26.3 Currently Doesnt Work It Has Constant Crashes Our Team Is Working On A Fix Currently

## 🧰 Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft version.
2. Download the matching [Fabric API](https://modrinth.com/mod/fabric-api).
3. Download the correct SpotifyCraft JAR from [Releases](https://github.com/CapitalistEnemy1/Spotify-Craft-/releases).
4. Put both JAR files into your Minecraft profile's `mods` folder.
5. Make sure only **one SpotifyCraft JAR** is installed.
6. Launch Minecraft and press **`J`** to open the mod.

## ⌨️ Default keybinds

| Key | Action |
| --- | --- |
| `J` | Open SpotifyCraft |
| `F8` | Switch Chill/PvP profile |
| `F9` | Skip to next song |
| `F10` | Toggle Clip mode |
| `N` | Bookmark current lyric line |

Change keybinds in **Options → Controls → Key Binds**.

## 🎧 Supported services

- **Spotify** – Free and Premium accounts. Web API playback controls require Premium.
- **Apple Music** – Currently not working.
- **Internet Radio** – Available in 26.x builds and works independently of Spotify.
- **YouTube Music** – Currently not working.

Lyrics are provided by [LRCLIB](https://lrclib.net/). Synced lyrics are only available when a matching timed entry exists.

## 🔗 Links

- [GitHub Releases](https://github.com/CapitalistEnemy1/Spotify-Craft-/releases)
- [Main project repository](https://github.com/CapitalistEnemy1/Spotify-Craft-)
- [Source and build repository](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod)
- [Radio Browser](https://www.radio-browser.info/)
- [Report bugs or request features](https://github.com/CapitalistEnemy1/Spotify-Craft-/issues)

## Virus check

You can inspect the code here and build your own JAR. Scan the exact file you plan to install. A report for another build does not verify your copy.

<img width="1833" height="151" alt="non-malware-proof" src="https://github.com/user-attachments/assets/5d9c2e1e-09c2-4daa-8b2a-0e0d886854ca" />


<img width="1829" height="145" alt="no-malware-bat2" src="https://github.com/user-attachments/assets/b54187ac-62de-4c4d-87f8-0b831beb5ef3" />


## 📜 Licence & disclaimer

SpotifyCraft is listed under the [MIT Licence](LICENSE). The bundled radio player is based on AnonBOTpl's Fabric Radio Mod.

SpotifyCraft is an unofficial fan project and is not affiliated with, endorsed by or sponsored by Spotify AB, Mojang or Microsoft. All trademarks belong to their respective owners.


**💚 Enjoy the music, and happy crafting!**
