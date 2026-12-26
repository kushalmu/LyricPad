<p align="center">
  <img src="assets/lyricnoter-logo.svg" width="88" height="88" alt="LyricNoter Logo" />
</p>

<h1 align="center">LyricNoter</h1>

<p align="center">
  An offline-first Android songwriting &amp; voice-memo studio built with Jetpack Compose.
</p>

---

## Overview

**LyricNoter** keeps lyrics, multi-take voice recordings, lossless waveform edits, live vocal FX, and background beats together in one distraction-free notebook. Everything works 100% offline with local SQLite storage and portable encrypted/zipped **Vault** backups.

## Features

- **Organized 3-Tab Studio Editor (`Write` / `Audio` / `Craft`)**:
  - **Write**: Clean lyric canvas with Unicode script support (Latin, Romanized Hindi/Urdu, Devanagari), section chips, undo/redo, syllable counter, rhyme detection, and a collapsible `Tools` drawer.
  - **Audio**: Multi-take `.m4a` voice recorder paired with a dual-handle lossless waveform editor (`Trim` / `Cut` via `MediaExtractor` + `MediaMuxer`), timestamped marker pins, 5 live vocal FX presets (`Raw`, `Warm`, `Crisp`, `Lo-Fi`, `Hall`), and backing beat import + volume/sync mixer.
  - **Craft**: Key & capo selector, built-in Chord Synth Pad, visual/audio Metronome, section structure navigator, and Teleprompter mode.
- **6 Curated Themes & Custom Typography**:
  - Minimal Ink (Swiss), iPhone, Nothing, Airbnb, CRED, and Pinterest studio themes with spring/haptic micro-animations and optional UI sound feedback.
- **Portable Vault Backup & Sharing**:
  - Export and restore complete `.zip` Studio Vaults containing lyrics, metadata, markers, FX presets, voice takes, and backing tracks, or share monochrome PNG lyric cards and `.txt` song sheets.

## Building

```bash
./gradlew testDebugUnitTest assembleRelease
```
