# Lemuroid-S

A free, open-source retro game emulator for Android, based on [Lemuroid](https://github.com/Swordfish90/Lemuroid) and
libretro. Lemuroid's simplicity, with features inspired by [RetroArch](https://github.com/libretro/RetroArch).
No ads, no tracking, no "All files access".

> Unofficial fork of Lemuroid by [Swordfish90](https://github.com/Swordfish90), not affiliated with the original project.
> It has its own app ID, so it installs next to Lemuroid.

[![Support on Ko-fi](https://img.shields.io/badge/Support%20on-Ko--fi-FF5E5B?logo=kofi&logoColor=white)](https://ko-fi.com/dcxzero)

## Download

**GitHub:** [latest release](https://github.com/DCaedus/Lemuroid-S/releases/latest). There's one APK per processor
type: `-arm64-v8a.apk` for most phones and TVs, `-armeabi-v7a.apk` for older 32-bit devices, `-x86_64.apk` /
`-x86.apk` for Chromebooks and emulators.

**Google Play (closed test):** Lemuroid-S is in a closed test, which Google requires before an app can be
published on Google Play. Joining helps it get there:

1. Join the Google test group, with the Google account you use on your phone:
   https://groups.google.com/g/lemuroid-s-closed-testing
2. Open this link, tap **Become a tester**, then open the Google Play link to install the app:
   https://play.google.com/apps/testing/app.dcxzero.lemuroids

Please keep it installed for at least 14 days. If Google Play says the app isn't available, wait a few minutes
after joining the group and try again.

Both versions are signed with the same key, so you can switch between them without uninstalling. Most emulator
cores are inside the app; the big ones (PSP, 3DS, Dreamcast, arcade, DOS...) are downloaded the first time a game
needs them.

## Screenshots

<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_home.jpg" width="19%" alt="Home">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_games.jpg" width="19%" alt="Game list">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_game_portrait.jpg" width="19%" alt="Game in portrait">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5_game_menu.jpg" width="19%" alt="In-game menu">
</p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_game_landscape.jpg" width="78%" alt="Game in landscape">

<sub>Game shown: <i>Thwaite</i>, free homebrew by Damian Yerrick (pinobatch).</sub>

## New in Lemuroid-S

**Systems**
- **10 new systems:** SG-1000, 32X, Atari 5200, Dreamcast, Neo Geo CD, Virtual Boy, Pokémon Mini, Vectrex,
  ColecoVision and Intellivision

**Saves and storage**
- **One Lemuroid-S folder** for ROMs, BIOS, saves, states and covers, sorted by system. It survives reinstalls and
  is easy to back up
- **RetroArch-compatible saves and save states**
- **Import Saves** from RetroArch, other emulators, a folder or a ZIP file; replaced saves are kept as backups
- **Autosave slot**, filled on exit and every 5–30 minutes while playing

**Playing**
- **Turbo button**, shown or hidden per console
- **Volume** slider and Mute in the game menu
- **30 FPS mode** to save battery and run games lighter, from Settings or the in-game menu
- **Smooth on fast screens:** 90/120 Hz phones switch to 60 Hz while playing, which also saves battery
- **Screen orientation:** system, portrait or landscape

**Look and feel**
- **Light, dark or system theme**, Material You wallpaper colors, and pure black for OLED screens
- **Large tiles, small tiles or list** for every screen
- **Frequently played** row on Home
- **Discover** row on Home: unplayed games in a daily shuffle that favors well-known, acclaimed games
- **Console icons in color** on soft lit tiles, and a subtle two-corner light behind the main screens
- **New icon**

**Setup and downloads**
- **First-launch setup** for Data saver, folders, permissions and importing saves
- **Data saver:** downloads over Wi-Fi only
- **Download all cores and covers** at once
- **30 languages**, with a per-app language on Android 13+
- **Update checker** (GitHub version): daily, weekly or monthly, and asks first on mobile data
- **About page** with credits and the license of each core

## Improved from Lemuroid

- **Cores:** up to date, including melonDS DS for DS and Azahar for 3DS (with save states). The most popular are
  built in; the big ones download the first time a game needs them
- **Core settings for every core**, even before its first game. CPU and resolution are set to the fastest mode
  and the console's own resolution, so there's nothing to tune
- **Arcade:** FinalBurn Neo first, MAME 2003-Plus for games FBNeo can't run, with proper game titles
- **Game databases** updated for every system (No-Intro, Redump and the current FBNeo and MAME 2003-Plus lists)
- **ROM loading:** games load straight from your folders, zipped or not, without copying them first
- **Fast-forward:** up to 8x, with normal, lower or muted audio and an on-screen button
- **In-game menu:** redesigned as a side panel with grouped options, video filters and quick switches
- **Video filters** (was LCD/CRT and HD mode): HD mode (Low, Mid, High), Sharp, Smooth, CRT, LCD, Scale2x and
  xBR, plus Auto, which picks the best one for each console, and a filter per console
- **Touch controls:** a 6-button layout for Genesis and arcade, and better placement in landscape
- **Controllers:** analog triggers can be remapped like L2/R2, shortcuts for fast-forward, turbo and quick
  save/load, and controllers you've used before are remembered with their buttons
- **Tilt input** in every game
- **Covers like RetroArch:** box art, screenshot or title screen per console, or import RetroArch's
- **Google Drive save sync** (Google Play version): Google's current sign-in, showing the linked account

## Kept from Lemuroid

- Android TV support
- Automatic save and restore of game states
- ROM scanning and indexing
- Quick save/load
- Customizable touch controls (size and position)
- Local multiplayer

## Supported systems

- Atari 2600 (A26) ([stella](https://docs.libretro.com/library/stella/))
- Atari 5200 (A52) ([a5200](https://docs.libretro.com/library/atari5200/))
- Atari 7800 (A78) ([prosystem](https://docs.libretro.com/library/prosystem/))
- Atari Lynx (Lynx) ([handy](https://docs.libretro.com/library/handy/))
- Nintendo (NES) ([fceumm](https://docs.libretro.com/library/fceumm/))
- Super Nintendo (SNES) ([snes9x](https://docs.libretro.com/library/snes9x/))
- Game Boy (GB) ([gambatte](https://docs.libretro.com/library/gambatte/))
- Game Boy Color (GBC) ([gambatte](https://docs.libretro.com/library/gambatte/))
- Game Boy Advance (GBA) ([mgba](https://docs.libretro.com/library/mgba/))
- Nintendo 64 (N64) ([mupen64plus](https://docs.libretro.com/library/mupen64plus/))
- Nintendo DS (NDS) ([melonDS DS](https://github.com/JesseTG/melonds-ds))
- Nintendo 3DS (3DS) ([azahar](https://github.com/azahar-emu/azahar)) (64-bit ARM devices)
- Virtual Boy (VB) ([beetle_vb](https://docs.libretro.com/library/beetle_vb/))
- Pokémon Mini (PM) ([pokemini](https://docs.libretro.com/library/pokemini/))
- Sega Genesis (aka Megadrive) ([genesis_plus_gx](https://docs.libretro.com/library/genesis_plus_gx/))
- Sega CD (aka Mega CD) ([genesis_plus_gx](https://docs.libretro.com/library/genesis_plus_gx/))
- Sega Master System (SMS) ([genesis_plus_gx](https://docs.libretro.com/library/genesis_plus_gx/))
- Sega Game Gear (GG) ([genesis_plus_gx](https://docs.libretro.com/library/genesis_plus_gx/))
- Sega SG-1000 (SG-1000) ([genesis_plus_gx](https://docs.libretro.com/library/genesis_plus_gx/))
- Sega 32X (32X) ([picodrive](https://docs.libretro.com/library/picodrive/))
- Sega Dreamcast (DC) ([flycast](https://docs.libretro.com/library/flycast/))
- PlayStation (PSX) ([PCSX-ReARMed](https://docs.libretro.com/library/pcsx_rearmed/))
- PlayStation Portable (PSP) ([ppsspp](https://docs.libretro.com/library/ppsspp/))
- FinalBurn Neo (Arcade) ([fbneo](https://github.com/libretro/FBNeo/))
- MAME 2003-Plus (Arcade) ([mame2003_plus](https://docs.libretro.com/library/mame2003_plus/))
- Neo Geo CD (NGCD) ([neocd](https://docs.libretro.com/library/neocd/))
- Neo Geo Pocket (NGP) ([mednafen_ngp](https://docs.libretro.com/library/beetle_neopop/))
- Neo Geo Pocket Color (NGC) ([mednafen_ngp](https://docs.libretro.com/library/beetle_neopop/))
- NEC PC Engine (PCE) ([beetle_pce_fast](https://docs.libretro.com/library/beetle_pce_fast/))
- WonderSwan (WS) ([beetle_cygne](https://docs.libretro.com/library/beetle_cygne/))
- WonderSwan Color (WSC) ([beetle_cygne](https://docs.libretro.com/library/beetle_cygne/))
- ColecoVision (CV) ([gearcoleco](https://github.com/drhelius/Gearcoleco))
- Intellivision (INTV) ([freeintv](https://docs.libretro.com/library/freeintv/))
- Vectrex (VEC) ([vecx](https://docs.libretro.com/library/vecx/))
- DOS ([dosbox_pure](https://github.com/schellingb/dosbox-pure))

Lemuroid-S doesn't include any games: use your own legally obtained game files.

## Support development

Lemuroid-S is free and always will be. If you'd like to support it, you can leave a voluntary tip on
[Ko-fi](https://ko-fi.com/dcxzero). Thank you!

## Credits

[Lemuroid](https://github.com/Swordfish90/Lemuroid) and [LibretroDroid](https://github.com/Swordfish90/LibretroDroid) by
Swordfish90, [RetroArch](https://github.com/libretro/RetroArch) and the [libretro](https://www.libretro.com/) project, and the
authors of every emulator core and video filter. Each core keeps its own license. Game scores for Home's Discover row
come from [Wikidata](https://www.wikidata.org/) (CC0).
System icons: the Retrosystem theme from [RetroArch's assets](https://github.com/libretro/retroarch-assets) (libretro),
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), rendered from its SVG sources (the logo removed from the Atari 2600 icon). Retrosystem is based on BAXY Square's
[Retroactive and Systematic themes](https://github.com/baxysquare/baxy-retroarch-themes) (MIT License). Full notices: 
[`system-icons.txt`](modules/lemuroid-app/src/main/assets/licenses/system-icons.txt).

## License

[GPL-3.0](COPYING) · [Privacy policy](PRIVACY.md)
