# Slots · Project Gambling 1.0.4

Slots uses the ProjectE EMC balance. Open the Gambling menu from a transmutation table or tablet and choose Slots. Select a wager and click Spin or the reel board. The adjacent lightning button switches from Normal (1 second) to Instant (0.5 seconds). The server requires at least 100 EMC and also applies the world's configured wager limits. Bonus Buy requires a base wager of at least 10,000 EMC and charges the advertised price.

## Symbols and returns

Weights are per 10,000 draws before rejecting a symbol that would exceed the per-board Scatter or per-paid-round Totem limit. A draw occurs only in a position that needs a replacement. Payout columns give multiples of the base wager.

| Symbol | Base | Second Chance | Bonus | Super Bonus | Vertical 5 | Other lines 6 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Copper ingot | 4078 | 4086 | 4156 | 4107 | 1.72× | 3.20× |
| Iron ingot | 2672 | 2672 | 2620 | 2620 | 3.00× | 5.58× |
| Gold ingot | 1450 | 1450 | 1450 | 1450 | 5.72× | 10.55× |
| Diamond | 850 | 850 | 850 | 850 | 10.48× | 19.05× |
| Emerald | 500 | 500 | 500 | 500 | 18.36× | 34.02× |
| Netherite ingot | 220 | 220 | 220 | 220 | 58.50× | 108.85× |
| Golden apple | 100 | 100 | 100 | 100 | 183.68× | 326.54× |
| Enchanted golden apple | 30 | 30 | 30 | 30 | 625.88× | 1,156.50× |
| Totem | 8 | 0 | 0 | 0 | — | — |
| Nether Star | 8 | 8 | 30 | 4 | — | — |
| Heart of the Sea | 1 | 1 | 4 | 14 | — | — |
| Regular Wild | 80 | 80 | 24 | 89 | substitutes | substitutes |
| Green Sticky Wild (2×) | 0 | 0 | 0 | 4 | substitutes | substitutes |
| Purple Sticky Wild (5×) | 0 | 0 | 0 | 1 | substitutes | substitutes |
| Gold Sticky Wild (10×) | 0 | 0 | 0 | 1 | substitutes | substitutes |
| Multiplier | 3 | 3 | 16 | 10 | — | — |

The five coin denominations 2×, 5×, 10×, 25× and 50× have conditional probabilities 88%, 9.8%, 2%, 0.1% and 0.1%. In Normal and Second Chance, coins multiply the payout of the current winning cascade and the product starts again at 1×. In Bonus, coins add for one winning cascade. The first 5× coin gives 5×, and another 2× makes 7×. A losing grid in these modes leaves coins unused. Super Bonus starts at 1× and collects coins even on losing grids. Its running product is saved with the round and capped at 100×. All activated coins leave the grid.

A Wild substitutes for paying symbols. In Bonus and Super Bonus it stays pinned until the feature ends, including retriggers and an upgrade to Super Bonus. An all-Wild line pays at the enchanted golden apple rate at most once per spin. A colored Sticky Wild appears only in Super Bonus. It multiplies the running product once when included in any paying line and becomes a regular pinned Wild at the same position. Several winning lines through the same cell share one activation.

The 51 lines are listed below. Digits are row indices 0–4 from top to bottom, with one digit per reel. Mirroring means replacing each digit r with 4 − r. All lines are previewable by category in Paytable, including a demonstration with Wild and a payout example at 1,000 EMC.

| Family | Lines |
| --- | --- |
| 5 horizontal | 000000, 111111, 222222, 333333, 444444 |
| 6 vertical | All five rows of each reel |
| 12 diagonal | 001234, 011234, 012234, 012334, 012344, 011223 and their mirrors |
| 12 V-shaped | 012210, 012321, 123210, 123321, 012343, 343210 and their mirrors |
| 16 zigzag | 010101, 121212, 232323, 343434, 020202, 131313, 123234, 021324 and their mirrors |

All winning lines in a cascade contribute to its payout. Winning cells are removed once. Gravity compacts each segment around its locked cells. A spin has at most 12 paying cascades. The paid round ends at a combined 50,000× payout, calculated from the base wager. Individual cascade payouts round down to whole EMC and purchases round up. The normal server maximum remains below the long arithmetic limit for Slots.

## Bonus rules

The result screen of a purchased bonus can reopen the same original offer at its original wager. A separate confirmation is required before EMC is charged. Retriggers and an upgrade to Super Bonus do not change the original offer.

Three locked stars award 10 Bonus spins. Three locked hearts award 10 Super Bonus spins and take priority if both thresholds are reached together. A Bonus can advance to Super Bonus, retaining payout and remaining spins and adding five spins. The Super Bonus multiplier starts at 1× on this transition. Retriggers add five spins up to 40 total bonus spins in a paid round. Used scatters are consumed. A completed bonus clears the pinned symbols. Max Win ends the entire sequence.

