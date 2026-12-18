# Building SpotifyCraft

Use a JDK 25 installation and the included Gradle 9.8.2 wrapper. Run commands from the repository root. Use ./gradlew instead of .\gradlew.bat on macOS and Linux. The first run downloads Gradle unless it is already cached.

## GitHub Actions

[Build SpotifyCraft](.github/workflows/build.yml) runs on branch pushes, pull requests, manual runs and published releases. Each Minecraft version builds separately. A failure in one version leaves the other builds running.

To build on demand, choose **Actions → Build SpotifyCraft → Run workflow** on GitHub. Choose the branch and run it. Each successful job provides one ZIP containing the matching JAR.

For public downloads, publish a GitHub Release from a tag containing this workflow. After all seven jobs succeed, the release job attaches the seven raw JARs and SHA256SUMS.txt to that release. It never creates a release or replaces existing assets. Use a new tag for a new build. The release job alone gets write access. No personal token is required.

## Choose a version

On a fresh checkout with Python 3.11+ and JDK 25, run the following from the repository root. Use python3 on Linux or macOS.

    python ci/prepare.py 26.4
    .\gradlew.bat -Pmc=26.4 build
    python ci/verify.py 26.4

The preparation step downloads Mojang client files and libraries, Fabric dependencies and Mod Menu where needed. It remaps 1.21.11 to intermediary names with Tiny Remapper. The script uses the same 26.1.2 compile target for 26.1 and 26.1.1 as the original recovery build. It refuses to overwrite existing deps directories. Reuse those inputs for later builds by skipping preparation.

Only that project is configured. Replace 26.4 with any version folder name. The output is 26.4/build/libs/SpotifyCraft-Ribbon-26.4.jar. With all dependencies installed, build every version with .\gradlew.bat build.

## Supply dependencies manually

This recovered build uses the Java plugin and requires local game files. It does not download Minecraft or remap source names. To skip the preparation script, create the following paths inside the chosen version directory.

| Path | Contents |
| --- | --- |
| deps/minecraft.jar | Minecraft client or merged game JAR. Use Fabric intermediary mappings for 1.21.11 and official names for 26.x. |
| deps/fabric-api.jar | Matching Fabric API bundle with its nested module JARs. |
| deps/libs/ | Compile dependencies as individual JARs directly inside the folder. |

Use the matching client libraries from your launcher. Include Mojang libraries, Guava, Gson, JOML, LWJGL including Tiny File Dialogs, SLF4J, FastUtil, Netty and Apache libraries. The local build used Gson 2.15.0, LWJGL 3.4.1, Fabric Loader 0.20.1, Sponge Mixin 0.17.2+mixin.0.8.7 and ASM 9.10.1. Include Mod Menu 18 for the 26.x radio integration. Keep dependencies and credentials out of Git.

### Local cache option

Without deps/minecraft.jar the build looks for ModrinthApp in AppData/Roaming and Fabric files under ~/.gradle/caches. Override the launcher directory with -PmodrinthDir=PATH. If any cache entry is missing, use the explicit layout above. See [gradle/mod.gradle](gradle/mod.gradle) for the exact lookup rules.

The cache build compiles 26.1 and 26.1.1 against 26.1.2. The local 26.4 profile provides Fabric API labelled 26.4.1. Use exact matching files in deps for release testing. The 1.21.11 compiler targets Java 21. Gradle applies access wideners only to temporary compiler inputs. Fabric applies them at runtime.

## Test a change

Start with a separate Fabric profile. Remove older SpotifyCraft copies. Check the J menu, playback controls, radio switching, toast artwork and sky lyrics. Test on the actual game version before releasing. Do not post Spotify tokens or personal configuration in issue reports.
