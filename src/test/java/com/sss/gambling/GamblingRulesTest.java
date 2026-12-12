package com.sss.gambling;

import java.math.BigInteger;
import java.util.Random;

public final class GamblingRulesTest {
    private static final int RTP = 9500;
    private static final int ROUNDS = 500_000;
    private static final long WAGER = 100_000;
    private static final long LARGE_LEGACY_MINES_PAYOUT = 5_200_300_000_000_000_000L;

    public static void main(String[] args) {
        PlinkoTest.verify();
        if (args.length != 0 && args[0].equals("--plinko")) {
            checkReleaseCompatibility();
            return;
        }
        checkDevelopmentUpdate();
        if (args.length != 0 && args[0].equals("--development-update")) {
            GamblingPaletteTest.verify();
            checkReleaseCompatibility();
            return;
        }
        checkAdaptiveInterface();
        checkFullscreenDetails();
        checkRandomMineTile();
        checkCases();
        GamblingPaletteTest.verify();
        checkReleaseCompatibility();
        checkVisualResults();
        checkCrashPlayback();
        checkExtendedCrash();
        checkAutoAndFormatting();
        checkMineAutoOpen();
        for (int choice = 0; choice < GamblingRules.ROULETTE_CHOICES; choice++) {
            long sum = 0;
            for (int value = 0; value < 37; value++) {
                if (GamblingRules.rouletteWins(value, choice)) {
                    sum += GamblingRules.roulettePayout(WAGER, RTP, choice);
                }
            }
            assertRtp("Roulette " + choice, sum, 37, 0.00001);
        }
        for (int pocket = 1; pocket <= 36; pocket++) {
            for (int choice = 3; choice < GamblingRules.ROULETTE_CHOICES; choice++) {
                check(GamblingRules.rouletteWins(pocket, choice) == (choice == 3 + (pocket - 1) / 12),
                        "Dozen boundaries for pocket " + pocket);
                check(!GamblingRules.rouletteWins(0, choice), "Zero never wins a dozen bet");
            }
        }

        Random rng = new Random(20261128L);
        for (int at : new int[]{100, 150, 200, 350, 500}) {
            long sum = 0;
            for (int round = 0; round < ROUNDS; round++) {
                if (GamblingRules.crashPoint(rng.nextDouble(), RTP, 500) >= at) {
                    sum += GamblingRules.multiply(WAGER, at, 100);
                }
            }
            assertRtp("Crash " + at / 100.0 + "x", sum, ROUNDS, 0.008);
        }

        for (long target : new long[]{150_000, 300_000, 500_000}) {
            long sum = 0;
            for (int round = 0; round < ROUNDS; round++) {
                if (rng.nextDouble() < GamblingRules.upgradeChance(WAGER, target, RTP)) sum += target;
            }
            assertRtp("Upgrader " + target, sum, ROUNDS, 0.008);
        }

        check(GamblingRules.roulettePayout(1, RTP, 0) == 1, "Rounding must be down");
        check(GamblingRules.crashPoint(0, RTP, 500) == 500, "Crash cap");
        check(GamblingRules.crashAt(0) == 100 && GamblingRules.crashAt(7500) == 200
                && GamblingRules.crashAt(15000) == 400
                && GamblingRules.crashAt(1_000_000) == GamblingRules.CRASH_MAX_MULTIPLIER, "Crash clock");
        check(GamblingRules.upgradeGrade(0.0499) == 0 && GamblingRules.upgradeGrade(0.05) == 1
                && GamblingRules.upgradeGrade(0.35) == 2 && GamblingRules.upgradeGrade(0.65) == 2
                && GamblingRules.upgradeGrade(0.6501) == 3 && GamblingRules.upgradeGrade(0.85) == 3
                && GamblingRules.upgradeGrade(0.8501) == 4, "Upgrader chance bands");
        long cap = GamblingRules.upgradePayoutLimit(1000, RTP);
        check(cap == 95_000, "At 95% RTP a 1,000 EMC wager permits a 95,000 EMC payout");
        check(GamblingRules.upgradeChance(1000, cap, RTP) >= 0.01, "Boundary payout permits a 1% chance");
        check(GamblingRules.upgradeChance(1000, cap + 1, RTP) < 0.01, "Next EMC falls below 1%");
        check(GamblingRules.upgradePayoutLimit(101, 9555) == 9650, "Fractional limit rounds down");
        check(GamblingRules.upgradePayoutLimit(1000, 10_000) == 100_000, "100x absolute limit");
        check(GamblingRules.upgradePayoutLimit(1_000_000_000L, RTP) == 95_000_000_000L, "Large wager scales payout");
        check(GamblingRules.parseEmc("1k") == 1000 && GamblingRules.parseEmc("1kk") == 1_000_000
                && GamblingRules.parseEmc("1m") == 1_000_000 && GamblingRules.parseEmc("1.5K") == 1500
                && GamblingRules.parseEmc("2,5b") == 2_500_000_000L && GamblingRules.parseEmc("1t") == 1_000_000_000_000L,
                "EMC abbreviations");
        check(GamblingRules.parseEmc("1.001") == 0 && GamblingRules.parseEmc("5km") == 5_000_000_000L
                && GamblingRules.parseEmc("1KKK") == GamblingRules.parseEmc("1б")
                && GamblingRules.parseEmc("1,25мК") == 1_250_000_000L
                && GamblingRules.parseEmc("1MM") == GamblingRules.parseEmc("1Т")
                && GamblingRules.parseEmc("9223372036854775807") == Long.MAX_VALUE
                && GamblingRules.parseEmc("9223372036854775808") == 0
                && GamblingRules.parseEmc("9999999999999t") == 0, "Invalid or oversized input");
        check(GamblingRules.multiply(GamblingRules.MAX_AMOUNT, 10_000, 100) == 100_000_000_000_000L,
                "Large wager multiplication");
        check(GamblingRules.minesPayout(1000, 24, 1, RTP) == 23_750, "Single safe tile payout");
        check(GamblingRules.minesPayout(1000, 1, 1, RTP) == 989, "First tile payout rounds down");
        check(GamblingRules.minesPayout(1000, 5, 2, RTP) == 1500, "Two safe tile payout");
        check(GamblingRules.minesPayout(25_600, 13, 4, RTP) == 621_511
                && GamblingRules.minesPayout(25_600, 13, 5, RTP) == 1_547_586
                && GamblingRules.minesPayout(25_600, 13, 6, RTP) == 2_318_692,
                "Payout grows more slowly after 50x");
        for (int mines = 1; mines < 25; mines++) {
            int mask = GamblingRules.minesMask(rng, mines);
            check(Integer.bitCount(mask) == mines && mask >>> 25 == 0, "Mine arrangement");
            double survival = 1;
            long previousPayout = 0;
            for (int picks = 1; picks <= 25 - mines; picks++) {
                survival *= (double) (26 - mines - picks) / (26 - picks);
                long payout = GamblingRules.minesPayout(WAGER, mines, picks, RTP);
                check(payout > previousPayout, "Every safe tile raises the payout");
                previousPayout = payout;
                double observed = payout * survival / WAGER;
                check(observed <= 0.95 + 1e-12, "Minesweeper payout stays within the configured RTP");
                if (0.95 / survival <= GamblingRules.MINES_SLOWDOWN_START) {
                    check(Math.abs(observed - 0.95) <= 0.00001, "Minesweeper RTP before the slowdown");
                }
                long maxStakePayout = GamblingRules.minesPayout(
                        GamblingRules.MAX_AMOUNT, mines, picks, GamblingRules.SCALE);
                check(maxStakePayout < 300 * GamblingRules.MAX_AMOUNT, "Mines payout stays below 300x at 100% RTP");
            }
        }
    }

