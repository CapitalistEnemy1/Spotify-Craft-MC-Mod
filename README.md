# 🎵 SpotifyCraft

**Bring your music into Minecraft.** See lyrics in the sky, control your
playback, customise your HUD and discover internet radio --- all without
leaving your world.

SpotifyCraft is a **free, client-side Fabric mod**. Press **`J`** to
open the dashboard and choose how you want to enjoy your music. Display
synced lyrics above your world, use the compact music player on your
HUD, or switch to a lighter PvP profile.

Because SpotifyCraft is client-side, **servers do not need to install
the mod**. Install it on your own Minecraft client and play on supported
servers as usual.

> 🛠️ **A quick note about Minecraft versions**
>
> **Minecraft 1.21.11 is currently our most popular version**, but it
> does not have every feature available in the newer 26.x builds yet.
> Some of the newer dashboard, radio and settings features have not been
> brought over to 1.21.11. We're working on improving feature support
> for it.
>
> We're also working on a SpotifyCraft version for the brand-new
> **Minecraft 26.4** release. Thanks for being patient while we work on
> compatibility and updates!

[⬇️ Download
SpotifyCraft](https://github.com/CapitalistEnemy1/Spotify-Craft-/releases)
· [📦 Installation](#-installation) · [⌨️ Default
keybinds](#-default-keybinds) · [🧩
Compatibility](#-downloads--compatibility) · [📜 Source and
licence](#-source-and-licence)

------------------------------------------------------------------------

## ✨ Features

### 🖥️ Redesigned dashboard (26.x)

The redesigned 26.x dashboard keeps everything you need in one place:

-   **Home** shows your Minecraft skin and username, with Quick Access
    shortcuts to Lyrics, Radio, Style and Display.
-   **Easy navigation** puts the menu on the left, settings in the
    middle and **Now Playing** on the right. You can browse Radio or
    change settings while keeping your current track and playback
    controls in view.
-   **A new look** combines black glass panels, green highlights and a
    moonlit forest. Blocky trees sway behind a glowing ribbon, with a
    slower reflection moving across the dashboard and cards.
-   **Smooth hover effects** lift cards and highlight controls. You can
    turn off menu animations if you prefer a still background.
-   **Sharper artwork and text** use the largest available Spotify cover
    art and higher-resolution dashboard text. The player uses a 512 ×
    512 square cover, with a 384 × 384 circular version in other views.
-   **Classic UI** is still available. Switch between layouts using
    **Menu → Interface → Layout → Classic / Green**. SpotifyCraft
    remembers your choice.
-   **Improved colours and spacing** apply your selected accent colour
    to more controls and give the bottom row of cards more room.

*The redesigned dashboard and integrated Radio tab are 26.x features;
they are not all available in the 1.21.11 build.*

### 🎤 Lyrics and music controls

-   Display synced lyrics in the Minecraft sky or as floating words.
-   Customise the lyric font, size, opacity, colour, glow and animation.
    Choose whether lyrics follow your view.
-   Fine-tune lyric timing under **Lyrics → Fine timing**, using
    adjustments of **25 ms**. Select **Reset timing** to return the
    offset to zero.
-   Reduced glow offsets help prevent letters from looking doubled.
-   View the track title, artist, cover art, elapsed time and playback
    progress.
-   See the current synced lyric line on the dashboard when there is
    enough space.
-   Use the HUD's beat-reactive visualiser.
-   Play, pause, skip tracks or return to the previous track.
-   Press **`N`** to bookmark the current lyric line.
-   Try **Demo lyrics** on the Spotify page to preview the lyric display
    without connecting an account.

### 📻 Internet radio (26.x)

Open **`J` → Radio** to explore internet radio stations. In the 26.x
dashboard, Radio takes the place of the old Saved tab. You can still
bookmark lyric lines using **`N`**.

1.  Start with **Recommended**, or choose **Search stations** and enter
    a station name. Press **Enter** to search or **Delete** to clear
    your search.
2.  Filter stations by country or genre.
3.  Use the page arrows to browse six stations at a time.
4.  Select a station to start listening. Select its star to add it to or
    remove it from **Saved**.
5.  Adjust the radio volume, or select the currently playing station at
    the top to stop it.
6.  Find **History** and **Settings** under **Radio options**.

SpotifyCraft searches [Radio Browser](https://www.radio-browser.info/)
for stations. If a directory server times out or returns an invalid
response, the mod retries other directory servers.

A searchable list of **3,352 stations** is also bundled with the mod:

-   **Local list** means you are browsing the bundled copy.
-   **Live list** means the online directory responded.

You still need an internet connection to play radio streams.

### 🌌 Skies, cosmetics and HUD

Make your Minecraft experience your own:

-   Choose from **15 custom skies**, including Aurora, Nebula,
    Synthwave, Black Hole and Cosmos.
-   Adjust weather, lighting and music-reactive effects.
-   Customise the glass-style hotbar, crosshair and Now Playing display.
-   Equip cosmetics such as neon headphones, a conical hat, a crown, a
    halo, a pumpkin head, a mini Saturn and more.
-   Switch between **Chill** and **PvP** profiles using **`F8`**.
-   Adjust visual quality and frame-rate options under **Performance**.

------------------------------------------------------------------------

## 📦 Downloads and compatibility

Download the build that matches your exact Minecraft version from the
[GitHub Releases
page](https://github.com/CapitalistEnemy1/Spotify-Craft-/releases).

  ----------------------------------------------------------------------------------
  Minecraft version Java version      Minimum Fabric    Build filename
                                      Loader            
  ----------------- ----------------- ----------------- ----------------------------
  1.21.11           21+               0.17.3            `SpotifyCraft-1.21.11.jar`

  26.1              25+               0.17.3            `SpotifyCraft-26.1.jar`

  26.1.1            25+               0.17.3            `SpotifyCraft-26.1.1.jar`

  26.1.2            25+               0.19.3            `SpotifyCraft-26.1.2.jar`

  26.2              25+               0.17.3            `SpotifyCraft-26.2.jar`

  26.3              25+               0.17.3            `SpotifyCraft-26.3.jar`
  ----------------------------------------------------------------------------------

**All builds require Fabric API** for the matching Minecraft version.
For Minecraft 26.1.2, use Fabric API **0.154.2+26.1.2 or newer for that
Minecraft version**.

> ⚠️ **Minecraft 26.3 users:** Choose the `-Fix.jar` build. It fixes a
> Radio keyboard-registration issue that could cause the game to crash
> during startup.

> ℹ️ **Minecraft 1.21.11 users:** This version uses the Classic
> interface and includes the card-spacing and lyric-glow fixes. The
> redesigned Ribbon dashboard, integrated Radio and JSON settings
> transfer are currently exclusive to the listed 26.x builds. We're
> working to bring more of the newer features to 1.21.11.

> 🚧 **Minecraft 26.4:** A compatible SpotifyCraft build is in
> development. We'll share it when it is ready.

**Important:** Older releases may have different features. Always read
the release notes and check the JAR filename before downloading.

------------------------------------------------------------------------

## 🧰 Installation

New to Fabric mods? No problem --- follow these steps:

1.  **Install Fabric Loader** for the Minecraft version you want to
    play. Use the [official Fabric
    installer](https://fabricmc.net/use/), or select the Fabric profile
    in your launcher (such as Modrinth).
2.  **Download Fabric API** for the same Minecraft version from
    [Modrinth](https://modrinth.com/mod/fabric-api).
3.  **Download SpotifyCraft** from the [Releases
    page](https://github.com/CapitalistEnemy1/Spotify-Craft-/releases).
    Make sure you choose the JAR for your Minecraft version.
4.  **Close Minecraft**, then place both the Fabric API JAR and
    SpotifyCraft JAR into that profile's `mods` folder.
5.  Make sure you have **only one SpotifyCraft JAR** active in the
    `mods` folder. Do not install multiple SpotifyCraft versions at the
    same time.
6.  Launch Minecraft and join a world.
7.  Press **`J`** to open SpotifyCraft. Open the **Spotify** page to set
    up music playback, or choose **Radio** to listen to a station.

💡 **Good to know:** Radio is already bundled with the 26.x SpotifyCraft
builds. You do not need to install a separate radio mod.

------------------------------------------------------------------------

## ⌨️ Default keybinds

  Key     Action
  ------- --------------------------------------------------
  `J`     Open SpotifyCraft
  `F8`    Switch between Chill and PvP profiles
  `F9`    Skip to the next song
  `F10`   Toggle Clip mode (shows only the sky and lyrics)
  `N`     Bookmark the current lyric line

You can change these shortcuts under **Options → Controls → Key Binds**.
You can also assign keys for play/pause, previous track, toggling sky
lyrics and syncing lyrics at your location.

Some older versions may list these controls under **Lyrics Cord**.

------------------------------------------------------------------------

## 🎧 Music services and lyrics

  -----------------------------------------------------------------------
  Service                             What to expect
  ----------------------------------- -----------------------------------
  **Spotify**                         Choose **Automatic** or **Web API**
                                      under Spotify. Free and Premium
                                      accounts are supported. Spotify Web
                                      API playback controls require
                                      Premium.

  **Apple Music**                     Supported through local media
                                      support. Track progress and lyric
                                      matching may vary depending on the
                                      song.

  **YouTube Music**                   Currently not working.

  **Internet radio**                  The 26.x Radio tab works
                                      independently of your Spotify
                                      account.
  -----------------------------------------------------------------------

SpotifyCraft retrieves lyrics from [LRCLIB](https://lrclib.net/). Synced
lyrics need a matching timed entry for the recording you are playing.

If the lyrics do not appear, or the wrong lyrics show up:

-   Check that the song title and artist match the recording.
-   If the correct lyrics are consistently early or late, adjust
    **Lyrics → Fine timing**.
-   Some tracks may not have synced lyrics available.

------------------------------------------------------------------------

## ⚙️ Import and export settings (26.x)

You can transfer your SpotifyCraft preferences between setups using
settings files.

Open **`J` → Menu → Settings files** in either 26.x dashboard layout.

  -----------------------------------------------------------------------
  Button                              What it does
  ----------------------------------- -----------------------------------
  **Export settings**                 Opens a Save As window so you can
                                      choose where to save your
                                      preferences as a JSON file.

  **Import settings**                 Opens a file picker so you can
                                      select a SpotifyCraft settings JSON
                                      file. The mod checks the file
                                      before applying and saving
                                      recognised settings.
  -----------------------------------------------------------------------

The export contains **86 preferences**, including your layout, colours,
lyric timing, sky, HUD and performance options.

For safety, licence codes, redemption records and Spotify client IDs are
**not** included. Radio favourites and listening history are stored
separately.

💡 **Tip:** Export your current settings before importing someone else's
setup. That way, you can restore your own preferences from your backup
if you want to.

------------------------------------------------------------------------

## 🔒 Security and file checks

Only download SpotifyCraft from the project's official release pages and
check that the JAR matches your Minecraft version.

The project's earlier scan screenshots show the files that were tested
at the time. **They do not verify newer releases**, so check the exact
file you plan to install.

-   [View the source
    repository](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod)
-   [Inspect the build
    workflow](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod/actions/workflows/build.yml)
-   [Scan the repository with
    ScanRepo](https://www.scanrepo.dev/scan/github/CapitalistEnemy1/Spotify-Craft-MC-Mod)
-   [Check a release file with
    VirusTotal](https://www.virustotal.com/gui/home/upload)

Earlier scan screenshots:

-   [JAR
    scan](https://github.com/CapitalistEnemy1/Spotify-Craft-/blob/main/non-malware-proof.png?raw=true)
-   [Batch-file
    scan](https://github.com/CapitalistEnemy1/Spotify-Craft-/blob/main/no-malware-bat2.png?raw=true)
-   [Additional
    scan](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod/blob/main/no-malware.png?raw=true)

The maintainer describes the batch file as a source-build tool. **You do
not need to run it to install a release JAR.** A detection percentage by
itself cannot prove whether a file is safe or unsafe.

------------------------------------------------------------------------

## 📜 Source and licence

The [main SpotifyCraft
project](https://github.com/CapitalistEnemy1/Spotify-Craft-) lists the
project under the [MIT Licence](LICENSE).

The [source and build
repository](https://github.com/CapitalistEnemy1/Spotify-Craft-MC-Mod)
described in the original release targets **Minecraft 1.21.11**.
Building that source produces the 1.21.11 version. For other Minecraft
versions, download the matching release JAR.

The bundled radio player is based on AnonBOTpl's Fabric Radio Mod. Radio
station directory data comes from [Radio
Browser](https://www.radio-browser.info/).

------------------------------------------------------------------------

## ⚠️ Disclaimer

SpotifyCraft is an unofficial fan-made project. It is **not affiliated
with, endorsed by or sponsored by Spotify AB, Mojang or Microsoft**.
Spotify and Minecraft are trademarks of their respective owners.

**Maintainer's note:** If a rights holder asks us to take the project
down, we will comply. Any replacement would be independently written and
released under a new name, without reusing disputed source code.

------------------------------------------------------------------------

## 💚 Thanks for checking out SpotifyCraft!

If you enjoy the mod, consider sharing it with your friends, reporting
bugs and suggesting features. Your feedback helps us improve
SpotifyCraft and bring more features to more Minecraft versions.

**Happy crafting, and enjoy the music!** 🎶
