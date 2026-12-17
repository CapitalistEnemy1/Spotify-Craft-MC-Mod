# SpotifyCraft

**See your lyrics in the Minecraft sky, control your music and discover internet radio without leaving the game.**

SpotifyCraft is a free, client-side Fabric mod. Play a song, press **`J`** and choose how your music looks in Minecraft. You can float lyrics above your world, put a compact player on your HUD or switch to a lighter PvP profile. Servers don’t need to install anything.

[Browse releases](https://github.com/CapitalistEnemy1/Spotify-Craft-/releases) · [Installation](#installation) · [Default keybinds](#default-keybinds) · [Source and licence](#source-and-licence)

## Features

### The New Re-Designed dashboard

The 26.x dashboard puts navigation on the left, your settings in the middle and **Now Playing** on the right. Open Radio or adjust a setting while keeping your song and playback controls in view.

- **Home** shows your Minecraft skin and username. Search for a feature or jump straight to Lyrics, Radio, Style or Display from Quick Access.
- **Black glass and green highlights** frame a moonlit forest. Blocky trees sway as a glowing ribbon twists across the banner. A slower reflection moves across the dashboard and cards.
- **Hover animations** lift cards and highlight controls. Turn off menu animations for a still background.
- **Sharper artwork and smoother lettering** come from selecting the largest available Spotify cover and rendering dashboard text at higher resolution. The player uses a 512 × 512 square cover, with a 384 × 384 circular version for other views.
- **Classic UI** brings back the original layout. Switch either way under **Menu → Interface → Layout → Classic / Green**. SpotifyCraft remembers your choice.
- **Menu colours and spacing** now use your selected accent on more controls and give the last row of each card more room.

### Lyrics and playback

- Show synced lyrics in the sky or as floating words. Adjust the font, size, opacity, colour, glow, animation and whether the lyrics follow your view.
- Fine-tune the lyric offset in **25 ms steps** under **Lyrics → Fine timing**. Choose **Reset timing** to return to zero. Reduced glow offsets help keep the letters from looking doubled.
- See the track title, artist, artwork, elapsed time and playback progress. The dashboard shows the current synced line when space allows. The HUD also includes a beat-reactive visualiser.
- Play, pause, skip or go back to the previous track. Press **`N`** to bookmark the current lyric line.
- Use **Demo lyrics** on the Spotify page to try the display without connecting an account.

### Internet radio

Press **`J` → Radio**. The Radio tab takes the place of the old Saved tab in the 26.x dashboard. You can still bookmark lyrics with **`N`**.

1. Start with **Recommended** or select **Search stations** and type a name. Press **Enter** to search or **Delete** to clear the query.
2. Filter by country or genre, then use the page arrows to browse six stations at a time.
3. Select a station to play it. Click its star to add or remove it from **Saved**.
4. Adjust the radio volume or click the playing station at the top to stop it. Open **History** or **Settings** under **Radio options**.

SpotifyCraft searches [Radio Browser](https://www.radio-browser.info/) and retries other directory servers if a request times out or returns an invalid response. A searchable list of **3,352 stations** is bundled with the mod. **Local list** means you’re browsing that copy. **Live list** means the directory responded. Audio streams still need an internet connection.

### Skies, cosmetics and HUD

- Choose from **15 custom skies**, including Aurora, Nebula, Synthwave, Black Hole and Cosmos. Adjust weather, lighting and music-reactive effects.
- Customise your glass-style hotbar, crosshair and now-playing display.
- Equip neon headphones, a conical hat, a crown, a halo, a pumpkin head, a mini Saturn and more.
- Switch between **Chill** and **PvP** with **`F8`**, or adjust quality and frame-rate options under **Performance**.

## Downloads and compatibility

Find the build for your exact Minecraft version on the [GitHub releases page](https://github.com/CapitalistEnemy1/Spotify-Craft-/releases). Check the filenames below when choosing an asset. Older releases have different feature sets.

| Minecraft | Java | Fabric Loader minimum | Build filename |
| --- | --- | --- | --- |
| 1.21.11 | 21+ | 0.17.3 | `SpotifyCraft-1.21.11.jar` |
| 26.1 | 25+ | 0.17.3 | `SpotifyCraft-Ribbon-26.1.jar` |
| 26.1.1 | 25+ | 0.17.3 | `SpotifyCraft-Ribbon-26.1.1.jar` |
| 26.1.2 | 25+ | 0.19.3 | `SpotifyCraft-Ribbon-26.1.2.jar` |
| 26.2 | 25+ | 0.17.3 | `SpotifyCraft-Ribbon-26.2.jar` |
| 26.3 | 25+ | 0.17.3 | `SpotifyCraft-Ribbon-26.3-Fix.jar` |

All builds require **Fabric API** for the matching Minecraft version. **26.1.2** requires Fabric API **0.154.2+26.1.2** or newer for that version.

**Playing on 26.3?** Choose the `-Fix.jar` build. It corrects a radio keyboard registration error that could crash the game during startup.

**Playing on 1.21.11?** This build uses the classic interface and includes the card-spacing and lyric-glow fixes. The Ribbon dashboard, integrated radio and JSON settings transfer are exclusive to the 26.x builds listed above.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft version. If you use a launcher such as Modrinth, open the Fabric profile you want to play.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) and the matching SpotifyCraft JAR.
3. Close Minecraft. Place both JARs in that profile’s `mods` folder. Keep only **one** SpotifyCraft JAR active. Radio is already bundled with the 26.x builds.
4. Launch Minecraft and join a world. Press **`J`** to open SpotifyCraft.
5. Open **Spotify** to set up music playback, or choose **Radio** to listen to a station.

## Default keybinds

| Key | Action |
| --- | --- |
| `J` | Open SpotifyCraft |
| `F8` | Switch between Chill and PvP profiles |
| `F9` | Skip to the next song |
| `F10` | Toggle Clip mode to show only the sky and lyrics |
| `N` | Bookmark the current lyric line |

Open **Options → Controls → Key Binds** to change these shortcuts or assign keys for play/pause, previous track, toggling sky lyrics and syncing lyrics at your location. Some versions list these controls under **Lyrics Cord**.

## Music services and lyrics

| Service | What to expect |
| --- | --- |
| Spotify | Choose **Automatic** or **Web API** under Spotify. Free and Premium accounts are supported. Spotify Web API playback controls require Premium. |
| Apple Music | Included through local media support. Progress and lyric matching can vary by track. |
| YouTube Music | Currently not working. |
| Internet radio | The 26.x Radio tab works independently of your Spotify account. |

SpotifyCraft gets lyrics from [LRCLIB](https://lrclib.net/). Synced lyrics depend on a matching timed entry for the recording you’re playing. If a song has no synced lyrics, check whether the title and artist match the recording. If the correct words appear consistently early or late, adjust **Fine timing**.

## Import and export settings

Open **`J` → Menu → Settings files** in either 26.x layout.

| Button | What happens |
| --- | --- |
| **Export settings** | A Save As dialog lets you choose a folder and filename. SpotifyCraft saves your preferences as a JSON file. |
| **Import settings** | An Open dialog lets you choose a SpotifyCraft settings JSON file. The mod validates the file before applying and saving recognised settings. |

The export includes **86 preferences**, including your layout, colours, lyric timing, sky, HUD and performance options. Licence codes, redemption records and Spotify client IDs are excluded. Radio favourites and listening history are stored separately.

To try someone else’s setup, export your own settings first. You can import that backup to restore your preferences.

## Security and file checks

Check the exact JAR you intend to install. The project’s earlier scan screenshots cover the files tested at the time. They don’t verify a newer build.

- [Review the source repository](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod) · [Inspect the build workflow](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod/actions/workflows/build.yml)
- [Scan the repository with ScanRepo](https://www.scanrepo.dev/scan/github/CapitalistEnemy1/Spotify-Craft-MC-Mod) · [Check a public release file with VirusTotal](https://www.virustotal.com/gui/home/upload)
- Earlier scans: [JAR scan](https://github.com/CapitalistEnemy1/Spotify-Craft-/blob/main/non-malware-proof.png?raw=true) · [Batch-file scan](https://github.com/CapitalistEnemy1/Spotify-Craft-/blob/main/no-malware-bat2.png?raw=true) · [Additional scan](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod/blob/main/no-malware.png?raw=true)

The maintainer describes the batch file as a source-build tool. You don’t need to run it to install a release JAR. A detection percentage alone can’t establish whether a file is safe.

## Source and licence

The [main project](https://github.com/CapitalistEnemy1/Spotify-Craft-) lists SpotifyCraft under the [MIT Licence](LICENSE). The [source and build repository](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod) described in the original release targets **Minecraft 1.21.11**. Building that source produces the 1.21.11 version. Use the matching release JAR for other versions.

The bundled radio player is based on AnonBOTpl’s Fabric Radio Mod. Station directory data comes from [Radio Browser](https://www.radio-browser.info/).

## Disclaimer

SpotifyCraft is an unofficial fan project. It is not affiliated with, endorsed by or sponsored by Spotify AB, Mojang or Microsoft. Spotify and Minecraft are trademarks of their respective owners.

**Maintainer’s note.** If a rights holder asks us to take the project down, we’ll comply. Any replacement would be independently written and released under a new name without reusing the disputed source code.