    private static void checkAdaptiveInterface() {
        for (int[] viewport : new int[][]{{2048, 1128}, {1024, 564}, {682, 376}, {512, 282}, {409, 225}, {320, 240}, {260, 185}, {1280, 360}, {360, 860}}) {
            int w = viewport[0], h = viewport[1];
            var standard = GamblingLayout.target(w, h, false);
            var expanded = GamblingLayout.target(w, h, true);
            check(standard.width() == Math.min(600, w - 12) && standard.height() == Math.min(340, h - 12),
                    "Preserve the standard window");
            check(expanded.width() >= standard.width() && expanded.height() >= standard.height(),
                    "Expanded window never shrinks the standard layout");
            check(expanded.x() >= 6 && expanded.y() >= 6 && expanded.x() + expanded.width() <= w - 6
                    && expanded.y() + expanded.height() <= h - 6, "Window fits the visible GUI");
            check(expanded.sidebar() <= 119 && expanded.controls() <= 171, "Central panel receives most of the extra width");
        }
        var normal = GamblingLayout.target(1024, 564, false);
        var full = GamblingLayout.target(1024, 564, true);
        check(full.width() == 881 && full.height() == 519, "86% / 92% sizing in GUI coordinates");
        var motion = GamblingLayout.Transition.begin(normal, full, 100, false);
        check(motion.at(1024, 564, 150).equals(normal), "Preparation precedes movement");
        var mid = motion.at(1024, 564, 250);
        check(mid.width() > normal.width() && mid.width() < full.width(), "Window expands by relayout");
        var reverse = GamblingLayout.Transition.begin(mid, normal, 250, true);
        check(reverse.at(1024, 564, 250).equals(mid) && reverse.at(1024, 564, 550).equals(normal),
                "Rapid reversal starts from the actual window size");
        check(motion.at(1024, 564, 450).equals(full), "Window reaches the target at 350 ms");

        java.util.function.ToIntFunction<String> measure = text -> text.length() * 6;
        int previous = 0;
        for (String amount : new String[]{"0", "100", "37000", "37870886", "999000000000", "12000000000000"}) {
            var value = new BigInteger(amount);
            var frame = new BalanceDisplay().frame(value, value, false, measure, 590, 220, 0);
            check(frame.right() == 590 && frame.number().equals(EmcFormatter.exact(value)), "Full numbers stay numeric");
            int width = Math.round(frame.right() - frame.left());
            check(width > previous && width == measure.applyAsInt(frame.number()) + BalanceDisplay.PAD * 2,
                    "Equal padding around the exact number");
            previous = width;
        }
        var model = new BalanceDisplay();
        var low = BigInteger.valueOf(100);
        var high = BigInteger.valueOf(37_870_886);
        var first = model.frame(low, low, false, measure, 590, 190, 0);
        check(first.left() == model.frame(high, high, false, measure, 590, 190, 25).left(),
                "Wider value starts from the previous width");
        var growth = model.frame(high, high, false, measure, 590, 190, 125);
        check(growth.left() < first.left() && growth.number().equals("100"),
                "No long number appears before it fits");
        var reversed = model.frame(low, low, false, measure, 590, 190, 125);
        check(reversed.left() == growth.left(), "Balance reverses without jumping");
        check(model.frame(low, low, false, measure, 590, 190, 325).left() == first.left(), "Balance settles in 200 ms");

        var maximum = BigInteger.TEN.pow(GamblingNetwork.EMC_DECIMAL_LENGTH).subtract(BigInteger.ONE);
        var compact = new BalanceDisplay().frame(maximum, maximum, true, measure, 220, 90, 0);
        check(compact.number().equals("9,99e32766") && compact.right() - compact.left() <= 90,
                "The largest network balance fits without scaling the font");
        System.out.println("Verified adaptive window geometry, transitions and dynamic EMC balance at network limits.");
    }