Totems give up to three free Second Chance spins after an ordinary spin. When the same spin enters a bonus, the bonus takes priority. Closing Gambling pauses the remaining spins. Resume them with Spin after returning. An accepted spin has already been resolved on the server and is not rolled again on resume. A wager change or a confirmed Bonus Buy clears old pinned progress. A purchase debits EMC and saves the full starting spin count before the first reel draw. A banner displays the saved count before the client requests that spin. Auto Spin counts paid spins and can stop on bonus entry.

| Offer | Initial spins | Cost × base | Cost at 10,000 EMC |
| --- | ---: | ---: | ---: |
| Bonus I | 10 Bonus | 12.55× | 125,500 |
| Bonus II | 25 Bonus | 41.84× | 418,400 |
| Bonus III | 10 Super Bonus | 56.39× | 563,900 |

## Simulation

`SlotsSimulation` calls the same `SlotsRules.spin` as the Forge server. Normal rounds carry pinned stars and hearts between wagers. Purchases start with a fresh board. All runs include cascades, free spins and Max Win. Approximate 95% intervals come from batch means. All reel weights are fixed by mode and independent of the player's balance, history and recent results.

| Scenario | Paid rounds | Seed | Base EMC | Wagered EMC | Paid EMC | Measured RTP | ± points | Max Win |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Normal | 30,000,000 | 123789 | 100 | 3,000,000,000 | 2,984,193,440 | 99.4731% | 0.5506 | 2 |
| Normal | 30,000,000 | 720351 | 100 | 3,000,000,000 | 2,974,240,419 | 99.1413% | 0.4949 | 1 |
| Normal | 30,000,000 | 774588 | 137 | 4,110,000,000 | 4,064,155,702 | 98.8846% | 0.3426 | 0 |
| **Normal combined** | 90,000,000 | — | — | 10,110,000,000 | 10,022,589,561 | 99.1354% | 0.2601 | 3 |
| Bonus I | 2,000,000 | 825410* | 10,000 | 251,000,000,000 | 248,543,155,700 | 99.0212% | 0.4216 | 1 |
| Bonus I | 6,000,000 | 974211 | 10,000 | 753,000,000,000 | 745,018,438,500 | 98.9400% | 0.1038 | 0 |
| **Bonus I combined** | 8,000,000 | — | 10,000 | 1,004,000,000,000 | 993,561,594,200 | 98.9603% | 0.1310 | 1 |
| Bonus II | 7,000,000 | 520187 | 10,000 | 2,928,800,000,000 | 2,910,115,713,900 | 99.3620% | 0.4506 | 142 |
| Bonus II | 8,000,000 | 681637* | 10,000 | 3,347,200,000,000 | 3,312,708,604,200 | 98.9695% | 0.4732 | 130 |
| Bonus II | 4,000,000 | 825410* | 10,000 | 1,673,600,000,000 | 1,659,461,491,500 | 99.1552% | 0.6329 | 76 |
| Bonus II | 10,000,000 | 974211* | 10,000 | 4,184,000,000,000 | 4,141,207,228,000 | 98.9772% | 0.4151 | 164 |
| **Bonus II combined** | 29,000,000 | — | 10,000 | 12,133,600,000,000 | 12,023,493,037,600 | 99.0925% | 0.2387 | 512 |
| Bonus III | 10,000,000 | 681637 | 10,000 | 5,639,000,000,000 | 5,593,265,415,200 | 99.1890% | 0.5487 | 815 |
| Bonus III | 5,000,000 | 825410* | 10,000 | 2,819,500,000,000 | 2,791,112,901,700 | 98.9932% | 0.8202 | 398 |
| Bonus III | 10,000,000 | 974211 | 10,000 | 5,639,000,000,000 | 5,565,967,222,400 | 98.7049% | 0.6288 | 759 |
| **Bonus III combined** | 25,000,000 | — | 10,000 | 14,097,500,000,000 | 13,950,345,539,300 | 98.9562% | 0.3719 | 1,972 |

Rows marked * reuse the calibration payouts at the final purchase price. Repricing changes the amount spent and the RTP denominator. Because the reel generator never reads the purchase price, the recorded payouts are valid for either price. All other rows used the final price directly. Combined intervals weight the independent runs by spend. The Normal calibration with the previous symbol weights measured 100.9070% over 18 million rounds, before 22 of 10,000 copper draw tickets were moved to iron in Normal and Second Chance. Purchased-round prices target the mean payout divided by 99%.

