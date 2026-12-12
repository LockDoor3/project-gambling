package com.sss.gambling;

import com.mojang.logging.LogUtils;
import java.math.BigInteger;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import static com.sss.gambling.GamblingNetwork.*;

@Mod.EventBusSubscriber(modid = ProjectEGambling.ID)
public final class GamblingServer {
    private static final Logger LOG = LogUtils.getLogger();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final String DATA = ProjectEGambling.ID;
    private static final int ACTION_INTERVAL_MS = 100, STATUS_INTERVAL_MS = 200;
    private static final BigInteger MAX_SYNC_EMC = GamblingWagers.MAX_BALANCE;

    private static final class Session {
        UUID token = UUID.randomUUID();
        int menu = -1, commandMenu = -1;
        Access access;
        TransmutationContainer transmutation;
        long nextGame, nextStatus, nextAction;
        boolean awaitingBetReady, rateLimited;
        Crash running;
        MineRound mineRound;
        SlotsPurchase slotsPurchase;
        MineBoard mineBoard = MineBoard.EMPTY;

        boolean active() { return running != null || mineRound != null; }
        boolean betsOpen(long now) { return !active() && now >= nextGame; }
    }

    private record Crash(UUID id, long start, long wager, int point, int cap, int autoTarget) {}

    private record MineRound(UUID id, long wager, int count, int mask, int rtp) {}

    static boolean openCommand(ServerPlayer player) {
        var emc = provider(player);
        if (emc == null || !player.isAlive() || player.containerMenu != player.inventoryMenu) return false;
        Session s = SESSIONS.computeIfAbsent(player.getUUID(), id -> new Session());
        if (s.active() && s.menu != s.commandMenu) return false;
        if (s.commandMenu >= -1) s.commandMenu = RANDOM.nextInt(Integer.MIN_VALUE, -1);
        s.menu = s.commandMenu;
        s.transmutation = null;
        s.token = UUID.randomUUID();
        s.slotsPurchase = null;
        send(player, emc, s, Util.getMillis(), "open_gui");
        return true;
    }

    static void handle(ServerPlayer player, Request request) {
        if (player == null || request.action() < STATUS || request.action() > PLINKO_MASS) return;
        Session session = SESSIONS.get(player.getUUID());
        if (!validMenu(player, session, request.menu())) return;
        if (request.action() == CLOSE_GUI) {
            if (request.menu() < -1) session.commandMenu = -1;
            return;
        }
        var emc = provider(player);
        if (emc == null) return;

        long now = Util.getMillis();
        session = SESSIONS.computeIfAbsent(player.getUUID(), id -> new Session());
        if (session.menu != request.menu() || request.menu() >= 0 && session.transmutation != player.containerMenu) {
            if (session.running != null) settle(player, emc, session, 0, -1);
            if (session.mineRound != null) settleMines(player, emc, session, 0, -1);
            session.mineBoard = MineBoard.EMPTY;
            session.menu = request.menu();
            session.transmutation = player.containerMenu instanceof TransmutationContainer menu ? menu : null;
            session.token = UUID.randomUUID();
            session.rateLimited = false;
            session.slotsPurchase = null;
        }

        if (request.action() == STATUS) {
            if (now < session.nextStatus) return;
            session.nextStatus = now + STATUS_INTERVAL_MS;
            advance(player, emc, session, now);
            send(player, emc, session, now, "ready");
            return;
        }
        if (now < session.nextAction) {
            if (session.token.equals(request.token())) session.rateLimited = true;
            return;
        }
        session.rateLimited = false;
        session.nextAction = now + ACTION_INTERVAL_MS;
        String status = "stale";
        if (session.token.equals(request.token())) {
            session.token = UUID.randomUUID();
            Crash before = session.running;
            advance(player, emc, session, now);
            if (request.action() == CASH_OUT && before != null && session.running == null) {
                status = "result";
            } else {
                status = play(player, emc, session, request, now);
                if (status.equals("plinko_started")) emc.syncEmc(player);
            }
        }
        send(player, emc, session, now, status);
    }

    static boolean allowsRequest(Limits limits, int action) {
        int game = switch (action) {
            case CRASH, ROULETTE, UPGRADER, MINES, CASES, SLOTS, LOTTERY -> action;
            case LOTTERY_REBUY -> LOTTERY;
            case SLOTS_QUOTE -> SLOTS;
            case PLINKO_DROP, PLINKO_MASS -> PLINKO;
            default -> 0;
        };
        return game == 0 || limits.allows(game);
    }

