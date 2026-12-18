# Building SpotifyCraft

Install JDK 25 and Python 3.11 or newer. Set `JAVA_HOME` to that JDK and put its `bin` directory on PATH. Run commands from the repository root. The Gradle 9.8.2 wrapper downloads and checks Gradle on first use.

## GitHub Actions

[Build SpotifyCraft](.github/workflows/build.yml) runs on branch pushes, pull requests, manual runs and published releases. Each Minecraft version builds separately. A failure in one version leaves the other builds running.

To build on demand, choose **Actions → Build SpotifyCraft → Run workflow** on GitHub. Choose the branch and run it. Each successful job provides one ZIP containing the matching JAR.

For public downloads, publish a GitHub Release from a tag containing this workflow. After all seven jobs succeed, the release job attaches the seven raw JARs and SHA256SUMS.txt to that release. It never creates a release or replaces existing assets. Use a new tag for a new build. The release job alone gets write access. No personal token is required.

## Choose a version

Build one version in Windows PowerShell with this command.

    .\gradlew.bat "-Pmc=26.1.2" clean build

On macOS or Linux, use `bash ./gradlew -Pmc=26.1.2 clean build`. Omit the `-Pmc` option to build all seven versions. Gradle uses `python` on Windows and `python3` elsewhere. To use a specific interpreter, add `"-Ppython=C:\path\to\python.exe"` or the corresponding path on your system.

Gradle runs `ci/prepare.py` when the selected project has no local Minecraft JAR. The script verifies downloads, remaps 1.21.11 to intermediary names with Tiny Remapper and downloads Mod Menu from Modrinth for 26.x. The 26.1 and 26.1.1 projects share the 26.1.2 compilation target. Existing complete inputs are reused. If you have an incomplete `deps` directory, move it aside before retrying.

Each JAR is packaged after Gradle checks and then inspected by `ci/verify.py`. For example, a successful 26.1.2 build creates `26.1.2/build/libs/SpotifyCraft-Ribbon-26.1.2.jar`. Only distribute the mod JAR, never the contents of `deps`.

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
