# Project Gambling · Game Guide

[← Project Gambling](README.md) · [Русский README](README.ru.md)

## Installation

See the [installation guide](docs/INSTALL.md) for downloads, client and dedicated server setup, and upgrade steps.

## Games

- **Cases.** Open a case with EMC at one of three difficulties. See the [Cases guide](docs/CASES.md) for all eight drops and probabilities.

- **Crash.** The multiplier grows along a curve and doubles every 7.5 seconds until settlement or the cap. The right panel shows the wager, quick wager controls, and the potential payout. Recent rounds appear in a horizontal bar at the top of each game. Hover a result for details.
- **Roulette.** Bet on even, odd, zero, or one of three ranges: 1–12, 13–24, and 25–36. Each range covers 12 of 37 outcomes. Nine numbers are visible on the reel, and the landed number briefly grows after the spin. Payouts are rounded down to whole EMC.
- **Upgrader.** Enter a wager and target payout or use the 1.5×, 2×, 5×, or 10× target presets. The colored dial shows the chance and its rating. The win chance is RTP × wager ÷ target payout. The minimum is 1%, and the absolute maximum is 100× the wager.
- **Minesweeper.** Choose between 1 and 24 mines on a 5×5 board. Safe tiles animate when revealed. Hitting a mine reveals all mine positions. The center of the cash-out button shows the current multiplier. Growth slows above 50×, and the highest possible multiplier stays below 300×. The slowdown lowers the expected return for deep runs. Finding every safe tile pays out automatically.

Gambling uses your ProjectE EMC balance and saves statistics and up to 100 recent results per game. Closing Gambling keeps Crash and Minesweeper rounds active while the Transmutation screen remains open. Leaving Transmutation or disconnecting settles the active round as a loss. After an unplanned restart, the server refunds unsettled Crash and Mines wagers that were saved in player data. Slots rounds and Lottery tickets retain their stored progress. Prepaid Plinko drops settle from saved player data.

Statistics show total wagered, total paid out, net result, completed rounds, wins, and win rate. For saves from earlier versions, wager and payout totals are recovered from the retained history and marked if older rounds could not be included.

The compact history is game-specific. Select its history button to show that game's last 100 rounds, or use History in the sidebar to see up to 800 rounds across all eight games, newest first. Lifetime statistics include rounds that have aged out of history. A settled round is revealed locally once its animation ends. Upgrader records that predate chance tracking are available in the full list.

Statistics can be filtered by game. Per-game totals include all new rounds and any older rounds retained at the time of the upgrade. The interface marks partial totals when earlier round records were already unavailable.

Crash supports optional auto cashout from 1.01× to 1,000.00×. If a round reaches 1,000×, the server settles it at 1,000× unless a lower auto target or a manual cashout already settled it. At a fixed multiplier within the range, the chance of reaching it is the configured RTP divided by the multiplier. Reaching the cap collects the entire remaining tail of the distribution. Payouts round down to whole EMC.

In Minesweeper, Auto-open picks unopened tiles one at a time, only in the active round and after each server confirmation. The slow, normal, and fast intervals are 1,000, 750, and 500 ms. Stop or use the manual cash-out button to cancel future reveals.

Settings let you choose separate durations of 1.0–3.0 seconds for Roulette and Upgrader. Cases has its own speed control on the wager panel with Normal (4 seconds), Fast (2.8 seconds), and Very Fast (1 second). Duration changes apply to the next round. Minesweeper tiles animate for 500 ms without delaying tile selection.

Open **Settings → Theme** to choose Blue, Gray, Purple, Green, or White. Each option previews its colors. Changes apply immediately and the client remembers your choice. Fullscreen expands the interface within the Minecraft window.

Wager and target fields accept EMC shortcuts such as `1k`, `1kk`, `1m`, `1b`, and `1t`. Decimal quantities such as `1.5k` are accepted when they resolve to a whole number of EMC.

## Slots

See the [Slots guide](docs/SLOTS.md) for paytables, paylines, bonus offers, and the measured RTP.

## Lottery

See the [Lottery guide](docs/LOTTERY.md) for Lucky Scratch, Treasure Map, payouts, and saved tickets.

## Plinko

See the [Plinko guide](docs/PLINKO.md) for all 36 payout tables, single drops, mass drops, and wager limits.

## Configuration

Forge creates `serverconfig/projecte_gambling-server.toml` in each world folder. Defaults are 95% RTP, wagers from 100 to 1,000,000,000 EMC, a 50× Roulette payout cap, and a 100 ms bet cooldown. Crash has a 1,000× cap. The wager limits apply to the stake. Payouts scale with the stake and the game multiplier. Existing worlds keep their saved wager and Roulette limits and cooldowns. Each game can be disabled. A maximum of 0 removes the global cap. Plinko uses its own fixed payout tables and honors the server wager limits. Animation, local result sounds, and result volume preferences are saved in `config/projecte_gambling-client.toml`.

Use `/projecte_gambling set maxlimit <amount>` or `/projecte_gambling set minlimit <amount>` to update and save the world's limits in-game. The commands require cheats in single-player or permission level 2 on a dedicated server.

## Building

See the [build instructions](README.md#for-developers) for Forge. The `gamblingMathTest` task checks RTP, rounding, large wagers, and the 1% Upgrader boundary.

Use `gradlew.bat runClient` to launch the Forge development client. Keep the ProjectE JAR in `libs/` so ForgeGradle can remap it. After updating from an older checkout, run `gradlew.bat clean genIntellijRuns` and reload the Gradle project in IntelliJ so it picks up the current mod sources. The `run/` directory holds development saves and settings. To test with separate data, set `-PgamblingClientRunDir=<path>`.