    private static String play(ServerPlayer player, IKnowledgeProvider emc, Session s, Request r, long now) {
        Limits limits = GamblingConfig.limits();
        if (!allowsRequest(limits, r.action())) {
            s.slotsPurchase = null;
            return "disabled";
        }
        CompoundTag playerData = data(player);
        CompoundTag slots = playerData.getCompound(SlotsState.STATE);
        if (r.action() == PLINKO_DROP || r.action() == PLINKO_MASS) {
            if (!s.betsOpen(now) || slots.getBoolean("active") || playerData.getCompound("pending").hasUUID("id")
                    || LotteryState.active(playerData.getCompound(LotteryState.KEY)).hasUUID("id")) return "wait";
            return playPlinko(emc, playerData, limits, r);
        }
        if (!PlinkoState.active(playerData.getCompound(PlinkoState.KEY)).isEmpty()) return "plinko_busy";
        if (r.action() == LOTTERY || r.action() == LOTTERY_SCRATCH || r.action() == LOTTERY_AUTO || r.action() == LOTTERY_REBUY) {
            if (slots.getBoolean("active") || s.active()) return "wait";
            return playLottery(player, emc, s, r, now, playerData);
        }
        if (r.action() == SLOTS_QUOTE) {
            s.slotsPurchase = null;
            if (!s.betsOpen(now) || slots.getBoolean("active")) return "wait";
            if (LotteryState.active(playerData.getCompound(LotteryState.KEY)).hasUUID("id")) return "lottery_active";
            if (r.target() < 0 || r.target() > 1) return "choice";
            var quote = SlotsPurchase.quote(slots, now, r.wager(), r.choice(), r.target() == 1);
            if (quote == null) return "stale";
            if (quote.wager() < Math.max(SlotsRules.MIN_BUY, limits.min())
                    || quote.wager() > GamblingWagers.maximum(limits, SLOTS, 0, null)) return "wager";
            s.slotsPurchase = quote;
            return "slots_quote";
        }
        if (r.action() == SLOTS_ACK) {
            s.slotsPurchase = null;
            if (slots.getBoolean("active") || !slots.hasUUID("id")) return "stale";
            slots.putBoolean("ack", true);
            return "slots_ack";
        }
        if (r.action() == SLOTS || r.action() == SLOTS_NEXT) {
            return playSlots(player, emc, s, r, now, playerData, slots);
        }
        if (slots.getBoolean("active")) return "slots_resume";
        if (r.action() == MINE_REVEAL || r.action() == MINE_RANDOM || r.action() == MINE_CASH_OUT) {
            return playMineTurn(player, emc, s, r);
        }
        if (r.action() == CASH_OUT) {
            if (s.running == null) return "stale";
            int at = GamblingRules.crashAt(now - s.running.start());
            settle(player, emc, s, GamblingRules.multiply(s.running.wager(), at, 100), at);
            return "result";
        }

        if (!s.betsOpen(now) || data(player).getCompound("pending").hasUUID("id")) return "wait";
        long wager = r.wager();
        if (wager < limits.min() || wager > GamblingWagers.maximum(limits, r.action(), r.choice(), null)) return "wager";
        if (emc.getEmc().compareTo(BigInteger.valueOf(wager)) < 0) return "funds";

        long payout;
        int detail;
        UUID round = UUID.randomUUID();
        switch (r.action()) {
            case CRASH -> {
                int cap = GamblingRules.CRASH_MAX_MULTIPLIER;
                if (!GamblingRules.validAutoTarget(r.target())) return "auto";
                if (!canFitCrashPayout(emc.getEmc(), wager)) return "payout";
                int point = GamblingRules.crashPoint(RANDOM.nextDouble(), limits.rtp(), cap);
                s.running = new Crash(round, now, wager, point, cap, (int) r.target());
                debit(player, emc, round, wager);
                advance(player, emc, s, now);
                return s.running == null ? "result" : "running";
            }
            case ROULETTE -> {
                if (r.choice() < 0 || r.choice() >= GamblingRules.ROULETTE_CHOICES) return "choice";
                long win = GamblingRules.roulettePayout(wager, limits.rtp(), r.choice());
                if (!validPayout(win, wager, limits) || !canCredit(emc.getEmc(), win - wager)) return "payout";
                detail = RANDOM.nextInt(37);
                payout = GamblingRules.rouletteWins(detail, r.choice()) ? win : 0;
            }
            case UPGRADER -> {
                if (r.target() <= wager) return "payout";
                if (r.target() > GamblingRules.upgradePayoutLimit(wager, limits.rtp())) {
                    return "upgrade_limit";
                }
                if (!canCredit(emc.getEmc(), r.target() - wager)) return "payout";
                double chance = GamblingRules.upgradeChance(wager, r.target(), limits.rtp());
                payout = RANDOM.nextDouble() < chance
                        ? r.target() : 0;
                detail = 2 + (int) Math.round(chance * 1_000_000);
            }
            case MINES -> {
                int count = r.choice();
                if (count < 1 || count >= GamblingRules.MINE_CELLS) return "choice";
                if (!canCredit(emc.getEmc(), GamblingRules.minesPayout(wager, count,
                        GamblingRules.MINE_CELLS - count, limits.rtp()) - wager)) return "payout";
                s.mineRound = new MineRound(round, wager, count, GamblingRules.minesMask(RANDOM, count), limits.rtp());
                s.mineBoard = new MineBoard(count, 0, -1, 0, wager, 0, true, round);
                debit(player, emc, round, wager);
                return "running";
            }
            case CASES -> {
                if (r.choice() < 0 || r.choice() >= CasesRules.Difficulty.ALL.size()) return "choice";
                var difficulty = CasesRules.Difficulty.ALL.get(r.choice());
                int maximum = difficulty.drops.get(CasesRules.SUPREME).multiplier();
                if (!canFitPayout(emc.getEmc(), wager, maximum)) return "payout";
                var drop = CasesRules.roll(r.choice(), RANDOM);
                payout = drop.payout(wager);
                finish(player, emc, round, new Result(round, CASES, wager, payout, drop.encode(),
                        Result.UNKNOWN_MINES_PAYOUT, System.currentTimeMillis()), payout - wager);
                s.nextGame = Util.getMillis() + GamblingConfig.COOLDOWN.get();
                return "result";
            }
            default -> { return "choice"; }
        }

        finish(player, emc, round, new Result(round, r.action(), wager, payout, detail), payout - wager);
        s.nextGame = Util.getMillis() + GamblingConfig.COOLDOWN.get();
        return "result";
    }

