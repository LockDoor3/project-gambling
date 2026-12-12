# Project Gambling Changelog

This changelog follows Keep a Changelog and Semantic Versioning.

## 1.0.5 (Minecraft 1.20.1 Forge)

- Added Plinko with 8–16 rows, four difficulties, single drops, and 100-ball rounds for the cost of 99 wagers.
- Added Plinko to the home screen, navigation, history, statistics, server configuration, and all 15 languages. Paid rounds survive reconnects and restarts.
- Increased combined history capacity to 800 results. See the [Plinko rules and payout tables](docs/PLINKO.md).

## 1.0.4 (Minecraft 1.20.1 Forge / Minecraft 1.21.1 NeoForge)

- Added Slots with six reels, 51 paylines, cascades, Sticky Wilds, Bonus and Super Bonus, interactive line previews, and confirmed repeat purchases for paid bonuses.
- Added Lucky Scratch and Treasure Map. Tickets use continuous scratch masks, retain unfinished progress, and offer automatic opening, paytables, statistics, and view-only historical results.
- Expanded Treasure Map to 13 results with at most ten coal per ticket. Lucky Scratch keeps its previous return after swapping the diamond and emerald paytable entries. Previously purchased tickets retain their original rules.
- Updated the Possible Drops window in Cases, result cards in Lottery, fullscreen layout, EMC formatting and combined history for all seven minigames.
- Ported the current interface, resources, and server-side settlement to NeoForge 1.21.1. The NeoForge screen applies world blur before drawing the interface.

## Forge 1.0.3 (Minecraft 1.20.1)

- Expanded Crash and auto cashout to 1,000×, added accelerated post-cashout playback, and improved bet cooldown feedback.
- Made the recent-results bar use the available width on all five game screens.

- Added a Cases sound that follows cards crossing the pointer at all three spin speeds.
- Added a separate Cases spin sound toggle in Settings.
- Added a distinct result sound for payouts of at least 50 times the original wager in all five games.
- Play Cases result sounds when the reel stops and use the actual payout to distinguish losses, break-even rounds, and wins.
- Added a three-second perimeter effect for payouts of at least 50× and made High the default visual preset for new settings.
- Expanded history to 100 recent rounds per game with a combined view of up to 500 rounds.
- Added Skip to finish the post-cashout Crash animation at the confirmed final multiplier.
- Added the Supreme Triple Nether Star to Cases, with 75×, 150×, and 300× payouts and a 98% theoretical RTP on each difficulty.

## Forge 1.0.2 (Minecraft 1.20.1) / NeoForge 1.0.0 (Minecraft 1.21.1)

- Added five switchable GUI themes with previews and saved client preferences.
- Updated White with flat buttons, stronger contrast, and shadow-free input text.
- Simplified the header and kept Settings in the sidebar.
- Refined Mines payouts above 50× and recorded the reached multiplier for losses.

## [1.0.0] — Initial Release

### Added

- Crash, Roulette, Upgrader, and Mines minigames using the existing ProjectE EMC balance.
- Animated interface, result sounds, round history, statistics, and per-game filters.
- Crash auto cash-out, Mines auto-open, configurable wagers, and administrative commands.
- Player sound and animation settings, with localization in 15 languages.
- Server-side wager validation, settlement, and migration from development saves.