    private static void checkFullscreenDetails() {
        for (int height : new int[]{38, 72, 105, 146}) {
            int title = height < 48 ? 12 : 18, line = height - (height < 48 ? 11 : 22);
            for (int width : new int[]{6, 12}) {
                var number = GamblingVisualLayout.rouletteNumber(title, line, 8, 3.6f, width, 64);
                check(Math.abs(number.top() - title - (line - number.top() - 8 * number.scale())) < .001,
                        "Result glyph height is balanced on both sides");
            }
        }
        check(GamblingVisualLayout.mineGlyphScale(80, 76, 5, 8, 0)
                > 2 * GamblingVisualLayout.mineGlyphScale(30, 26, 5, 8, 0), "Mine glyph grows with the face");
        check(GamblingVisualLayout.caseIconSize(80, 95, 16) > GamblingVisualLayout.caseIconSize(42, 60, 16),
                "Cases item grows with its container");
        check(GamblingVisualLayout.caseIconSize(30, 24, 15) <= 5, "Case item never crosses its caption");
        for (double pixelScale : new double[]{1, 2, 4, 8, 16}) {
            double feather = GamblingVisualLayout.dialFeather(pixelScale);
            check(feather > 0 && feather * pixelScale <= 1.051, "Dial edge feather stays near one physical pixel");
        }
        check(GamblingVisualLayout.dialSegments(850) > GamblingVisualLayout.dialSegments(60)
                && GamblingVisualLayout.dialSegments(12_000) <= 384, "Dial subdivision grows within its budget");
    }

