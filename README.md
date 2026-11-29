<h1 align="center">spectyy-patches</h1>

<p align="center">A <a href="https://reseam.app">Reseam</a> patch bundle for Android apps that the official bundle doesn't cover.</p>

<p align="center"><a href="https://reseam.app/add/?url=https%3A%2F%2Fgithub.com%2FSpectyy%2Fspectyy-patches"><b>Add to Reseam Manager</b></a></p>

The link opens Reseam Manager, which shows the bundle's apps, patches and signing key before adding it. Without Reseam Manager, it opens a page with the steps.

## Patches

### `nl.rtl.videoland.v2` 1.119.2 (Videoland, phone/tablet and Android TV)

| Patch | What it does |
|---|---|
| Hide ads | Stops pre-roll, mid-roll, pause and banner ads. Live channels play without Yospace ad insertion where the channel has a fallback stream. |
| Disable tracking | Turns off Tealium, Snowplow, NPAW, New Relic, the advertising ID, and Firebase and Facebook measurement. On phones it also covers Salesforce analytics and Usabilla events. |

Tested: the Android TV build (versionCode 1638) was patched, installed on an NVIDIA SHIELD, paired, and played videos with no ads. The phone build (1637) applies cleanly, and every hook was checked in the decompiled output.

The patches find their code by Bedrock Streaming class names and the strings each method loads, not by obfuscated method names. That way one patch covers both builds and can keep working across app updates. If a target stops matching after an update, Reseam reports which one.

A patched app is signed with a different key, so it can't update the Play Store version. Uninstall that first, or add Change package name from the official bundle to install it alongside. Disable Play Store updates keeps the app on the patched version.

## Signing key

Releases are signed with this public key. Reseam Manager shows it when you add the bundle.

```text
b94d87c9eefc7d93013cc22bbb3df23800d43f3cdcef94303094f7baacd7573e
```

## Build

You need JDK 17, the Android SDK (`ANDROID_HOME`), the [`reseam` CLI](https://reseam.app/docs/cli/install/) 1.2.1, and a bundle signing key at `~/.reseam/bundle-signing.key`.

```shell
./gradlew bundle
reseam patch app.apkm --bundle build/reseam/spectyy-patches.reseam --trust <public key> --output patched.apks
```

## Credits and license

The Videoland patches are ports of the Morphe patches by [Dutch App Patches](https://gitlab.com/johninnld/nl-morphe-patches). This bundle is licensed GPL-3.0-or-later; see [LICENSE](LICENSE) and [NOTICE](NOTICE).

This project is not affiliated with the publishers of the apps it patches, or with Reseam.