    private static String playPlinko(IKnowledgeProvider emc, CompoundTag playerData, Limits limits, Request request) {
        int rows = request.choice() >> 2, difficulty = request.choice() & 3;
        boolean mass = request.action() == PLINKO_MASS;
        if (!PlinkoRules.valid(rows, difficulty)) return "choice";
        long stake = request.wager(), now = System.currentTimeMillis();
        BigInteger balance = emc.getEmc();
        CompoundTag state = PlinkoState.data(playerData);
        if (stake < limits.min() || stake > PlinkoRules.maximumStake(limits.max(), balance, PlinkoState.reserved(state), rows, difficulty, mass))
            return "wager";
        if (!PlinkoState.canStart(state, now, stake, rows, difficulty, mass)) return "plinko_busy";
        long cost = PlinkoRules.cost(stake, mass);
        BigInteger remaining = balance.subtract(BigInteger.valueOf(cost));
        // The prepaid record and EMC capability are both included in the same player save.
        var round = PlinkoState.create(now, stake, rows, difficulty, mass, RANDOM);
        PlinkoState.start(state, round);
        emc.setEmc(remaining);
        return "plinko_started";
    }

    private static boolean settlePlinko(ServerPlayer player, IKnowledgeProvider emc, CompoundTag state, long now) {
        return PlinkoState.settle(state, now, round -> {
            UUID id = round.getUUID("id");
            long paid = round.getLong("payout");
            emc.setEmc(emc.getEmc().add(BigInteger.valueOf(paid)));
            recordResult(player, id, new Result(id, PLINKO, round.getLong("cost"), paid,
                    round.getInt("rows") * 4 + round.getInt("difficulty"), Result.UNKNOWN_MINES_PAYOUT, now));
        });
    }

    private static LotteryState.Account lotteryAccount(ServerPlayer player, IKnowledgeProvider emc) {
        return new LotteryState.Account() {
            @Override
            public BigInteger balance() { return emc.getEmc(); }

            @Override
            public void setBalance(BigInteger balance) { emc.setEmc(balance); }

            @Override
            public void record(CompoundTag ticket) {
                UUID id = ticket.getUUID("id");
                for (Tag item : data(player).getList("history", Tag.TAG_COMPOUND)) {
                    CompoundTag result = (CompoundTag) item;
                    if (result.hasUUID("id") && id.equals(result.getUUID("id"))) return;
                }
                recordResult(player, id, new Result(id, LOTTERY, ticket.getLong("price"), ticket.getLong("payout"),
                    ticket.getInt("type"), Result.UNKNOWN_MINES_PAYOUT, ticket.getLong("completedAt")));
            }
        };
    }

