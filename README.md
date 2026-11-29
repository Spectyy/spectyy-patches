# Videoland patches for Reseam

[Reseam](https://reseam.app) patches for **Videoland** (`nl.rtl.videoland.v2`), for both the phone/tablet build and the Android TV build.

**Add to Reseam Manager:** <https://reseam.app/add/?url=https%3A%2F%2Fgithub.com%2FSpectyy%2Fvideoland-patches>

## Patches

| Patch | What it does |
|---|---|
| **Hide ads** | Stops pre-roll, mid-roll, pause and banner ads. Live channels play without Yospace ad insertion where the channel has a fallback stream. |
| **Disable tracking** | Turns off Tealium, Snowplow, NPAW, New Relic, the advertising ID, and Firebase and Facebook measurement. On phones it also covers Salesforce analytics and Usabilla events. |

Both patches are on by default.

## Tested

| Build | Version | Result |
|---|---|---|
| Android TV | 1.119.2 (1638) | Patched, installed on an NVIDIA SHIELD, paired, played with no ads |
| Phone/tablet | 1.119.2 (1637) | Patched; every hook confirmed in the decompiled output. Not yet run on a device. |

The patches find their code by Bedrock Streaming class names and the strings each method loads, not by obfuscated method names. That way one patch covers both builds and can keep working across app updates. If a target stops matching after an update, Reseam reports which one.

## How Videoland shows ads

The player uses Bedrock Streaming's own ad engine (`com.bedrockstreaming.feature.adengine`). Videoland's video API attaches an ad request to each video. The app fetches a VMAP from it, resolves the VAST ads it lists, and plays them before or inside the stream. Depending on remote config (`playerAdsLoaderEnabled`), the ads play through ExoPlayer's AdsLoader or as separate items queued before the content. The number of ads is decided by the ad server. **Hide ads** blocks both routes where they request ads, and also turns off pause ads, L-banners and Yospace DAI.

## Build

You need JDK 17, the Android SDK (`ANDROID_HOME`), the [`reseam` CLI](https://reseam.app/docs/cli/install/) 1.2.1, and a bundle signing key at `~/.reseam/bundle-signing.key`.

```shell
./gradlew bundle
reseam patch videoland.apkm --bundle build/reseam/videoland-patches.reseam --trust <public key> --output videoland-patched.apks
```

## Credits and license

**Hide ads** and **Disable tracking** are ports of the Morphe patches for Videoland by [Dutch App Patches](https://gitlab.com/johninnld/nl-morphe-patches). The port is licensed GPL-3.0-or-later, the same as the original; see [LICENSE](LICENSE) and [NOTICE](NOTICE).

This project is not affiliated with Videoland, RTL, Bedrock Streaming or Reseam.
