<p align="center"><img src="assets/tuneryou-keyline.svg" width="88" alt="TunerYou app icon"></p>
<h1 align="center">TunerYou</h1>
<p align="center"><strong>Find music, listen, and follow the lyrics.</strong><br>An Android music player with synchronized lyrics and a local library.</p>
<p align="center"><a href="README.md">日本語</a> · English</p>
<p align="center">
  <a href="https://github.com/inaho-tech/TunerYou/releases"><img src="https://img.shields.io/badge/Get%20it%20on-GitHub-181717?logo=github" alt="Get it on GitHub"></a>
</p>

## About

Search YouTube Music for songs, artists, and playlists, play audio in the background, and follow synchronized lyrics when available. Favorites, playback history, playlists, and offline data are stored on the device. Online features connect to their respective service providers.

## Features

- Search suggestions as you type, with search results shown after submission
- Playback queue, shuffle, repeat, and playback speed controls
- Synchronized lyrics, tap to seek, and adjustable lyric text size
- Favorites, history, playlists, artist follows, and offline audio and artwork
- Themes, font options, reduced motion, and an optional hidden system navigation bar

## Build

Use Android Studio with JDK 17 or later and Android SDK 36. Run `./gradlew assembleDebug` from the project root. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Updates

TunerYou checks [GitHub Releases](https://github.com/inaho-tech/TunerYou/releases) at startup and from Settings. It downloads the APK and opens Android’s package installer. Updates must be signed with the same key as the installed app.

## Disclaimer

TunerYou is an independently developed, unofficial client. It is not affiliated with Google LLC, YouTube, or any of their affiliates.

TunerYou is not intended for copyright infringement. Please follow each service’s terms of use and all applicable laws. Only play, download, or otherwise use content when you have the necessary rights for that use.

Changes to third-party services may temporarily interrupt search or playback.

Rights holders can submit inquiries or takedown requests through [GitHub Issues](https://github.com/inaho-tech/TunerYou/issues).

## License

See the [GNU GPL v3](LICENSE) for distribution terms. Required third-party notices are bundled in the APK and displayed under Settings → Open-source licenses. The source corresponding to a published APK is available from its release tag.

## Author

[Inaho Tech](https://github.com/inaho-tech)