    private static String playLottery(ServerPlayer player, IKnowledgeProvider emc, Session session, Request request,
                                       long now, CompoundTag playerData) {
        CompoundTag lottery = LotteryState.data(playerData);
        LotteryState.Account account = lotteryAccount(player, emc);
        UUID owner = player.getUUID();
        if (!LotteryState.recover(lottery, owner, account)) return "lottery_recovery";
        CompoundTag ticket = LotteryState.active(lottery);
        if (request.action() == LOTTERY || request.action() == LOTTERY_REBUY) {
            if (ticket.hasUUID("id")) return "lottery_active";
            if (!session.betsOpen(now) || playerData.getCompound("pending").hasUUID("id")) return "wait";
            LotteryRules.Type type;
            long price;
            if (request.action() == LOTTERY_REBUY) {
                var previous = LotteryState.repeatSource(lottery, owner, request.mineRound());
                if (previous == null) return "stale";
                type = LotteryState.type(previous);
                price = previous.getLong("price");
            } else {
                type = LotteryRules.Type.fromId(request.choice());
                price = request.wager();
            }
            if (type == null) return "choice";
            Limits limits = GamblingConfig.limits();
            if (price < Math.max(LotteryRules.MIN_PRICE, limits.min()) || price > GamblingWagers.maximum(limits, LOTTERY, type.ordinal(), null)
                    || !LotteryRules.canRepresentPayout(type, price)) return "wager";
            BigInteger balance = account.balance();
            if (balance.compareTo(BigInteger.valueOf(price)) < 0) return "funds";
            if (balance.add(BigInteger.valueOf(price * (type.maximum - 1L))).compareTo(MAX_SYNC_EMC) > 0) return "payout";
            ticket = LotteryState.newTicket(owner, UUID.randomUUID(), type, price, RANDOM);
            LotteryState.prepare(lottery, ticket, balance, false);
            if (!LotteryState.recover(lottery, owner, account)) return "lottery_recovery";
            emc.syncEmc(player);
            return "lottery_bought";
        }
        if (!LotteryState.belongs(ticket, owner, request.mineRound())) return "stale";
        int cell = request.action() == LOTTERY_AUTO ? LotteryState.autoCell(ticket, RANDOM) : request.choice();
        LotteryScratch mask = request.action() == LOTTERY_AUTO
            ? LotteryScratch.full(LotteryState.type(ticket) == LotteryRules.Type.LUCKY) : request.scratch();
        if (!LotteryState.scratch(ticket, cell, mask)) return "lottery_pick";
        if (!LotteryState.finish(ticket, System.currentTimeMillis())) return "lottery_scratch";
        LotteryState.prepare(lottery, ticket, account.balance(), true);
        if (!LotteryState.recover(lottery, owner, account)) return "lottery_recovery";
        emc.syncEmc(player);
        session.nextGame = now + GamblingConfig.COOLDOWN.get();
        return "lottery_result";
    }

    private static String playMineTurn(ServerPlayer p, IKnowledgeProvider emc, Session s, Request request) {
        MineRound round = s.mineRound;
        if (round == null || !s.mineBoard.active()) return "stale";
        MineBoard board = s.mineBoard;
        if (request.action() == MINE_CASH_OUT) {
            if (board.revealed() == 0) return "mine_pick";
            settleMines(p, emc, s, board.payout(), -1);
            return "result";
        }
        int cell = request.choice();
        if (request.action() == MINE_RANDOM) {
            var pending = data(p).getCompound("pending");
            UUID paidRound = pending.hasUUID("id") ? pending.getUUID("id") : null;
            if (!MineTileChoice.matchesRound(request.mineRound(), round.id(), paidRound, board)) return "stale";
            cell = MineTileChoice.choose(board.revealed(), RANDOM);
            if (cell < 0) return "mine_pick";
        }
        if (cell < 0 || cell >= GamblingRules.MINE_CELLS) return "choice";
        int bit = 1 << cell;
        if ((board.revealed() & bit) != 0) return "mine_pick";
        if ((round.mask() & bit) != 0) {
            settleMines(p, emc, s, 0, cell);
            return "result";
        }
        int revealed = board.revealed() | bit;
        int picks = Integer.bitCount(revealed);
        long payout = GamblingRules.minesPayout(round.wager(), round.count(), picks, round.rtp());
        s.mineBoard = new MineBoard(round.count(), revealed, -1, 0, round.wager(), payout, true, round.id());
        if (picks == GamblingRules.MINE_CELLS - round.count()) {
            settleMines(p, emc, s, payout, -1);
            return "result";
        }
        return "running";
    }

    private static boolean validPayout(long payout, long wager, Limits limits) {
        return payout > wager
                && payout <= GamblingRules.cappedPayout(wager, limits.rouletteCap(), 100);
    }

    static boolean canFitCrashPayout(BigInteger balance, long wager) {
        return canFitPayout(balance, wager, GamblingRules.CRASH_MAX_MULTIPLIER);
    }

    private static boolean canFitPayout(BigInteger balance, long wager, int multiplier) {
        long payout = GamblingRules.multiply(wager, multiplier, GamblingRules.HUNDREDTHS);
        return canCredit(balance, payout - wager);
    }

    private static boolean canCredit(BigInteger balance, long delta) {
        return balance.add(BigInteger.valueOf(delta)).compareTo(MAX_SYNC_EMC) <= 0;
    }

    private static boolean advance(ServerPlayer p, IKnowledgeProvider emc, Session s, long now) {
        Crash running = s.running;
        if (running == null) return false;
        int at = GamblingRules.crashAt(now - running.start());
        if (GamblingRules.crashAutoReached(at, running.point(), running.autoTarget())) {
            int target = running.autoTarget();
            settle(p, emc, s, GamblingRules.multiply(running.wager(), target, 100), target);
        } else if (at > running.point() && running.point() < running.cap()) {
            settle(p, emc, s, 0, running.point());
        } else if (at >= running.cap()) {
            settle(p, emc, s, GamblingRules.multiply(running.wager(), running.cap(), 100), running.cap());
        } else {
            return false;
        }
        return true;
    }