Reproduce the 7-million-round final-price Bonus II run with `gradlew.bat -PisolatedRelease slotsSimulation --args="7000000 520187 10000 2"`.

### Distribution and multiplier activations

Payout multiples below use the base wager. Max Win observations are sample frequencies.

| Scenario | 0× | Above 0× to below 25× | 25× to below 500× | 500× to below 50,000× | Exactly 50,000× | Observed Max Win rate |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Normal | 72,880,053 | 16,948,254 | 171,491 | 199 | 3 | 0.0000033% |
| Bonus I | 655,244 | 6,433,292 | 911,341 | 122 | 1 | 0.0000125% |
| Bonus II | 54,670 | 9,933,573 | 18,981,707 | 29,538 | 512 | 0.0017655% |
| Bonus III | 1,072,806 | 15,103,914 | 8,583,354 | 237,954 | 1,972 | 0.0078880% |

A separate 5,000,000-round trace (seed 150732, stake 100 EMC) verified each activation and payout on the actual generated cascades. Uplift compares each cascade with its unboosted payout under the same remaining round budget.

| Spin mode | Spins | Payout EMC | Added EMC from boosts | Added RTP points | Colored Wild activations (2× / 5× / 10×) |
| --- | ---: | ---: | ---: | ---: | --- |
| Normal | 5,000,000 | 430,545,424 | 4,560,353 | 0.912 | — |
| Second Chance | 119,344 | 10,429,951 | 121,559 | 0.024 | — |
| Bonus | 417,281 | 50,187,859 | 2,723,217 | 0.545 | — |
| Super Bonus | 8,359 | 3,290,217 | 1,606,083 | 0.321 | 73 / 12 / 20 |

The same trace at a 10,000 EMC base stake, with one million purchases per offer, measured RTP of 99.2559%, 99.0045% and 99.1719% respectively. The Super Bonus purchase run recorded 76,530 green, 19,111 purple and 19,078 gold Wild activations. Its token and Wild boosts contributed 56.34 points of observed-path RTP, including steps after the original activation. The 100× persistent limit bounded those boosts in all cases. The final round remained capped at 50,000× from the base wager.

## Persistence and checks

The server binds the balance, history, cumulative statistics and the Slots journal to the same player save and applies changes on the server thread. Each accepted action rotates the existing request token and each saved Slots action advances the spin number for a server-generated round UUID. A terminal journal cannot be resumed, and the result dialog acknowledges display only. The history limit is 100 per game and 600 overall. Slots keeps the paid spin cost as the wager for net totals. The normal autosave interval still applies, so this is not a synchronous disk transaction or a guarantee against rollback from a process crash.

Forge network protocol 19 transfers the new board symbols and purchase confirmation. Use the same build on client and server. An ongoing Super Bonus from an earlier build carries forward its effective saved multiplier, up to 100×, and keeps its calculated payout. The board distinguishes unused colored Wilds from spent Wilds, so both survive a restart in their correct form.

Automated tests cover holding a Bonus Wild through a retrigger, activation on intersecting paylines, saved state before and after activation, the initial spin count for all three purchase offers, repeat purchases, server balance settlement and the 50,000× cap. Card grid checks cover spacing and hitboxes at compact and expanded sizes. The GUI animations have yet to be verified in a running Minecraft client.

## Overview and Best Wins

Overview counts completed paid sessions: a bonus purchase is one paid round,
and its first reel spin is already free. Total spins include the paid reel
spin (where applicable) and every free spin. Free spins include Second Chance,
Bonus and Super Bonus. Cascades count paying steps, including the initial
paying grid. Bonus and Super Bonus count entries, including purchased entries
and upgrades where applicable. Second Chance counts completed rounds with a
totem grant, including rounds where a bonus took priority. Max Wins count
rounds that reached the 50,000× cap. Best multiplier uses the base wager,
while turnover includes the full cost of Bonus Buy. Personal RTP is completed
Slots payouts divided by actual settled spend, including purchases.

Best Wins stores two independent lists of up to 20 profitable completed
rounds in each player's saved data. The multiplier compares exact payout/base
wager ratios, then payout. The payout list compares payout, then the exact
multiplier. Ties use earliest completion, then the round UUID. Free spins
contribute to their original round. The lists only include results recorded
after the update. Older history entries store participation cost and a
rounded multiplier, but do not reliably contain the base wager or round type
for every record.

The wager displayed for pinned stars and hearts comes from the current saved
Slots journal. Editing the input is a draft. Spin or Enter attempts a paid
round and opens confirmation when needed. Cancel restores the journal wager
for a stake reset and does not send a request. Bonus Buy confirms the cost
and any loss of pinned symbols together.