    private static void checkRandomMineTile() {
        int all = (1 << GamblingRules.MINE_CELLS) - 1;
        int closed = (1 << 2) | (1 << 11) | (1 << 24);
        int[] picked = new int[GamblingRules.MINE_CELLS];
        var random = new Random(2801);
        for (int i = 0; i < 30_000; i++) {
            int choice = MineTileChoice.choose(all & ~closed, random);
            check((closed & (1 << choice)) != 0, "Only closed cells can be selected");
            picked[choice]++;
        }
        for (int tile : new int[]{2, 11, 24})
            check(Math.abs(picked[tile] - 10_000) < 280, "Random selection is uniform across closed cells");
        check(MineTileChoice.choose(all, random) == -1, "The empty set cannot be opened");
        check(MineTileChoice.choose(all & ~(1 << 24), random) == 24, "The only closed tile is always selected");
        check(MineTileChoice.choose(all & ~(1 << 11), random) == 11, "Selection has no input for hidden mines");

        var id = java.util.UUID.randomUUID();
        var stale = java.util.UUID.randomUUID();
        var board = new GamblingNetwork.MineBoard(3, all & ~closed, -1, 0, WAGER, 0, true, id);
        check(MineTileChoice.matchesRound(id, id, id, board), "Request belongs to the active paid round");
        check(!MineTileChoice.matchesRound(stale, id, id, board) && !MineTileChoice.matchesRound(id, id, stale, board)
                && !MineTileChoice.matchesRound(id, null, id, board)
                && !MineTileChoice.matchesRound(id, id, id, GamblingNetwork.MineBoard.EMPTY),
                "Wrong, unpaid and ended rounds are rejected");

        var buffer = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            var token = java.util.UUID.randomUUID();
            var randomRequest = new GamblingNetwork.Request(GamblingNetwork.MINE_RANDOM, 7, token, 0, 0, 0, id);
            var manual = new GamblingNetwork.Request(GamblingNetwork.MINE_REVEAL, 7, token, 0, 0, 24);
            randomRequest.write(buffer);
            manual.write(buffer);
            check(randomRequest.equals(GamblingNetwork.Request.read(buffer)) && manual.equals(GamblingNetwork.Request.read(buffer))
                    && !buffer.isReadable(), "Random and manual requests retain their distinct payloads");
        } finally { buffer.release(); }
        System.out.println("Verified uniform Mines selection, active paid round guards and the random request codec");
    }

    private static void checkReleaseCompatibility() {
        var player = new net.minecraft.nbt.CompoundTag();
        var legacy = new net.minecraft.nbt.CompoundTag();
        var pending = new net.minecraft.nbt.CompoundTag();
        var id = java.util.UUID.randomUUID();
        pending.putUUID("id", id);
        pending.putLong("wager", WAGER);
        legacy.put("pending", pending);
        legacy.putLong("played", 8);
        player.put(LegacyMigration.OLD_ID, legacy);
        var migrated = GamblingServer.migratePlayerData(player);
        check(migrated.getLong("played") == 8 && !player.contains(LegacyMigration.OLD_ID), "Legacy player data moves once");
        check(GamblingServer.consumePending(migrated, java.util.UUID.randomUUID(), WAGER) == 0
                && GamblingServer.consumePending(migrated, id, WAGER + 1) == 0, "Wrong round or stake cannot consume pending wager");
        check(GamblingServer.consumePending(migrated, id, WAGER) == WAGER
                && GamblingServer.consumePending(GamblingServer.migratePlayerData(player), id, WAGER) == 0,
                "Pending wager can be settled or recovered only once");
        var other = new net.minecraft.nbt.CompoundTag();
        check(GamblingServer.migratePlayerData(other).getLong("played") == 0, "Player ledgers stay separate");

        String huge = "1" + "0".repeat(4096);
        var limits = new GamblingNetwork.Limits(RTP, 100, GamblingRules.MAX_AMOUNT, 5000, 15);
        var total = new GamblingNetwork.Totals(huge, huge, "0", 12, 6, 6, false);
        var result = new GamblingNetwork.Result(id, GamblingNetwork.MINES, GamblingRules.MAX_AMOUNT,
                LARGE_LEGACY_MINES_PAYOUT, 12);
        var minesLoss = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.MINES, 1000, 0, 4, 15_000);
        check(minesLoss.minesMultiplier() == 15 && minesLoss.outcome() < 0 && minesLoss.payout() == 0,
                "Mines history keeps the reached multiplier and the actual loss");
        check(new GamblingNetwork.Result(id, GamblingNetwork.MINES, 1000, 0, 0).minesMultiplier() == 1
                && Double.isNaN(new GamblingNetwork.Result(id, GamblingNetwork.MINES, 1000, 0, 4).minesMultiplier())
                && result.minesMultiplier() == 5_200_300,
                "Legacy Mines history only displays a multiplier when it can be recovered");
        var board = new GamblingNetwork.MineBoard(13, (1 << 11) - 1, -1, 0,
                GamblingRules.MAX_AMOUNT, LARGE_LEGACY_MINES_PAYOUT, true, id);
        var caseDrop = new CasesRules.Outcome(CasesRules.Difficulty.HARD, 6, 10_000);
        var caseResult = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.CASES, WAGER,
                caseDrop.payout(WAGER), caseDrop.encode(), GamblingNetwork.Result.UNKNOWN_MINES_PAYOUT, 1_800_000_000_000L);
        var caseStats = checkCasesStatistics(caseResult);
        var oldCrash = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.CRASH, 50_000, 55_000, 110);
        var settledCrash = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.CRASH,
                50_000, 49_999_500, 99_999, GamblingNetwork.Result.UNKNOWN_MINES_PAYOUT, 1_800_000_000_000L,
                GamblingRules.CRASH_MAX_MULTIPLIER);
        var ticket = LotteryState.newTicket(id, java.util.UUID.randomUUID(), LotteryRules.Type.TREASURE, 1000, new java.util.Random(8));
        long[] scratchRows = new long[LotteryScratch.SIZE];
        scratchRows[32] = 1L << 32;
        check(LotteryState.scratch(ticket, 2, new LotteryScratch(scratchRows)), "Partial scratch reserves one cell");
        var lotteryPacket = new net.minecraft.nbt.CompoundTag();
        lotteryPacket.put("active", LotteryState.publicTicket(ticket));
        var state = new GamblingNetwork.State(4, id, huge, limits, -1, 0, 0, "result", 12, 6, "0",
                huge, huge, false, java.util.List.of(result, minesLoss, caseResult, oldCrash, settledCrash), board,
                java.util.Collections.nCopies(GamblingNetwork.PLINKO + 1, total), caseStats, false, new net.minecraft.nbt.CompoundTag(), lotteryPacket);
        var buffer = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            state.write(buffer);
            check(state.equals(GamblingNetwork.State.read(buffer)) && !buffer.isReadable(),
                    "Exact EMC, Mines payouts and masked Lottery snapshots survive the packet codec");
        } finally {
            buffer.release();
        }
        System.out.println("Verified player-data migration, one-time settlement, ledger isolation and 4097-digit EMC packet");
    }

    private static void checkCrashPlayback() {
        long start = 10_000;
        var playback = CrashPlayback.begin(start, 110, 372);
        long middle = start + 1_000;
        check(playback.multiplier(start) == 110 && playback.playing(start), "Playback must start at the displayed value");
        int expected = GamblingRules.crashAt((long) GamblingRules.crashTimeAt(110) + 3_000);
        check(Math.abs(playback.multiplier(middle) - expected) < 1.1, "Playback follows the existing Crash curve at 3×");
        long end = start + (long) Math.ceil(playback.duration());
        check(playback.playing(end - 1) && !playback.playing(end) && playback.multiplier(end) == 372,
                "Playback ends at the exact settled point and releases the client lock");
        var cap = CrashPlayback.begin(start, 500, 500);
        check(!cap.playing(start) && cap.multiplier(start) == 500, "Cashout at the cap needs no extra playback delay");
        var delayed = CrashPlayback.begin(start, 450, 372);
        check(!delayed.playing(start) && delayed.multiplier(start) == 372, "A delayed confirmation must not overshoot the final point");
        var high = CrashPlayback.begin(start, 5_000, GamblingRules.CRASH_MAX_MULTIPLIER);
        check(high.multiplier(start + 3000) > 5_000
                        && high.multiplier(start + (long) Math.ceil(high.duration())) == GamblingRules.CRASH_MAX_MULTIPLIER,
                "Extended playback must pass the former limit and stop at 1,000x");
    }

    private static void checkExtendedCrash() {
        int cap = GamblingRules.CRASH_MAX_MULTIPLIER;
        int[] targets = {200, 1_000, 5_001, 10_001, 20_001, 30_000, 50_001, 80_000, 99_999, cap};
        int[] reached = new int[targets.length];
        int rounds = 5_000_000;
        var rng = new Random(20261204L);
        for (int i = 0; i < rounds; i++) {
            int point = GamblingRules.crashPoint(rng.nextDouble(), RTP, cap);
            check(point <= cap, "Crash point exceeds cap");
            for (int j = 0; j < targets.length && point >= targets[j]; j++) reached[j]++;
        }
        for (int i = 0; i < targets.length; i++) {
            int target = targets[i];
            double theoretical = (double) RTP / GamblingRules.SCALE * 100 / target;
            double observed = reached[i] / (double) rounds;
            double sigma = Math.sqrt(theoretical * (1 - theoretical) / rounds);
            check(Math.abs(observed - theoretical) < 6 * sigma, "Extended Crash distribution at " + target);
            System.out.printf(java.util.Locale.ROOT, "Crash %7.2fx: observed %.4f%% expected %.4f%% (%d of %d)%n",
                    target / 100.0, observed * 100, theoretical * 100, reached[i], rounds);
        }
        check(GamblingRules.crashPoint(0.95 / 125.5075, RTP, cap) == 12_550,
                "Crash rounds down to the hundredth");
        long highestTick = (long) Math.ceil(GamblingRules.crashTimeAt(cap));
        check(GamblingRules.crashAt(highestTick - 1) < cap && GamblingRules.crashAt(highestTick) == cap,
                "Server clock first reaches cap at the correct tick");
        for (int target : new int[]{5_000, 10_000, 20_000, 50_000, cap}) {
            check(GamblingRules.validAutoTarget(target) && GamblingRules.crashAutoReached(target, target, target)
                    && !GamblingRules.crashAutoReached(target - 1, target, target)
                    && !GamblingRules.crashAutoReached(target, target - 1, target), "Auto Cashout boundary " + target);
        }
        check(GamblingRules.parseCrashAutoTarget("125.50") == 12_550
                        && GamblingRules.parseCrashAutoTarget("250,75") == 25_075
                        && GamblingRules.parseCrashAutoTarget("999.99") == 99_999
                        && GamblingRules.parseCrashAutoTarget("1000.00") == cap
                        && GamblingRules.parseCrashAutoTarget("1000.01") == -1, "Decimal Auto Cashout targets");
        long wager = GamblingRules.MAX_AMOUNT;
        long largest = GamblingRules.multiply(wager, cap, 100);
        check(largest == 1_000_000_000_000_000L, "Largest Crash payout fits in a long");
        var maxSync = java.math.BigInteger.TEN.pow(GamblingNetwork.EMC_DECIMAL_LENGTH).subtract(java.math.BigInteger.ONE);
        var limitBeforeBet = maxSync.subtract(java.math.BigInteger.valueOf(largest - wager));
        check(GamblingServer.canFitCrashPayout(limitBeforeBet, wager)
                        && !GamblingServer.canFitCrashPayout(limitBeforeBet.add(java.math.BigInteger.ONE), wager),
                "Worst-case Crash balance stays within the EMC packet boundary");
    }

    private static CasesStatistics checkCasesStatistics(GamblingNetwork.Result result) {
        var games = new net.minecraft.nbt.CompoundTag();
        var total = new net.minecraft.nbt.CompoundTag();
        total.putLong("rounds", 80);
        games.put(Integer.toString(GamblingNetwork.CASES), total);
        var entry = new net.minecraft.nbt.CompoundTag();
        entry.putUUID("id", result.id());
        entry.putInt("game", result.game());
        entry.putInt("detail", result.detail());
        entry.putLong("wager", result.wager());
        entry.putLong("payout", result.payout());
        var unknown = entry.copy();
        unknown.putUUID("id", java.util.UUID.randomUUID());
        unknown.remove("detail");
        var history = new net.minecraft.nbt.ListTag();
        history.add(entry);
        history.add(entry.copy());
        history.add(unknown);
        var stats = CasesStatistics.load(games, history);
        var migrated = CasesStatistics.snapshot(stats);
        check(migrated.rounds() == 1 && migrated.partial() && migrated.drops().get(6) == 1,
                "Cases migration must recover known outcomes once and mark missing details");
        var larger = new CasesRules.Outcome(CasesRules.Difficulty.EASY, CasesRules.SUPREME, 7500);
        long wager = result.payout() * 2;
        long payout = larger.payout(wager);
        CasesStatistics.add(stats, larger.encode(), wager, payout);
        var saved = CasesStatistics.snapshot(CasesStatistics.load(games.copy(), history));
        check(saved.rounds() == 2 && saved.best() == 10_000 && saved.biggestPayout() == payout
                        && saved.difficulties().get(0).paid().longValueExact() == payout
                        && saved.difficulties().get(2).rounds() == 1 && saved.drops().get(CasesRules.SUPREME) == 1
                        && saved.drops().get(CasesRules.DIVINE) == 1,
                "Cases counters must persist independently of the visible history");
        check(GamblingConfig.CasesSpeed.FAST.duration(CasesRules.SPIN_MS) == 2800
                        && GamblingConfig.CasesSpeed.NORMAL.duration(CasesRules.SPIN_MS) == 4000
                        && GamblingConfig.CasesSpeed.VERY_FAST.duration(CasesRules.SPIN_MS) == 1000,
                "Cases spin lengths");
        return saved;
    }

    private static void checkDevelopmentUpdate() {
        check(GamblingConfig.MIN.getDefault() == 100 && GamblingConfig.MAX.getDefault() == 1_000_000_000,
                "Apply the new wager defaults");
        check(GamblingConfig.PROJECTE_UI.getDefault() && !GamblingConfig.PUBLIC_GUI.getDefault()
                && GamblingConfig.gameToggles().stream().allMatch(option -> option.getDefault()),
                "All games and the ProjectE button are enabled, public command is private by default");
        check(GamblingConfig.validWagerLimits(GamblingRules.parseEmc("1,5к"), GamblingRules.parseEmc("1КМ")),
                "Limits accept exact EMC shorthand");
        check(!GamblingConfig.validWagerLimits(GamblingRules.parseEmc("-1"), 100)
                && !GamblingConfig.validWagerLimits(100, 99)
                && !GamblingConfig.validWagerLimits(1, -1), "Reject invalid limits");
        check(GamblingRules.parseNonnegativeEmc("0") == 0
                && GamblingRules.parseNonnegativeEmc("0,001") == -1
                && GamblingRules.parseNonnegativeEmc("9223372036854775808") == -1
                && GamblingRules.parseNonnegativeEmc("1MMM") == 1_000_000_000_000_000_000L
                && GamblingRules.parseNonnegativeEmc("1Т") == 1_000_000_000_000L,
                "Distinguish unlimited, invalid, overflow and exact compounded suffixes");
        check(GamblingConfig.validWagerLimits(100, 0)
                && GamblingConfig.validWagerLimits(100, Long.MAX_VALUE), "Support the whole nonnegative maximum range");
        checkWagerBoundaries();
        var disabled = new GamblingNetwork.Limits(RTP, 100, 10_000_000, 5000, 0);
        for (int action = GamblingNetwork.CRASH; action <= GamblingNetwork.LOTTERY; action++) {
            check(!GamblingServer.allowsRequest(disabled, action), "Reject all new disabled-game rounds");
            var toggled = new GamblingNetwork.Limits(RTP, 100, 10_000_000, 5000, 1 << (action - 1));
            for (int game = GamblingNetwork.CRASH; game <= GamblingNetwork.LOTTERY; game++) {
                check(GamblingServer.allowsRequest(toggled, game) == (game == action), "Toggles are independent");
            }
        }
        check(!GamblingServer.allowsRequest(disabled, GamblingNetwork.SLOTS_QUOTE)
                && !GamblingServer.allowsRequest(disabled, GamblingNetwork.LOTTERY_REBUY),
                "Reject bonus quotes and lottery repeat purchases while disabled");
        for (int action : new int[]{GamblingNetwork.CASH_OUT, GamblingNetwork.MINE_REVEAL, GamblingNetwork.MINE_RANDOM,
                GamblingNetwork.MINE_CASH_OUT, GamblingNetwork.SLOTS_NEXT, GamblingNetwork.SLOTS_ACK,
                GamblingNetwork.LOTTERY_SCRATCH, GamblingNetwork.LOTTERY_AUTO}) {
            check(GamblingServer.allowsRequest(disabled, action), "Existing paid round actions remain available");
        }

        check(SpinAnimation.duration(CasesRules.SPIN_MS, false) == 4000
                && SpinAnimation.duration(CasesRules.SPIN_MS, true) == 2667
                && SpinAnimation.duration(GamblingConfig.ROULETTE_DURATION.getDefault() * 100, true) == 1333
                && SpinAnimation.duration(GamblingConfig.UPGRADE_DURATION.getDefault() * 100, true) == 1333,
                "The visual lightning setting uses the original duration divided by 1.5");
        check(SpinAnimation.progress(-1) == 0 && SpinAnimation.progress(2) == 1, "Exact animation endpoints");
        double last = 0, speed = Double.POSITIVE_INFINITY;
        for (int frame = 1; frame <= 1000; frame++) {
            double progress = SpinAnimation.progress(frame / 1000.0);
            check(progress >= last && progress - last <= speed + 1e-14, "Animation decelerates smoothly");
            speed = progress - last;
            last = progress;
        }
        check(speed < .000001, "Animation settles without a jump");

        for (int width : new int[]{175, 430, 800}) {
            var grid = new GamblingCards.Box(10, 20, width, 105);
            for (int count = 1; count <= 7; count++) {
                var cell = GamblingCards.homeCell(grid, count, 0);
                for (int i = 1; i < count; i++) {
                    var next = GamblingCards.homeCell(grid, count, i);
                    if (next.y() == cell.y()) check(next.x() == cell.x() + cell.w() + 11, "Stable card gap");
                    else check(cell.x() + cell.w() == grid.x() + grid.w() && next.x() == grid.x(),
                            "Both rows occupy the full width");
                    cell = next;
                }
                check(cell.x() + cell.w() == grid.x() + grid.w(), "No reserved empty cells");
            }
        }
        System.out.println("Development update checks passed");
    }

    private static void checkWagerBoundaries() {
        var unlimited = new GamblingNetwork.Limits(RTP, 100, 0, 5000, 127);
        var capped = new GamblingNetwork.Limits(RTP, 100, 1_000_000_000, 5000, 127);
        BigInteger rich = BigInteger.valueOf(Long.MAX_VALUE).multiply(BigInteger.TEN);
        for (int game = GamblingNetwork.CRASH; game <= GamblingNetwork.LOTTERY; game++) {
            int choice = game == GamblingNetwork.MINES ? 3 : 0;
            check(GamblingWagers.maximum(unlimited, game, choice, rich) > GamblingRules.MAX_AMOUNT,
                    "Unlimited wagers can surpass the old artificial ceiling");
            check(GamblingWagers.maximum(capped, game, choice, rich) == 1_000_000_000,
                    "All seven games honor configured maximum");
            check(GamblingWagers.maximum(unlimited, game, choice, BigInteger.valueOf(43_000)) == 43_000,
                    "All seven games honor the available balance");
        }
        long crash = GamblingWagers.maximum(unlimited, GamblingNetwork.CRASH, 0, rich);
        check(crash == Long.MAX_VALUE / 1000 && GamblingRules.multiply(crash, 1000, 1) > 0,
                "Crash maximum fits the complete payout");
        long zero = GamblingWagers.maximum(unlimited, GamblingNetwork.ROULETTE, 2, rich);
        check(GamblingRules.roulettePayout(zero, RTP, 2) > 0, "Roulette zero payout is representable");
        for (int count = 1; count < GamblingRules.MINE_CELLS; count++) {
            long stake = GamblingWagers.maximum(unlimited, GamblingNetwork.MINES, count, rich);
            check(GamblingRules.minesPayout(stake, count, GamblingRules.MINE_CELLS - count, RTP) > 0,
                    "Mines maximum survives all safe picks");
        }
        for (var type : LotteryRules.Type.values()) {
            long stake = GamblingWagers.maximum(unlimited, GamblingNetwork.LOTTERY, type.ordinal(), rich);
            check(LotteryRules.canRepresentPayout(type, stake) && !LotteryRules.canRepresentPayout(type, stake + 1),
                    "Lottery wager maximum respects each ticket");
        }
        check(GamblingWagers.maximum(unlimited, GamblingNetwork.SLOTS, 0, rich) == SlotsRules.MAX_WAGER,
                "Slots preserves the payout arithmetic bound");
        long wager = 1_000_000_000_000_000_000L, target = 2 * wager;
        check(GamblingRules.upgradeChance(wager, target, RTP) > .47
                && GamblingRules.upgradePayoutLimit(wager, RTP) == Long.MAX_VALUE, "Large Upgrader values stay valid");
        BigInteger nearFull = GamblingWagers.MAX_BALANCE.subtract(BigInteger.valueOf(9990));
        check(GamblingWagers.maximum(unlimited, GamblingNetwork.CRASH, 0, nearFull) == 10,
                "ProjectE balance still has room for the maximum profit");
        var data = new net.minecraft.nbt.CompoundTag();
        var pending = new net.minecraft.nbt.CompoundTag();
        var id = java.util.UUID.randomUUID();
        pending.putUUID("id", id);
        pending.putLong("wager", crash);
        data.put("pending", pending);
        check(GamblingServer.consumePending(data, id, crash) == crash && GamblingServer.consumePending(data, id, crash) == 0,
                "A large existing paid stake is consumed once under updated limits");
    }

    private static void checkCases() {
        var random = new Random(20261204);
        int[] profitWeights = {15650, 16036, 16509};
        for (var difficulty : CasesRules.Difficulty.ALL) {
            long expected = 0;
            int profit = 0;
            int[] tickets = new int[CasesRules.ITEM_COUNT], observed = new int[CasesRules.ITEM_COUNT];
            for (int ticket = 0; ticket < CasesRules.WEIGHT_TOTAL; ticket++) tickets[difficulty.pick(ticket)]++;
            for (int i = 0; i < ROUNDS; i++) observed[CasesRules.roll(difficulty.ordinal(), random).item()]++;
            for (int i = 0; i < tickets.length; i++) {
                var drop = difficulty.drops.get(i);
                check(tickets[i] == drop.weight() && tickets[i] > 0, "Cases exact drop weight");
                var outcome = new CasesRules.Outcome(difficulty, i, drop.multiplier());
                check(outcome.equals(CasesRules.Outcome.decode(outcome.encode())), "Cases detail encoding");
                expected += (long) tickets[i] * drop.multiplier();
                if (drop.multiplier() > 100) profit += tickets[i];
                double chance = tickets[i] / (double) CasesRules.WEIGHT_TOTAL;
                double deviation = Math.sqrt(ROUNDS * chance * (1 - chance));
                check(Math.abs(observed[i] - ROUNDS * chance) < 6 * deviation, "Cases simulated distribution");
            }
            int factor = 1 << difficulty.ordinal();
            check(difficulty.drops.get(0).multiplier() == 50 - 25 * difficulty.ordinal()
                    && difficulty.drops.get(CasesRules.DIVINE).multiplier() == 2500 * factor
                    && difficulty.drops.get(CasesRules.SUPREME).multiplier() == 7500 * factor, "Cases payout range");
            check(expected == 98L * CasesRules.WEIGHT_TOTAL && profit == profitWeights[difficulty.ordinal()],
                    "Cases RTP and profit chance");
            System.out.printf("Cases %s: RTP 98.00%%; profit %.3f%%%n",
                    difficulty, profit * 100.0 / CasesRules.WEIGHT_TOTAL);
        }
        check(new CasesRules.Outcome(CasesRules.Difficulty.EASY, 0, 50).payout(101) == 50, "Case payout rounds down");
        check(new CasesRules.Outcome(CasesRules.Difficulty.HARD, CasesRules.SUPREME, 30_000).payout(GamblingRules.MAX_AMOUNT)
                == 300L * GamblingRules.MAX_AMOUNT, "Maximum case payout");
    }

    private static void checkAutoAndFormatting() {
        for (int target : new int[]{120, 150, 200, 500, 1000}) {
            check(GamblingRules.validAutoTarget(target), "Auto preset within cap");
            check(!GamblingRules.crashAutoReached(target - 1, target, target), "Auto must wait for multiplier");
            check(GamblingRules.crashAutoReached(target + 3, target, target), "Crash tie honors reached multiplier");
            check(!GamblingRules.crashAutoReached(target + 3, target - 1, target), "Crash before target loses");
        }
        check(!GamblingRules.validAutoTarget(100) && !GamblingRules.validAutoTarget(GamblingRules.CRASH_MAX_MULTIPLIER + 1)
                && !GamblingRules.validAutoTarget(Long.MAX_VALUE), "Auto targets validated");
        check(GamblingRules.upgradeTarget(100_000, 50, 9500) == 190_000
                && GamblingRules.upgradeTarget(100_000, 30, 9500) == 316_667
                && GamblingRules.upgradeTarget(100_000, 70, 9500) == 135_714, "Chance presets use server RTP");
        check(GamblingRules.upgradeTarget(1, 70, 9500) == 2, "Chance preset respects minimum gain");

        var stats = EmcFormatter.Mode.STATISTICS;
        var balance = EmcFormatter.Mode.BALANCE;
        check(EmcFormatter.format(java.math.BigInteger.valueOf(999_999_999), stats, false).equals("999,999,999"), "Statistics exact threshold");
        check(EmcFormatter.format(java.math.BigInteger.valueOf(605_000_000_000L), stats, false).equals("605 Billion"), "Statistics uses full unit");
        check(EmcFormatter.format(java.math.BigInteger.valueOf(-999_999_000_000L), stats, false).equals("−1 Trillion"), "Rounded units promote");
        check(EmcFormatter.format(java.math.BigInteger.valueOf(54_664_709_973_374L), balance, false)
                .equals("54,664,709,973,374"), "Balance exact threshold");
        check(EmcFormatter.format(java.math.BigInteger.valueOf(1_320_000_000_000_000L), balance, true)
                .equals("1,32 Quadrillion"), "Russian decimal separator");
        check(EmcFormatter.format(java.math.BigInteger.TEN.pow(63), stats, false).equals("1 Vigintillion")
                && !EmcFormatter.format(java.math.BigInteger.TEN.pow(66), stats, false).matches(".*[a-zA-Z].*"),
                "Beyond named range stays exact");
    }

    private static void checkMineAutoOpen() {
        var auto = new MineAutoOpen();
        var random = new java.util.Random(42);
        int remaining = (1 << 4) | (1 << 12);
        int revealed = ((1 << GamblingRules.MINE_CELLS) - 1) & ~remaining;
        check(auto.next(revealed, 1000, random) < 0, "Switch does not start a sequence");
        auto.start(10, 2, 500, 1000);
        int first = auto.next(revealed, 1000, random);
        check((remaining & (1 << first)) != 0, "Auto-open only chooses closed cells");
        check(auto.next(revealed, 1800, random) < 0, "No requests before server confirmation");
        revealed |= 1 << first;
        auto.confirm(true, revealed, false, 1800);
        check(auto.next(revealed, 2299, random) < 0, "Next tile waits for the prior animation");
        int next = auto.next(revealed, 2300, random);
        check(next >= 0 && next != first, "Next reveal chooses another closed tile");
        auto.confirm(false, revealed, false, 2400);
        check(!auto.active() && auto.next(revealed, 3000, random) < 0, "End of round stops auto-open");
        auto.start(3, 3, 1000, 4000);
        check(auto.next(0, 4000, random) >= 0, "Second sequence starts explicitly");
        auto.stop();
        auto.confirm(true, (1 << GamblingRules.MINE_CELLS) - 1, false, 4100);
        check(!auto.active() && auto.next(0, 6000, random) < 0, "Late confirmation cannot restart a cancelled sequence");
        for (int interval : new int[]{500, 750, 1000}) {
            auto.start(2, 25, interval, 7000);
            int tile = auto.next(0, 7000, random);
            auto.confirm(true, 1 << tile, false, 7000);
            check(auto.next(1 << tile, 7000 + interval - 1, random) < 0, "Selected interval respected");
            check(auto.next(1 << tile, 7000 + interval, random) >= 0, "Next reveal becomes eligible");
            auto.stop();
        }
    }

    private static void checkVisualResults() {
        var seen = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.UPGRADER, 1000, 0, 250_002);
        var next = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.UPGRADER, 1000, 3800, 250_002);
        var later = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.ROULETTE, 1000, 0, 7);
        var disclosure = new RoundReveal();
        disclosure.sync(java.util.List.of(seen));
        check(!disclosure.stage(seen, 200), "Existing history does not replay");
        check(disclosure.stage(next, 500), "New server result stages");
        check(!disclosure.stage(next, 450) && disclosure.reveal(499, true) == null, "Result remains hidden until its deadline");
        check(disclosure.reveal(500, true) == next && disclosure.reveal(501, true) == null, "Result reveals exactly once");
        check(!disclosure.stage(next, 600) && !disclosure.stage(seen, 600), "Resent results do not replay");
        check(disclosure.stage(later, 800) && disclosure.reveal(600, false) == later, "Disabled animations reveal immediately");
        check(ResultGlowAnimation.intensity(0) == 0 && ResultGlowAnimation.intensity(50) > 0
                && ResultGlowAnimation.intensity(100) == 1 && ResultGlowAnimation.intensity(200) == 1
                && ResultGlowAnimation.intensity(350) > 0 && ResultGlowAnimation.intensity(500) == 0,
                "Result glow follows the 500 ms envelope");
    }

    private static void assertRtp(String name, long payout, int rounds, double tolerance) {
        double rtp = payout / ((double) WAGER * rounds);
        System.out.printf("%s: %.4f%%%n", name, rtp * 100);
        check(Math.abs(rtp - 0.95) <= tolerance, name + " RTP " + rtp);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}