    private static void settle(ServerPlayer p, IKnowledgeProvider emc, Session s, long payout, int detail) {
        Crash round = s.running;
        s.running = null;
        int point = detail >= 0 ? round.point() : Result.UNKNOWN_CRASH_POINT;
        settlePending(p, emc, s, round.id(), new Result(round.id(), CRASH, round.wager(), payout, detail,
                Result.UNKNOWN_MINES_PAYOUT, System.currentTimeMillis(), point));
    }

    private static void settleMines(ServerPlayer p, IKnowledgeProvider emc, Session s, long payout, int exploded) {
        MineRound round = s.mineRound;
        s.mineRound = null;
        int revealed = s.mineBoard.revealed();
        long reachedPayout = revealed == 0 ? round.wager() : s.mineBoard.payout();
        s.mineBoard = new MineBoard(round.count(), revealed, exploded, exploded >= 0 ? round.mask() : 0, round.wager(), payout, false, EMPTY);
        settlePending(p, emc, s, round.id(), new Result(round.id(), MINES, round.wager(), payout,
                Integer.bitCount(revealed), reachedPayout));
    }

    private static String playSlots(ServerPlayer p, IKnowledgeProvider emc, Session session, Request request,
                                    long now, CompoundTag data, CompoundTag previous) {
        if (!session.betsOpen(now) || data.getCompound("pending").hasUUID("id")) return "wait";
        boolean starting = request.action() == SLOTS;
        if (starting && LotteryState.active(data.getCompound(LotteryState.KEY)).hasUUID("id")) return "lottery_active";
        boolean active = previous.getBoolean("active");
        if (!SlotsState.canAdvance(previous, starting)) return active ? "slots_resume" : "stale";
        SlotsRules.Round round;
        UUID id;
        if (starting) {
            long wager = request.wager();
            int choice = request.choice(), buy = choice & 3;
            if ((choice & ~7) != 0 || buy > SlotsRules.BUYS.size()) return "choice";
            SlotsPurchase quote = session.slotsPurchase;
            if (buy != 0 && ((choice & 4) == 0 || quote == null || !quote.confirms(previous, now, wager, buy)))
                return "slots_quote_needed";
            if (SlotsPurchase.hasSummary(previous) && (buy == 0 || !quote.repeat())) return "slots_continue";
            Limits limits = GamblingConfig.limits();
            if (wager < Math.max(SlotsRules.MIN_WAGER, limits.min())
                    || wager > GamblingWagers.maximum(limits, SLOTS, 0, null)) return "wager";
            if (buy != 0 && wager < SlotsRules.MIN_BUY) return "slots_buy_min";
            session.slotsPurchase = null;
            long cost = SlotsRules.cost(wager, buy);
            BigInteger balance = emc.getEmc();
            if (balance.compareTo(BigInteger.valueOf(cost)) < 0) return "funds";
            if (balance.add(BigInteger.valueOf(wager * SlotsRules.MAX_WIN - cost)).compareTo(MAX_SYNC_EMC) > 0)
                return "payout";
            int[] progress = SlotsRules.progress(SlotsState.board(previous));
            boolean reset = buy > 0 || previous.getLong("wager") != wager;
            if (reset && (choice & 4) == 0 && (SlotsRules.count(progress, SlotsRules.SCATTER) > 0
                    || SlotsRules.count(progress, SlotsRules.SUPER_SCATTER) > 0)) return "slots_reset_needed";
            round = new SlotsRules.Round(wager, cost, reset ? SlotsRules.initialBoard() : progress, buy);
            id = UUID.randomUUID();
        } else {
            id = previous.getUUID("id");
            round = SlotsState.load(previous);
            if (emc.getEmc().add(BigInteger.valueOf(round.wager * SlotsRules.MAX_WIN)).compareTo(MAX_SYNC_EMC) > 0)
                return "payout";
        }
        // A purchase creates the paid session before any reels or prize draws.
        boolean purchased = starting && round.buy > 0;
        var spin = purchased ? new SlotsRules.Spin(List.of(), SlotsRules.BASE, round.mode, 0)
                : SlotsRules.spin(round, RANDOM, true);
        var snapshot = SlotsState.save(id, round, spin);
        boolean secondPlayed = spin.previousMode() == SlotsRules.SECOND
                || !starting && (previous.getBoolean("secondPlayed") || previous.getInt("previousMode") == SlotsRules.SECOND);
        snapshot.putBoolean("secondPlayed", secondPlayed);
        if (!commitSlotsSpin(data, snapshot, round, starting, emc::getEmc, emc::setEmc)) return "stale";
        if (!round.active()) {
            long completedAt = System.currentTimeMillis();
            SlotsState.tally(data, round);
            SlotsRankings.record(data, id, round, completedAt, secondPlayed);
            recordResult(p, id, new Result(id, SLOTS, round.spent, round.payout,
                    (int) round.multiplierHundredths(), Result.UNKNOWN_MINES_PAYOUT, completedAt));
        }
        if (starting || !round.active()) emc.syncEmc(p);
        session.nextGame = now + GamblingConfig.COOLDOWN.get();
        return purchased ? "slots_bought" : "slots_rolled";
    }

