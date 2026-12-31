# 🎵 SpotifyCraft

**Bring your music into Minecraft!** Display lyrics in the sky, control your music, customise your HUD and listen to internet radio without leaving the game.

SpotifyCraft is a **free, client-side Minecraft mod**. Press **`J`** to open the dashboard. Servers do not need to install the mod.

[⬇️ Downloads](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod/releases) · [🧰 Installation](#-installation) · [⌨️ Keybinds](#-default-keybinds) · [🐛 Report an issue](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod/issues)

## v5.0.0 · Listen Together private beta

Go to **J → Spotify → Listen Together**. **Host party** creates a room and copies a code. Send it privately to friends. Friends copy the invite and choose **Join & Follow** to follow the host in their own Spotify desktop app in Automatic mode. The mod requests track changes, pause, resume and position corrections without using Spotify's paid playback API. Some devices require pressing Play or selecting a track manually. Host Auto-match sends song metadata to ListenBrainz Labs when you choose **Host party**. Use **Host manually** to opt out. Hosts can see the last sync status beside each guest. **Watch only** joins without playback control. Click the song or **Sync now** to start following. Party faces appear in the top left.

v5.0.0 clears old sync confirmations when the host switches tracks or seeks. Let the host control skips. Guests who want to change songs independently should choose **Stop following**. Press **Sync now** once and allow time for Spotify to respond.

This update also aligns lyric display timing, reduces entrance delays and applies LRC offsets.

[Party guide and privacy notes](v5.0.0.md) · Uses the public EMQX test relay with encrypted party messages. No server setup is required.

## Desktop lyrics

Use **J → Menu → Layout → Legacy** to restore the original side panel. v5.0.0 adds desktop playback recovery, a timed lyrics clipboard option, a lyric timing reset and a diagnostics button. Follow the [macOS and Linux test guide](v5.0.0.md) if Spotify lyrics are missing.

[Installation and player shortcuts](v5.0.0.md) · Eight Fabric builds and experimental Forge and NeoForge clients for seven Minecraft 26.x releases, including 26.4.1.

**J → Spotify** now includes a sleep timer for music and Radio, plus a list of your last 12 detected songs. Search for a recent song, copy the list, or clear it.

Press **J → Spotify** to open a copied playlist URL, visit your playlists, find the current song or copy the title and artist. These shortcuts work in automatic mode. Web API users can also browse playlists and copy clean links. Radio history, settings and blacklist screens now use the menu accent.

## Build from source

Use JDK 25 and Python 3.11 or newer. Run the wrapper from this folder to prepare dependencies, compile and verify the JAR.

| Platform | Build for Minecraft 26.1.2 |
| --- | --- |
| Windows PowerShell | `.\gradlew.bat "-Pmc=26.1.2" clean build` |
| Linux or macOS | `bash ./gradlew -Pmc=26.1.2 clean build` |

Find the finished file in `26.1.2/build/libs/`. Omit the `-Pmc` argument to build all eight Fabric versions. See [BUILDING.md](BUILDING.md) for setup and GitHub Actions.

## ✨ Features

* 🎤 **Sky Lyrics** – Display synced lyrics above your Minecraft world. Customise their font, size, colour, glow and animation.
* 🎵 **Music Controls** – View your current track and control playback from Minecraft.
* 📻 **Internet Radio** – Search and listen to thousands of stations (26.x builds).
* 🖥️ **Redesigned Dashboard** – A new interface with Now Playing, quick access and customisable layouts (26.x builds).
* 🌌 **Custom Skies** – Choose from 31 presets plus Custom on 26.x, including Mint Horizon, Winter Glass and Plum Rain.
* 🎧 **Cosmetics & HUD** – Customise your hotbar, crosshair and player cosmetics.
* ⚔️ **Chill & PvP Profiles** – Switch profiles with `F8`.
* ⚙️ **Settings Import/Export** – Back up and transfer your settings (26.x builds).

## What's new on 26.x

Open the dashboard with **J**. The new effects are optional and visible on your client.

| Where | What to try |
| --- | --- |
| Style → Wardrobe | Switch to third person for a cape, moving wings or backpack. Add a floating cat or wisp. |
| Style → Cinema | Enable song title cards or gentle zoom based on estimated beats in timed lyrics. Drone follows from above. Director orbits you. AFK cinema starts after a minute of stillness. |
| Style → Combat | Enable a short live camera cutaway, combo banners, a rising melody or glass cracks on the fifth kill. Preview cycles through six levels. |
| Display | Move the player bar with both sliders. Enable Original top bar for the horizontal music pill. Turn it off for the compact player card. |
| Menu | Choose Legacy or Glass UI under Layout. Use the arrows beside Theme to choose Classic, Gold, Neon, Christmas or Starlight. The glass, forest, profile, settings and player controls change together. Christmas adds snowfall and lights. Turn off menu animations for a still scene. Choosing an accent swatch returns to Classic. |
| Performance | Always-Boost reapplies the existing reduced graphics settings when you enter a world. Turn Boost off to restore saved settings. |
| Minecraft → Controls | Bind **Emote wheel**. Hold to cycle, release to wave, cheer, dance or bow. View your player in third person. |

Combat effects use nearby player deaths within six seconds of a hit and check attribution when available. Assists can count. Chain kills within ten seconds to go from Double Kill to GODLIKE. Kill cam shows a live angle, with no recorded replay.

**Custom kill sounds** use a resource pack. Select Custom under Style and enable menu sounds. The default chime can be replaced by adding this entry in your pack's `assets/neonlyrics/sounds.json` and putting your audio in `assets/neonlyrics/sounds/combo.ogg`.

```json
{
  "combo": {
    "replace": true,
    "sounds": ["neonlyrics:combo"]
  }
}
```

### Space and wardrobe on 26.x

Choose **Menu → Interface → Theme → Starlight** for a blue and violet palette. In Glass UI this also switches the dashboard and home banner to an animated night sky. Other themes use the waves and forest. Older settings with either space option enabled open as Starlight. Turn off menu animations for a static scene.

Under **Style → Wardrobe**, choose Feather, Dragon, Crystal or Butterfly wings, or try the Equalizer, Eclipse and Royal capes. Selecting a design equips it. Use third person to see it. Choose Custom 1, 2 or 3 and import a PNG to save it locally. Importing while a preset is selected targets Custom 1. The picker asks before replacing a saved cape.

A 10∶16 image fits the back panel. A 64 × 32 Minecraft cape sheet or a whole-number multiple uses the back rectangle. Files are limited to 2048 pixels per side and 8 MiB. Three local slots are saved under `config/neonlyrics/cape-1.png` through `cape-3.png`. The PNGs stay on your device and are separate from settings exports.

### Playback and lyrics on all versions

Choose **Spotify → Automatic** and play a track on the same computer as Minecraft.

| Desktop | Playback source |
| --- | --- |
| Windows | Windows media sessions |
| Linux | MPRIS players such as Spotify, using [playerctl](https://github.com/altdesktop/playerctl) or gdbus on the session bus |
| macOS | Spotify or Music via osascript. Allow Automation for your Java process or launcher if prompted. |

Play, pause, previous and next target the selected player. Sandboxed launchers need access to the desktop player. The Spotify Web API is still available as an alternative. These are desktop Java Edition builds.

Windows automatic mode prioritises the current playing media session. When using YouTube Music, the browser must expose a Windows media session. Track position depends on the times reported by the app. Long unspaced Japanese lyrics now split into shorter display groups. Explicit word timestamps are preserved. The two world lyric styles use your configured offset directly.

## 📦 Minecraft versions

Download the JAR that matches your Minecraft version from the [Releases page](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod/releases).

| Minecraft | Java | Minimum Fabric Loader | File |
| --- | --- | --- | --- |
| 1.21.11 | 21+ | 0.17.3 | `SpotifyCraft(Fabric)(1.21.11).jar` |
| 26.1 | 25+ | 0.17.3 | `SpotifyCraft(Fabric)(26.1).jar` |
| 26.1.1 | 25+ | 0.17.3 | `SpotifyCraft(Fabric)(26.1.1).jar` |
| 26.1.2 | 25+ | 0.19.3 | `SpotifyCraft(Fabric)(26.1.2).jar` |
| 26.2 | 25+ | 0.17.3 | `SpotifyCraft(Fabric)(26.2).jar` |
| 26.3 | 25+ | 0.17.3 | `SpotifyCraft(Fabric)(26.3).jar` |
| 26.4 | 25+ | 0.17.3 | `SpotifyCraft(Fabric)(26.4).jar` |
| 26.4.1 | 25+ | 0.17.3 | `SpotifyCraft(Fabric)(26.4.1).jar` |

**All Fabric versions require Fabric API** for the matching Minecraft version. Minecraft 26.1.2 requires Fabric API `0.154.2+26.1.2` or newer for that version.

> 🚧**Version updates:** 26.3 Currently Doesnt Work It Has Constant Crashes Our Team Is Working On A Fix Currently

## 🧰 Installation

For Forge and NeoForge use the [v5.0.0 guide](v5.0.0.md). For Fabric follow these steps.

1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft version.
2. Download the matching [Fabric API](https://modrinth.com/mod/fabric-api).
3. Download the correct SpotifyCraft JAR from [Releases](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod/releases).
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

* **Spotify** – Free and Premium accounts. Web API playback controls require Premium.
* **Apple Music** – Currently not working.
* **Internet Radio** – Available in 26.x builds and works independently of Spotify.
* **YouTube Music** – Currently not working.

Lyrics are provided by [LRCLIB](https://lrclib.net/). Synced lyrics are only available when a matching timed entry exists.

## 🔗 Links

* [GitHub Releases](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod/releases)
* [Main project repository](https://github.com/CapitalistEnemy1/Spotify-Craft-)
* [Source and build repository](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod)
* [Radio Browser](https://www.radio-browser.info/)
* [Report bugs or request features](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod/issues)

## Virus check

You can inspect the code here and build your own JAR. Scan the exact file you plan to install. A report for another build does not verify your copy.

<img width="1833" height="151" alt="non-malware-proof" src="https://github.com/user-attachments/assets/5d9c2e1e-09c2-4daa-8b2a-0e0d886854ca" />

<img width="1829" height="145" alt="no-malware-bat2" src="https://github.com/user-attachments/assets/b54187ac-62de-4c4d-87f8-0b831beb5ef3" />

## 📜 Licence & disclaimer

SpotifyCraft is listed under the [MIT Licence](LICENSE). The bundled radio player is based on AnonBOTpl's Fabric Radio Mod.

SpotifyCraft is an unofficial fan project and is not affiliated with, endorsed by or sponsored by Spotify AB, Mojang or Microsoft. All trademarks belong to their respective owners.

**💚 Enjoy the music, and happy crafting!**
