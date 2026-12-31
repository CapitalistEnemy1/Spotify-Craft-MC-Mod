# Building SpotifyCraft

Install JDK 25 and Python 3.11 or newer. Set `JAVA_HOME` to that JDK and put its `bin` directory on PATH. Run commands from the repository root. The Gradle 9.8.2 wrapper downloads and checks Gradle on first use.

## GitHub Actions

[Build SpotifyCraft](.github/workflows/build.yml) runs on branch pushes, pull requests, manual runs and published releases. Each Minecraft version builds separately. A failure in one version leaves the other builds running.

To build on demand, choose **Actions → Build SpotifyCraft → Run workflow** on GitHub. Choose the branch and run it. Each successful job provides one ZIP containing the matching JAR.

For public downloads, publish a GitHub Release from a tag containing this workflow. After all eight jobs succeed, the release job attaches the eight raw JARs and SHA256SUMS.txt to that release. It never creates a release or replaces existing assets. Use a new tag for a new build. The release job alone gets write access. No personal token is required.

## Choose a version

Build one version in Windows PowerShell with this command.

    .\gradlew.bat "-Pmc=26.1.2" clean build

On macOS or Linux, use `bash ./gradlew -Pmc=26.1.2 clean build`. Omit the `-Pmc` option to build all eight versions. Gradle uses `python` on Windows and `python3` elsewhere. To use a specific interpreter, add `"-Ppython=C:\path\to\python.exe"` or the corresponding path on your system.

Gradle runs `ci/prepare.py` when the selected project has no local Minecraft JAR. The script verifies downloads, remaps 1.21.11 to intermediary names with Tiny Remapper and downloads Mod Menu from Modrinth for 26.x. The 26.1 and 26.1.1 projects share the 26.1.2 compilation target. Existing complete inputs are reused. If you have an incomplete `deps` directory, move it aside before retrying.

Each JAR is packaged after Gradle checks and then inspected by `ci/verify.py`. For example, a successful 26.1.2 build creates `26.1.2/build/libs/SpotifyCraft(Fabric)(26.1.2).jar`. Only distribute the mod JAR, never the contents of `deps`.

## Supply dependencies manually

This recovered build uses the Java plugin and requires local game files. It does not download Minecraft or remap source names. To skip the preparation script, create the following paths inside the chosen version directory.

| Path | Contents |
| --- | --- |
| deps/minecraft.jar | Minecraft client or merged game JAR. Use Fabric intermediary mappings for 1.21.11 and official names for 26.x. |
| deps/fabric-api.jar | Matching Fabric API bundle with its nested module JARs. |
| deps/libs/ | Compile dependencies as individual JARs directly inside the folder. |

Use the matching client libraries from your launcher. Include Mojang libraries, Guava, Gson, JOML, LWJGL including Tiny File Dialogs, SLF4J, FastUtil, Netty and Apache libraries. The local build used Gson 2.15.0, LWJGL 3.4.1, Fabric Loader 0.20.1, Sponge Mixin 0.17.2+mixin.0.8.7 and ASM 9.10.1. Include Mod Menu 18 for the 26.x radio integration. Keep dependencies and credentials out of Git.

### Local cache option

Use `-PmodrinthDir=PATH` to explicitly opt into the original launcher-cache lookup for projects without a local Minecraft JAR. This requires an existing Modrinth installation and populated Fabric caches. See [gradle/mod.gradle](gradle/mod.gradle) for the lookup rules.

The cache build compiles 26.1 and 26.1.1 against 26.1.2. The local 26.4 profile provides Fabric API labelled 26.4.1. Use exact matching files in deps for release testing. The 1.21.11 compiler targets Java 21. Gradle applies access wideners only to temporary compiler inputs. Fabric applies them at runtime.

## Test a change

Start with a separate Fabric profile. Remove older SpotifyCraft copies. Check the J menu, playback controls, radio switching, toast artwork and sky lyrics. Test on the actual game version before releasing. Do not post Spotify tokens or personal configuration in issue reports.

## Experimental Forge and NeoForge clients
Set JAVA_HOME to JDK 25. Run `./gradlew -Pmc=26.1.2 :26.1.2:desktopPorts` (gradlew.bat on Windows). Find both JARs in 26.1.2/build/ports. The task downloads pinned loader libraries, adapts the common client sources in the build directory and checks class linkage and packaging. Edit the source and ports directories, never the generated copies. GitHub Actions keeps these experimental artifacts separate from the eight Fabric release files.

For V16 replace 26.1.2 in the project selector, task and output path above with any 26.x version in V17.md. Run `./gradlew build desktopPorts` to build the full matrix. SDK identities and SHA-256 hashes are in ports/dependencies.json and ports/versions.json. The 1.21.11 project uses Fabric intermediary names and has no desktopPorts task. Run the Java checks in .github/workflows/build.yml when testing a change to playlists, lyrics or desktop sessions. Use a clean build when deleting source files.

On systems where Gradle hangs while detecting filesystem support, add `--no-watch-fs`. For 26.4.1 alone run `./gradlew --no-watch-fs -Pmc=26.4.1 build desktopPorts` with JDK 25.

After building 26.1.2, run `python ci/test_desktop_lyrics.py` to test simulated desktop publication and lyrics without contacting a music service. Test classes use a temporary directory and are excluded from the mod.

V23 uses outbound MQTT over TLS. No Node service or Render deployment is required. The optional command `python ci/test_party.py --live-beta` connects to the EMQX public test broker with encrypted synthetic clients. This test is opt-in and is excluded from automatic CI runs. See [V23.md](V23.md) for network and privacy details.

Run `python ci/test_follow.py` after building 26.1.2 to check guest playback with simulated players offline.

On Windows run `python ci/test_windows_party.py` to check the embedded media helper against simulated sessions. The beta relay test uses one host and seven guests.

The optional `python ci/test_party_menu.py --live-beta` uses the public test relay with a simulated desktop player. It tests the switch from another song after a late track ID arrives, then checks the sync status returned to the host.

V23 adds tests for stale playback confirmations, independent guest skips, several consecutive tracks and repeated sync clicks. The live relay tests use simulated clients and do not control the system player.