    static boolean commitSlotsSpin(CompoundTag data, CompoundTag snapshot, SlotsRules.Round round,
                                   boolean starting, Supplier<BigInteger> balance, Consumer<BigInteger> setEmc) {
        if (!SlotsState.record(data, snapshot)) return false;
        long debit = starting ? round.spent : 0;
        long credit = round.active() ? 0 : round.payout;
        if (credit != debit) setEmc.accept(balance.get().add(BigInteger.valueOf(credit - debit)));
        return true;
    }

    private static void debit(ServerPlayer p, IKnowledgeProvider emc, UUID id, long wager) {
        CompoundTag pending = new CompoundTag();
        pending.putUUID("id", id);
        pending.putLong("wager", wager);
        data(p).put("pending", pending);
        emc.setEmc(emc.getEmc().subtract(BigInteger.valueOf(wager)));
        emc.syncEmc(p);
        LOG.info("Gambling debit player={} round={} wager={}", p.getUUID(), id, wager);
    }

    private static void settlePending(ServerPlayer p, IKnowledgeProvider emc, Session s, UUID id, Result result) {
        if (consumePending(data(p), id, result.wager()) == 0) return;
        finish(p, emc, id, result, result.payout());
        s.nextGame = Util.getMillis() + GamblingConfig.COOLDOWN.get();
    }

    // Balance and journal are serialized together in player data on the server thread.
    private static void finish(ServerPlayer p, IKnowledgeProvider emc, UUID id, Result result, long delta) {
        recordResult(p, id, result);
        emc.setEmc(emc.getEmc().add(BigInteger.valueOf(delta)));
        emc.syncEmc(p);
    }

    private static void recordResult(ServerPlayer p, UUID id, Result result) {
        CompoundTag data = data(p);
        CompoundTag entry = new CompoundTag();
        entry.putUUID("id", id);
        entry.putInt("game", result.game());
        entry.putLong("wager", result.wager());
        entry.putLong("payout", result.payout());
        entry.putInt("detail", result.detail());
        if (result.minesReachedPayout() >= 0) entry.putLong("minesReachedPayout", result.minesReachedPayout());
        entry.putLong("completedAt", result.completedAt() > 0 ? result.completedAt() : System.currentTimeMillis());
        if (result.game() == CRASH && result.finalCrash() >= 0) entry.putInt("finalCrash", result.finalCrash());
        ListTag history = data.getList("history", Tag.TAG_COMPOUND);
        initTotals(data, history);
        var byGame = initGameTotals(data, history);
        if (result.game() == CASES) {
            CasesStatistics.add(CasesStatistics.load(byGame, history), result.detail(), result.wager(), result.payout());
        }
        addGameTotal(byGame, result.game(), result.wager(), result.payout());
        data.putString("turnover", amount(data, "turnover").add(BigInteger.valueOf(result.wager())).toString());
        data.putString("paid", amount(data, "paid").add(BigInteger.valueOf(result.payout())).toString());
        history.add(0, entry);
        int sameGame = 0;
        for (int i = 0; i < history.size(); i++) {
            if (history.getCompound(i).getInt("game") == result.game() && ++sameGame > HISTORY_PER_GAME) {
                history.remove(i);
                break;
            }
        }
        data.put("history", history);
        data.putLong("played", data.getLong("played") + 1);
        if (result.payout() > result.wager()) data.putLong("wins", data.getLong("wins") + 1);
        data.putString("net", amount(data, "net").add(BigInteger.valueOf(result.payout() - result.wager())).toString());
        LOG.info("Gambling settle player={} round={} game={} wager={} payout={}", p.getUUID(), id,
                result.game(), result.wager(), result.payout());
    }

