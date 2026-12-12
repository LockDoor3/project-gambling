<p align="center">
  <img src="src/main/resources/logo.png" alt="Project Gambling logo" width="160" height="160">
</p>

<p align="center"><strong>English</strong> · <a href="README.ru.md">Русский</a></p>

<h1 align="center">Project Gambling</h1>

<p align="center">Animated EMC minigames in your ProjectE Transmutation Table or Tablet.</p>

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/projecte-gambling"><img src="https://img.shields.io/badge/CurseForge-Download-F16436?style=for-the-badge&amp;logo=curseforge&amp;logoColor=white" alt="Download on CurseForge"></a>
  <a href="https://github.com/LockDoor3/ProjectE-Gambling"><img src="https://img.shields.io/badge/GitHub-Source-24292F?style=for-the-badge&amp;logo=github" alt="Source on GitHub"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.20.1-4D7C36?style=flat-square" alt="Minecraft 1.20.1">
  <img src="https://img.shields.io/badge/Forge-47.4.0%2B-E09542?style=flat-square" alt="Forge 47.4.0 or later in the 47.x series">
  <img src="https://img.shields.io/badge/Java-17-C55530?style=flat-square" alt="Java 17">
  <img src="https://img.shields.io/badge/Release-1.0.5-8652C7?style=flat-square" alt="Release 1.0.5">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-238357?style=flat-square" alt="MIT License"></a>
</p>

## Quick start

This branch builds **Project Gambling 1.0.5** for **Minecraft 1.20.1** and **Forge**. Minecraft 1.21.1 has a [separate branch](https://github.com/LockDoor3/ProjectE-Gambling/tree/NeoForge_1.21.1).

1. Download [Project Gambling on CurseForge][curseforge] and [ProjectE PE1.0.1][projecte].
2. Put both JARs in the `mods/` folder of a **Minecraft 1.20.1** profile with **Forge** and **Java 17**.
3. Open a **Transmutation Table** or **Transmutation Tablet** and select **Gambling**.

See the [installation guide](docs/INSTALL.md) for singleplayer, dedicated servers, and upgrades from older builds.

> All wagers and payouts use in-game EMC only.

## Eight ways to play

| Game | How it works |
| --- | --- |
| **Crash** | Cash out before the crash, set an optional auto cash-out target up to 1,000×, or skip the remaining graph after cashing out. |
| **Roulette** | Bet on even, odd, zero, or one of the three dozens. The reel lands on the confirmed number and shows your net result. |
| **Upgrader** | Set a target payout and see your chance of success before betting. Use a probability or multiplier preset to fill the target. |
| **Mines** | Set 1–24 mines on a 5×5 board. Open safe tiles to raise the multiplier, then cash out. Auto-open can pick one tile at a time. |
| **Cases** | Choose one of three difficulties and open a case for an EMC payout. See the [eight drops and their probabilities](docs/CASES.md). |
| **Slots** | Six reels, 51 paylines, cascades, Sticky Wilds, and Bonus and Super Bonus rounds. Bonus Buy offers confirmed purchases and lets you repeat a paid bonus from its result screen. See the [Slots guide](docs/SLOTS.md). |
| **Lottery** | Scratch Lucky Scratch for matching items, or reveal five cells in Treasure Map and apply the Heart of the Sea and TNT effects. Unfinished tickets can be resumed. See the [Lottery guide](docs/LOTTERY.md). |
| **Plinko** | Choose 8–16 rows and drop one ball or confirm 100 balls for the price of 99. [Rules and payout tables](docs/PLINKO.md). |

## History, settings, and languages

- **History and statistics** — review up to 100 rounds per game and up to 800 across all eight games. Lifetime statistics include total wagered, total paid out, net result, and win rate. Completed Lottery tickets and Plinko results can be opened from history.
- **EMC shortcuts** — combine K, M, B and T in any order. For example, `1kk` = `1m`, and `1km` = `1b`. Cyrillic suffixes and decimal input are supported.
- **Interface settings** — choose one of five themes, a graphics preset, and a standard or fullscreen layout. Adjust spin durations and sound volume. Cases spin sounds can be turned off separately. Choose the interface language in Minecraft.

The interface is available in English, Russian, German, French, Spanish, Brazilian Portuguese, Simplified and Traditional Chinese, Japanese, Korean, Polish, Ukrainian, Italian, Turkish, and Czech.

## Documentation

| Document | What you'll find |
| --- | --- |
| [Installation](docs/INSTALL.md) | Downloads, version requirements, client and server setup, and upgrades |
| [Game guide](GUIDE.md) | Game rules, controls, EMC shortcuts, and server configuration |
| [Changelog](CHANGELOG.md) | Changes in the Forge and NeoForge releases |
| [Third-party notices](THIRD-PARTY.md) | Information about audio assets and dependencies |

### For developers

Use Java 17. Put `ProjectE-1.20.1-PE1.0.1.jar` in `libs/`. Run `.\gradlew.bat clean build` in PowerShell or `./gradlew clean build` on Linux and macOS. The JAR is written to `build/libs/`. The build checks game rules and localization keys.

The source code is licensed under the [MIT License](LICENSE). Maintained by **SSS_Loc**. Project Gambling is an independent, unofficial add-on for ProjectE and is unaffiliated with the ProjectE developers.

[curseforge]: https://www.curseforge.com/minecraft/mc-mods/projecte-gambling
[projecte]: https://www.curseforge.com/minecraft/mc-mods/projecte/files/4901949
