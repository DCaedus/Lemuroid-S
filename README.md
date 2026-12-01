# Lemuroid-S

Multi-system retro game emulator for Android. Free and open-source.<br>
Lemuroid's ease of use with [RetroArch's](https://github.com/libretro/RetroArch) features.<br>
Unofficial fork of [Lemuroid](https://github.com/Swordfish90/Lemuroid) and Libretro.

## Download

Lemuroid-S is currently in Google Play's closed testing stage.<br>
Help it get published on Google Play Store by joining the test and installing the app:<br>

1. Join the Google test group:<br>
   https://groups.google.com/g/lemuroid-s-closed-test
2. **Become a tester**, then open the Google Play link to install the app:<br>
   https://play.google.com/apps/testing/app.dcxzero.lemuroids

You need to join both links to join the closed test and install the app.<br>
If Play Store says the app isn't available, wait a few minutes after joining the group and try again.

## Screenshots

<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_home.jpg" width="19%" alt="Home">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_games.jpg" width="19%" alt="Game list">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_game_portrait.jpg" width="19%" alt="Game in portrait">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5_game_menu.jpg" width="19%" alt="In-game menu">
</p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_game_landscape.jpg" width="78%" alt="Game in landscape">

<sub>Game shown: <i>Thwaite</i>, free homebrew by Damian Yerrick (pinobatch).</sub>

## Lemuroid-S Features

- 10 new systems
- All your games, saves, states and covers in one Lemuroid-S folder
- Saves and states compatible with RetroArch
- Import saves from RetroArch and other emulators
- Autosave when you exit a game and every 5–30 minutes
- Fast-forward at x2, x4, x6 or x8 speed, with normal, lower or muted sound
- Turbo button
- Volume control in the game menu
- 30 FPS mode to save battery and run games lighter
- Smoother play on 90/120 Hz screens
- More screen orientation options
- Tilt controls in every game
- Controllers: remap analog triggers as L2/R2, set buttons for fast-forward, turbo and quick save/load, and previously used controllers are remembered
- Redesigned home screen and in-game menu
- Light, dark, pure black and wallpaper color themes (Material 3)
- New console icons
- Discover row with games to try, and tile or list views
- New video filters: Scale2x and xBR
- 30 languages
- Data saver: download over Wi-Fi only
- Download all cores and covers at once
- All emulator cores and Android libraries updated
- Nintendo DS now uses melonDS DS, and 3DS uses Azahar (replacing Citra)
- Arcade: FinalBurn Neo as the main core, with MAME 2003-Plus for games it can't run
- Updated game databases and names; arcade BIOS files no longer show up as games
- Faster game loading: games open straight from your folders, without copying them first
- Game covers fixed, with a choice of box art, screenshot or title screen
- Google Drive save sync (Google Play version)

## Kept from Lemuroid

- Android TV support
- Automatically save and restore game states.
- ROMs scanning and indexing
- Optimized touch controls
- Quick save/load
- Support for Zipped ROMs
- Display simulation (LCD/CRT)
- Gamepad support
- Local multiplayer
- Tilt input
- Customizable touch controls (size and position)
- Cloud save sync
- HD mode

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