    private static void send(ServerPlayer p, IKnowledgeProvider emc, Session s, long now, String status) {
        CompoundTag data = data(p);
        List<Result> results = new ArrayList<>();
        ListTag history = data.getList("history", Tag.TAG_COMPOUND);
        initTotals(data, history);
        var byGame = initGameTotals(data, history);
        for (Tag tag : history) {
            CompoundTag entry = (CompoundTag) tag;
            if (!entry.hasUUID("id")) entry.putUUID("id", UUID.randomUUID());
            long reachedPayout = entry.contains("minesReachedPayout", Tag.TAG_LONG)
                    ? entry.getLong("minesReachedPayout") : Result.UNKNOWN_MINES_PAYOUT;
            results.add(new Result(entry.getUUID("id"), entry.getInt("game"), entry.getLong("wager"),
                    entry.getLong("payout"), entry.getInt("detail"), reachedPayout, entry.getLong("completedAt"),
                    entry.contains("finalCrash", Tag.TAG_INT) ? entry.getInt("finalCrash") : Result.UNKNOWN_CRASH_POINT));
        }
        Crash round = s.running;
        boolean betReady = s.betsOpen(now) && now >= s.nextAction && !data.getCompound("pending").hasUUID("id");
        s.awaitingBetReady = !s.active() && !betReady;
        var plinko = data.getCompound(PlinkoState.KEY).copy();
        plinko.putLong("serverTime", System.currentTimeMillis());
        reply(p, new State(s.menu, s.token, emc.getEmc().toString(), GamblingConfig.limits(),
                round == null ? -1 : (int) (now - round.start()),
                round == null ? 0 : round.cap(), round == null ? 0 : round.wager(),
                status, data.getLong("played"), data.getLong("wins"), amount(data, "net").toString(),
                amount(data, "turnover").toString(), amount(data, "paid").toString(), data.getBoolean("partialTotals"), results, s.mineBoard,
                totalsSnapshot(data, byGame), CasesStatistics.snapshot(CasesStatistics.load(byGame, history)), betReady, SlotsState.snapshot(data),
                LotteryState.snapshot(LotteryState.data(data)), plinko));
    }

    private static CompoundTag initGameTotals(CompoundTag data, ListTag history) {
        if (data.contains("gameTotals", Tag.TAG_COMPOUND)) return data.getCompound("gameTotals");
        var totals = new CompoundTag();
        totals.putBoolean("partial", data.getLong("played") > history.size());
        for (Tag tag : history) {
            CompoundTag entry = (CompoundTag) tag;
            addGameTotal(totals, entry.getInt("game"), entry.getLong("wager"), entry.getLong("payout"));
        }
        data.put("gameTotals", totals);
        return totals;
    }

    private static void addGameTotal(CompoundTag totals, int game, long wager, long payout) {
        if (game < CRASH || game > PLINKO) return;
        String key = Integer.toString(game);
        CompoundTag stats = totals.getCompound(key);
        stats.putLong("rounds", stats.getLong("rounds") + 1);
        if (payout > wager) stats.putLong("wins", stats.getLong("wins") + 1);
        if (payout < wager) stats.putLong("losses", stats.getLong("losses") + 1);
        stats.putString("turnover", amount(stats, "turnover").add(BigInteger.valueOf(wager)).toString());
        stats.putString("paid", amount(stats, "paid").add(BigInteger.valueOf(payout)).toString());
        totals.put(key, stats);
    }

    private static List<Totals> totalsSnapshot(CompoundTag data, CompoundTag totals) {
        List<Totals> entries = new ArrayList<>(PLINKO + 1);
        long losses = 0;
        boolean partial = totals.getBoolean("partial");
        for (int game = CRASH; game <= PLINKO; game++) {
            CompoundTag stats = totals.getCompound(Integer.toString(game));
            BigInteger turnover = amount(stats, "turnover"), paid = amount(stats, "paid");
            losses += stats.getLong("losses");
            entries.add(new Totals(turnover.toString(), paid.toString(), paid.subtract(turnover).toString(),
                    stats.getLong("rounds"), stats.getLong("wins"), stats.getLong("losses"),
                    partial || stats.getBoolean("partialTotals")));
        }
        entries.add(0, new Totals(amount(data, "turnover").toString(), amount(data, "paid").toString(),
                amount(data, "net").toString(),
                data.getLong("played"), data.getLong("wins"), losses, partial || data.getBoolean("partialTotals")));
        return entries;
    }

    private static void initTotals(CompoundTag data, ListTag history) {
        if (data.contains("turnover")) return;
        BigInteger wagers = BigInteger.ZERO, paid = BigInteger.ZERO;
        for (Tag tag : history) {
            CompoundTag entry = (CompoundTag) tag;
            wagers = wagers.add(BigInteger.valueOf(entry.getLong("wager")));
            paid = paid.add(BigInteger.valueOf(entry.getLong("payout")));
        }
        data.putString("turnover", wagers.toString());
        data.putString("paid", paid.toString());
        data.putBoolean("partialTotals", data.getLong("played") > history.size());
    }

    private static BigInteger amount(CompoundTag data, String key) {
        if (!data.contains(key)) return BigInteger.ZERO;
        String stored = data.getString(key);
        try {
            return new BigInteger(stored);
        } catch (NumberFormatException invalid) {
            data.putString(key + "Invalid", stored);
            data.putString(key, "0");
            data.putBoolean("partialTotals", true);
            LOG.warn("Recovered malformed Project Gambling counter {}", key);
            return BigInteger.ZERO;
        }
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        return migratePlayerData(persisted);
    }

    static CompoundTag migratePlayerData(CompoundTag persisted) {
        CompoundTag data = persisted.getCompound(DATA);
        if (!persisted.contains(DATA, Tag.TAG_COMPOUND)
                && persisted.contains(LegacyMigration.OLD_ID, Tag.TAG_COMPOUND)) {
            data = persisted.getCompound(LegacyMigration.OLD_ID);
            persisted.remove(LegacyMigration.OLD_ID);
        }
        persisted.put(DATA, data);
        return data;
    }

    static long consumePending(CompoundTag data, UUID round, long expected) {
        CompoundTag pending = data.getCompound("pending");
        long wager = pending.getLong("wager");
        if (!pending.hasUUID("id") || !round.equals(pending.getUUID("id")) || wager != expected
                || wager < 1) return 0;
        data.remove("pending");
        return wager;
    }

    private static IKnowledgeProvider provider(ServerPlayer player) {
        return player.getCapability(PECapabilities.KNOWLEDGE_CAPABILITY).orElse(null);
    }

    private static boolean validMenu(ServerPlayer player, Session session, int id) {
        if (!player.isAlive()) return false;
        if (id < -1) return session != null && id == session.commandMenu && player.containerMenu == player.inventoryMenu;
        return player.containerMenu instanceof TransmutationContainer && player.containerMenu.containerId == id
                && player.containerMenu.stillValid(player)
                && (GamblingConfig.PROJECTE_UI.get() || session != null && session.transmutation == player.containerMenu);
    }

    private static void updateAccess(ServerPlayer player, Session session) {
        Access access = Access.current();
        if (access.equals(session.access)) return;
        boolean refreshCommands = session.access != null && session.access.publicCommand() != access.publicCommand();
        session.access = access;
        syncAccess(player, access);
        if (refreshCommands) player.server.getCommands().sendCommands(player);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Session s = SESSIONS.get(p.getUUID());
        if (s == null) return;
        if (p.tickCount % 10 == 0) updateAccess(p, s);
        if (s.commandMenu < -1 && p.containerMenu != p.inventoryMenu) s.commandMenu = -1;
        CompoundTag plinko = data(p).getCompound(PlinkoState.KEY);
        if (!PlinkoState.active(plinko).isEmpty()) {
            var account = provider(p);
            if (account != null && settlePlinko(p, account, plinko, System.currentTimeMillis())) {
                account.syncEmc(p);
                if (validMenu(p, s, s.menu)) send(p, account, s, Util.getMillis(), "plinko_result");
            }
        }
        if (!s.active() && !s.awaitingBetReady && !s.rateLimited) return;
        var emc = provider(p);
        if (emc == null) return;
        long now = Util.getMillis();
        if (!validMenu(p, s, s.menu)) {
            if (s.running != null) settle(p, emc, s, 0, -1);
            if (s.mineRound != null) settleMines(p, emc, s, 0, -1);
            s.awaitingBetReady = s.rateLimited = false;
        } else if (advance(p, emc, s, now)) {
            s.rateLimited = false;
            send(p, emc, s, now, "result");
        } else if (s.rateLimited && now >= s.nextAction) {
            s.rateLimited = false;
            send(p, emc, s, now, "wait");
        } else if (s.awaitingBetReady && s.betsOpen(now) && now >= s.nextAction
                && !data(p).getCompound("pending").hasUUID("id")) {
            send(p, emc, s, now, "ready");
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Session s = SESSIONS.remove(p.getUUID());
        var emc = provider(p);
        if (s == null || emc == null) return;
        if (s.running != null) settle(p, emc, s, 0, -1);
        if (s.mineRound != null) settleMines(p, emc, s, 0, -1);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        updateAccess(p, SESSIONS.computeIfAbsent(p.getUUID(), id -> new Session()));
        var emc = provider(p);
        CompoundTag data = data(p), pending = data.getCompound("pending");
        if (emc == null) return;
        if (data.contains(LotteryState.KEY)) {
            CompoundTag lottery = LotteryState.data(data);
            if (lottery.contains("operation")) {
                if (LotteryState.recover(lottery, p.getUUID(), lotteryAccount(p, emc))) emc.syncEmc(p);
                else LOG.warn("Lottery recovery requires inspection for player {}", p.getUUID());
            }
        }
        if (!pending.hasUUID("id")) return;
        UUID round = pending.getUUID("id");
        long refund = consumePending(data, round, pending.getLong("wager"));
        if (refund == 0) return;
        emc.setEmc(emc.getEmc().add(BigInteger.valueOf(refund)));
        emc.syncEmc(p);
        LOG.info("Gambling recovered player={} round={} refund={}", p.getUUID(), round, refund);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { SESSIONS.clear(); }
}











