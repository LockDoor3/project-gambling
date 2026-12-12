package com.sss.gambling;

import java.math.BigInteger;
import java.math.BigDecimal;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import com.mojang.blaze3d.systems.RenderSystem;
import moze_intel.projecte.gameObjs.gui.GUITransmutation;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.common.ForgeConfigSpec;

import static com.sss.gambling.GamblingNetwork.*;
import static com.sss.gambling.GamblingTheme.*;

final class GamblingScreen extends Screen {
    private int rouletteDuration = 2000;
    private static final int HISTORY_ROW = 22;
    private int upgradeDuration = 2000;
    private static final int UPGRADE_RESULT_HOLD = 1600;
    private static final long CASE_SPIN_SOUND_INTERVAL_MS = 70;
    private static final String[] UPGRADE_GRADES = {"very_low", "low", "medium", "high", "very_high"};
    private static final int ROULETTE_POCKETS = 37;
    private static final int[] CRASH_GRID_STEPS = {1, 2, 5, 10, 20, 25, 50, 100, 200, 250};
    private static final String[] SECTIONS = {"home", "crash", "roulette", "upgrader", "mines", "cases", "slots", "lottery", "plinko", "history", "stats", "settings"};
    private static final String[] CHOICES = {"even", "odd", "zero", "dozen.first", "dozen.second", "dozen.third"};
    private static final int[] UPGRADE_PRESETS = {15, 20, 50, 100};
    private static final int[] CHANCES = {30, 50, 70}, AUTO_PRESETS = {120, 150, 200, 500, 1000};
    private static final int[] MINE_PRESETS = {1, 3, 5, 10}, MINE_INTERVALS = {1000, 750, 500};
    private static final String[] MINE_SPEEDS = {"slow", "normal", "fast"};
    private static final int ACTION_HEIGHT = 24, ACTION_INSET = 6;
    private static final int RANDOM_TILE_HEIGHT = 22;
    private static final int HISTORY = 9, STATS = 10, SETTINGS = 11;
    private final GUITransmutation parent;
    private final int menuId;
    private final long opened = Util.getMillis();
    private long closing, changed = opened, polled, received, sent, balanceAt;
    private BigInteger balanceFrom = BigInteger.ZERO, balanceTo = BigInteger.ZERO;
    private final BalanceDisplay balanceDisplay = new BalanceDisplay();
    private GamblingLayout layout;
    private GamblingLayout.Transition resizeTransition;
    private GamblingButton closeButton, fullscreenButton;
    private boolean initialized;
    private boolean balanceHovered;
    private int panX, panY;
    private BigInteger balanceTooltipValue;
    private int balanceTooltipWidth;
    private List<FormattedCharSequence> balanceTooltipLines = List.of();
    private int section, choice, scroll;
    private int homeInfoGame, homeInfoScroll, displayedGames, displayedContinuation;
    private List<GamblingButton> homeInformation = List.of();
    private HomeInfoLayout homeInfoLayout;
    private int x, y, w, h, side, body, bodyWidth, bottom;
    private String wagerText = "", targetText = "", autoDraft, message = "";
    private State state;
    private State visible;
    private final RoundReveal roundReveal = new RoundReveal();
    private CrashPlayback crashPlayback;
    private final BigWinParticles bigWinParticles = new BigWinParticles();
    private List<Result> historyByTime = List.of();
    private SimpleSoundInstance resultSound;
    private SimpleSoundInstance caseSpinSound;
    private long caseSpinSoundAt = -1;
    private final ResultGlowAnimation resultGlow = new ResultGlowAnimation();
    private EditBox wager, target;
    private EditBox autoField;
    private GamblingButton play;
    private GamblingButton autoToggle;
    private final MineAutoOpen mineAuto = new MineAutoOpen();
    private EditBox mineOpenField;
    private GamblingButton mineOpenToggle, mineOpenAction, mineRandomButton;
    private final GamblingButton[] mineOpenPresets = new GamblingButton[MINE_PRESETS.length];
    private final GamblingButton[] mineOpenSpeeds = new GamblingButton[MINE_SPEEDS.length];
    private boolean mineOpenEnabled;
    private String mineOpenCount = "3";
    private int mineOpenSpeed = 1;
    private long mineVisualReadyAt;
    private BetAmountControl betAmount;
    private final GamblingButton[] filters = new GamblingButton[PLINKO + 1];
    private final GamblingButton[] chanceButtons = new GamblingButton[CHANCES.length];
    private final GamblingButton[] upgradeButtons = new GamblingButton[UPGRADE_PRESETS.length];
    private final GamblingButton[] rouletteChoices = new GamblingButton[CHOICES.length];
    private final GamblingButton[] autoButtons = new GamblingButton[AUTO_PRESETS.length];
    private int selectedChance = -1;
    private final GamblingButton[] mineTiles = new GamblingButton[GamblingRules.MINE_CELLS];
    private final GamblingButton[] navigation = new GamblingButton[SECTIONS.length];
    private final RoundHistoryBar roundHistory = new RoundHistoryBar();
    private final SlotsView slotsView = new SlotsView();
    private final SlotsStatsView slotsStats = new SlotsStatsView();
    private final LotteryView lottery = new LotteryView();
    private final LotteryPanels lotteryStats = new LotteryPanels();
    private GamblingButton lotteryAuto, lotteryType, lotteryPaytable;
    private int lotteryStatsTab, lotteryHistoryTab;
    private final PlinkoView plinko = new PlinkoView();
    private RowsSlider plinkoSlider;
    private GamblingButton plinkoPrevious, plinkoNext, plinkoMass;
    private EditBox plinkoPurchase;
    private String plinkoWagerText = "";
    private int purchaseRows, purchaseDifficulty;

    private String lotteryWagerText = "1000";
    private long lotterySent;
    private GamblingButton slotsAutoButton, slotsBuyButton, slotsSpeed;
    private static final int SLOT_ACTION_HEIGHT = ACTION_HEIGHT;
    private int homeTarget;
    private long homeSelectAt;
    private long slotsSoundAt;
    private boolean slotsSoundPlaying;
    private final CasesView casesView = new CasesView();
    private final GamblingButton[] caseChoices = new GamblingButton[CasesRules.Difficulty.ALL.size()];
    private GamblingButton animationSpeed;
    private CasesRules.Difficulty caseDifficulty = CasesRules.Difficulty.EASY;
    private int requestedCaseDuration, rouletteSoundStep, upgradeSoundStep;
    private boolean caseDrops, caseWasLocked, crashPlaybackWasLocked, crashSkipButton;
    private int previousSection;
    private int historyFilter;
    private int statsFilter, casesStatsTab, detailsStatsScroll, detailsStatsMaxScroll;
    private int settingsScroll, settingsExtent, themeHeading, casesQualityHeading;
    private int settingsBaseWidth, settingsBaseExtent, themeOffset, qualityOffset;
    private final List<SettingRow> settingsRows = new ArrayList<>();

    private static final class SettingRow {
        final AbstractWidget control;
        final Component note;
        final int horizontal, span, gap, vertical, originalLines;
        int wrapAt;
        List<FormattedCharSequence> lines;

        SettingRow(AbstractWidget control, Component note, int horizontal, int span, int gap, int vertical,
                   List<FormattedCharSequence> lines) {
            this.control = control;
            this.note = note;
            this.horizontal = horizontal;
            this.span = span;
            this.gap = gap;
            this.vertical = vertical;
            this.lines = lines;
            originalLines = lines.size();
            wrapAt = control.getWidth();
        }
    }
    private float navIndicatorY = Float.NaN, navIndicatorFrom;
    private List<FormattedCharSequence> tooltipLines = List.of();
    private ClientTooltipPositioner tooltipPositioner = DefaultTooltipPositioner.INSTANCE;
    private boolean tooltipFromFocus;
    private CasesTooltip casesTooltip;
    private int mineCount = 3;
    private MineSlider mineSlider;
    private HistorySlider historySlider;
    private Result lastCrash;
    private int rouletteOutcome = -1, rouletteStart, rouletteTravel;
    private long rouletteSpinAt;
    private Result rouletteCard;
    private long rouletteShownAt, rouletteHiddenAt;
    private long upgradeSpinAt;
    private long dialFrame, crashFrame, crashColorAt;
    private double upgradeChanceAtBet, dialChance, dialPointer = 0.5, spinFrom, spinTo;
    private boolean upgradeWon, crashWasRunning;
    private double crashVisual = 100, crashCeiling = 5;
    private int crashColorFrom = palette().accentText(), crashColorTo = crashColorFrom;

    GamblingScreen(GUITransmutation parent) {
        super(Component.literal("Project Gambling"));
        this.parent = parent;
        this.menuId = parent.getMenu().containerId;
    }

    GamblingScreen(int menuId) {
        super(Component.literal("Project Gambling"));
        this.parent = null;
        this.menuId = menuId;
    }

    private static Component t(String key, Object... values) {
        return Component.translatable("gambling." + key, values);
    }

    @Override
    protected void init() {
        resizeTransition = null;
        applyLayout(GamblingLayout.target(width, height, fullscreen()));
        rebuild();
        if (!initialized) {
            initialized = true;
            request(STATUS);
        }
    }

    private static boolean fullscreen() { return GamblingConfig.FULLSCREEN_UI.get(); }

    private void applyLayout(GamblingLayout next) {
        layout = next;
        w = Math.max(GamblingLayout.MIN_CONTENT_WIDTH, next.width());
        h = Math.max(GamblingLayout.MIN_CONTENT_HEIGHT, next.height());
        panX = Math.min(panX, w - next.width());
        panY = Math.min(panY, h - next.height());
        x = next.x() - panX;
        y = next.y() - panY;
        side = next.sidebar();
        body = x + side + 2 * GAP;
        bodyWidth = x + w - GAP - body;
        bottom = y + h - 14;
    }

    private boolean compactViewport() { return w > layout.width() || h > layout.height(); }

    private boolean insideViewport(double mx, double my) {
        return mx >= layout.x() && mx < layout.x() + layout.width()
                && my >= layout.y() && my < layout.y() + layout.height();
    }

    private boolean panViewport(double mx, double my, double wheel) {
        if (!compactViewport() || !insideViewport(mx, my) || wheel == 0) return false;
        int oldX = x, oldY = y, step = -24 * (int) Math.signum(wheel);
        boolean horizontal = hasShiftDown() && w > layout.width() || h == layout.height();
        boolean ownScroll = section == SETTINGS || section == HISTORY || section == STATS;
        if (!horizontal && ownScroll && !hasShiftDown() && mx >= body) return false;
        if (horizontal) panX = Math.max(0, Math.min(w - layout.width(), panX + step));
        else panY = Math.max(0, Math.min(h - layout.height(), panY + step));
        applyLayout(layout);
        for (var child : children()) {
            if (child instanceof AbstractWidget control) {
                control.setX(control.getX() + x - oldX);
                control.setY(control.getY() + y - oldY);
            }
        }
        if (section == SETTINGS) layoutSettings();
        navIndicatorY = navigation[section].getY();
        navIndicatorFrom = navIndicatorY;
        return true;
    }

    private int navigationHeight() { return Math.max(10, Math.min(24, (h - 62) / SECTIONS.length)); }

    private int navigationY(int index) {
        int row = navigationHeight();
        if (index >= HISTORY) return y + h - 12 - row * (SECTIONS.length - index);
        int before = displayedGames & ((1 << Math.max(0, index - 1)) - 1);
        return y + 38 + row * (index == 0 ? 0 : 1 + Integer.bitCount(before));
    }

    private int homeInfoY() { return bottom - 55; }

    private GamblingCards.Box homeGrid() {
        int top = y + 72;
        return new GamblingCards.Box(body + 8, top, bodyWidth - 16, homeInfoY() - top - 6);
    }

    private GamblingCards.Box slotsBoard() {
        int left = body + 8, top = y + 58;
        return new GamblingCards.Box(left, top, crashControlsX() - left - 6, Math.max(50, bottom - top - 49));
    }

    private Component fullscreenLabel() {
        return t("settings.fullscreen", t(fullscreen() ? "auto.on" : "auto.off"));
    }

    private void toggleFullscreen() {
        var option = GamblingConfig.FULLSCREEN_UI;
        boolean next = !option.get();
        option.set(next);
        GamblingConfig.CLIENT_SPEC.save();
        fullscreenButton.setMessage(fullscreenLabel());
        resizeTransition = GamblingLayout.Transition.begin(layout, GamblingLayout.target(width, height, next),
                Util.getMillis(), resizeTransition != null);
    }

    private void animateLayout(long now) {
        if (resizeTransition == null) return;
        var next = resizeTransition.at(width, height, now);
        if (!next.equals(layout)) {
            applyLayout(next);
            closeButton.setX(x + w - 27);
            closeButton.setY(y + 7);
            for (int i = 0; i < navigation.length; i++) {
                var nav = navigation[i];
                nav.setX(x + GAP + 3);
                nav.setY(navigationY(i));
                nav.setWidth(side - 6);
                nav.setHeight(navigationHeight() - 2);
            }
            navIndicatorY = navigation[section].getY();
            layoutSettings();
        }
        if (resizeTransition.finished(now)) resizeTransition = null;
    }

    private void rebuild() {
        if (wager != null) {
            if (lotteryType != null) lotteryWagerText = wager.getValue();
            else if (plinkoSlider != null) plinkoWagerText = wager.getValue();
            else wagerText = wager.getValue();
        }
        lotteryType = null;
        plinkoSlider = null;
        if (target != null) targetText = target.getValue();
        if (autoField != null) autoDraft = autoField.getValue();
        wager = target = null;
        autoField = null;
        mineOpenField = null;
        betAmount = null;
        play = animationSpeed = null;
        mineSlider = null;
        mineRandomButton = null;
        historySlider = null;
        settingsRows.clear();
        homeInformation = List.of();
        homeInfoLayout = null;
        clearWidgets();
        setFocused(null);
        closeButton = button(x + w - 27, y + 7, 19, 18, Component.literal("×"), false, this::onClose);
        closeButton.setTooltip(Tooltip.create(t("close")));
        int rowHeight = navigationHeight();
        for (int i = 0; i < SECTIONS.length; i++) {
            int index = i;
            int row = navigationY(i);
            var nav = button(x + GAP + 3, row, side - 6, rowHeight - 2,
                    t(SECTIONS[i]), section == i, () -> {
                        if (index == HISTORY) openHistory(0);
                        else select(index);
                    });
            nav.setIcon(i);
            nav.visible = i == 0 || i >= HISTORY || homeGameVisible(i);
            navigation[i] = nav;
            nav.setTooltip(Tooltip.create(t(SECTIONS[i])));
        }
        if (section == SETTINGS) buildSettings();
        if (section == 0) {
            var grid = homeGrid();
            int count = Integer.bitCount(displayedGames), cellIndex = 0;
            var information = new ArrayList<GamblingButton>(count);
            for (int game = CRASH; game <= PLINKO; game++) {
                if (!homeGameVisible(game)) continue;
                int index = game;
                var cell = GamblingCards.homeCell(grid, count, cellIndex++);
                var card = button(cell.x(), cell.y(), cell.w(), cell.h(), t(SECTIONS[game]), false, () -> {
                    if (homeTarget != 0) return;
                    homeTarget = index;
                    homeSelectAt = Util.getMillis() + 105;
                });
                card.card(game, (displayedContinuation & gameBit(game)) == 0 ? null : t("home.finish_round"));
                var info = new GamblingButton(cell.x() + 3, cell.y() + 3, 17, 15, t("home.info"), false,
                        ignored -> {
                            homeTarget = 0;
                            homeInfoGame = index;
                            homeInfoScroll = 0;
                            setFocused(null);
                        });
                info.info(card);
                info.setTooltip(Tooltip.create(t("home.info")));
                information.add(info);
            }
            // Keep information controls above the card face. Clicks in their rectangles are intercepted first.
            for (var info : information) addRenderableWidget(info);
            homeInformation = information;
        }
        if (section == HISTORY || section == STATS) buildFilters();
        if (section == HISTORY) {
            historySlider = addRenderableWidget(new HistorySlider(body + bodyWidth - 16, historyTop(), historyRows() * HISTORY_ROW - 3));
            historySlider.sync();
        }
        if (section < CRASH || section > PLINKO) return;
        if (section == PLINKO) {
            buildPlinko();
            updatePlay();
            return;
        }
        if (section == LOTTERY) {
            buildLottery();
            updatePlay();
            return;
        }
        if (section == SLOTS) {
            buildSlots();
            updatePlay();
            return;
        }
        button(body + bodyWidth - 26, y + 39, 17, 17, Component.literal("↶"), false, () -> openHistory(section))
                .setTooltip(Tooltip.create(t("history")));
        if (section == CRASH || section == MINES) {
            int right = crashControlsX(), rightWidth = body + bodyWidth - 8 - right;
            betAmount = new BetAmountControl(right + 7, y + 71, rightWidth - 14);
            play = button(right + 7, actionY(), rightWidth - 14, ACTION_HEIGHT, t("play"), true,
                    () -> {
                        if (section == CRASH && crashSkipButton) {
                            crashPlayback = null;
                            updatePlay();
                        } else {
                            request(section == MINES ? (mineBoard().active() ? MINE_CASH_OUT : MINES) : (running() ? CASH_OUT : CRASH));
                        }
                    });
            play.fitLabel();
            if (section == MINES) {
                buildMines(right, rightWidth);
                buildMineAutoControls();
            } else buildAutoControls();
        } else if (section == CASES) {
            buildCases();
        } else if (section == ROULETTE) {
            int left = body + 8, room = bodyWidth - 16;
            boolean expanded = hasRouletteSidePanel();
            int betWidth = (room - 6) * 42 / 100;
            int right = expanded ? crashControlsX() + 7 : left + betWidth + 6;
            int rightWidth = left + room - right - (expanded ? 7 : 0);
            betAmount = expanded ? new BetAmountControl(right, y + 71, rightWidth)
                    : new BetAmountControl(left, bottom - 41, betWidth);
            int choiceWidth = (rightWidth - 4) / 3;
            for (int i = 0; i < CHOICES.length; i++) {
                int index = i;
                var option = raisedButton(right + i % 3 * (choiceWidth + 2), rouletteChoicesY() + i / 3 * 18,
                        choiceWidth, 17, t(CHOICES[i]), () -> { choice = index; updatePlay(); });
                option.setTooltip(Tooltip.create(t(CHOICES[i])));
                rouletteChoices[i] = option;
            }
            buildAnimationAction(right, rightWidth, ROULETTE, t("play"), () -> request(ROULETTE));
        } else {
            int right = crashControlsX() + 7, room = body + bodyWidth - 15 - right;
            betAmount = new BetAmountControl(right, y + 70, room);
            target = input(right, y + 117, room, "target", targetText);
            for (int i = 0; i < CHANCES.length; i++) {
                int index = i;
                chanceButtons[i] = raisedButton(right + quickOffset(room, 3, i), upgradeChanceY(), quickWidth(room, 3),
                        upgradeRowHeight(), Component.literal(CHANCES[i] + "%"), () -> applyChance(index));
            }
            for (int i = 0; i < UPGRADE_PRESETS.length; i++) {
                int multiplier = UPGRADE_PRESETS[i];
                String label = multiplier == 15 ? "×1.5" : "×" + multiplier / 10;
                upgradeButtons[i] = raisedButton(right + quickOffset(room, 4, i), upgradeChanceY() + upgradeRowHeight() + 2, quickWidth(room, 4),
                        upgradeRowHeight(), Component.literal(label), () -> applyUpgradePreset(multiplier));
            }
            buildAnimationAction(right, room, UPGRADER, t("play"), () -> request(UPGRADER));
        }
        updatePlay();
    }

    private int actionY() { return bottom - ACTION_INSET - ACTION_HEIGHT; }

    private void buildCases() {
        int right = crashControlsX() + 7, room = body + bodyWidth - 15 - right;
        betAmount = new BetAmountControl(right, y + 71, room);
        for (var difficulty : CasesRules.Difficulty.ALL) {
            int i = difficulty.ordinal();
            var label = t(difficulty.key());
            caseChoices[i] = raisedButton(right + quickOffset(room, caseChoices.length, i), casesDifficultyY(),
                    quickWidth(room, caseChoices.length), h < 240 ? 15 : 18, label, () -> {
                        if (stakeLocked()) return;
                        caseDifficulty = difficulty;
                        updatePlay();
                    });
            caseChoices[i].fitLabel();
            caseChoices[i].setTooltip(Tooltip.create(label));
        }
        var drops = raisedButton(right, actionY() - 21, room, 17, t("cases.drops"), () -> {
            setFocused(null);
            casesView.openDrops(caseDifficulty);
            caseDrops = true;
        });
        drops.fitLabel();
        buildAnimationAction(right, room, CASES, t("cases.open"), () -> request(CASES, caseDifficulty.ordinal()));
    }

    private int casesDifficultyY() { return y + (h < 240 ? 119 : 121); }

    private static ForgeConfigSpec.BooleanValue fastOption(int game) {
        return switch (game) {
            case CASES -> GamblingConfig.CASES_FAST;
            case ROULETTE -> GamblingConfig.ROULETTE_FAST;
            case UPGRADER -> GamblingConfig.UPGRADER_FAST;
            default -> throw new IllegalArgumentException("Invalid animation game");
        };
    }

    private static int animationDuration(int game) {
        int base = switch (game) {
            case CASES -> CasesRules.SPIN_MS;
            case ROULETTE -> GamblingConfig.ROULETTE_DURATION.getDefault() * 100;
            case UPGRADER -> GamblingConfig.UPGRADE_DURATION.getDefault() * 100;
            default -> throw new IllegalArgumentException("Invalid animation game");
        };
        return SpinAnimation.duration(base, fastOption(game).get());
    }

    private void buildAnimationAction(int left, int width, int game, Component label, Runnable action) {
        play = button(left, actionY(), width - ACTION_HEIGHT - 4, ACTION_HEIGHT, label, true, action);
        play.fitLabel();
        var option = fastOption(game);
        animationSpeed = button(left + width - ACTION_HEIGHT, actionY(), ACTION_HEIGHT, ACTION_HEIGHT,
                t("animation.speed"), false, () -> {
                    option.set(!option.get());
                    GamblingConfig.CLIENT_SPEC.save();
                    updateAnimationSpeed(game);
                });
        animationSpeed.lightning();
        updateAnimationSpeed(game);
    }

    private void updateAnimationSpeed(int game) {
        boolean fast = fastOption(game).get();
        animationSpeed.selected(fast);
        animationSpeed.setTooltip(Tooltip.create(t("animation.speed_value",
                t(fast ? "animation.fast" : "animation.normal"), animationDuration(game))));
    }

    private boolean hasRouletteSidePanel() {
        return fullscreen() && crashControlsX() - (body + 8) - 6 >= 162;
    }

    private int rouletteChoicesY() {
        return hasRouletteSidePanel() ? Math.min(y + 145, actionY() - 37) : actionY() - 37;
    }
    private int upgradeCardHeight() { return h < 245 ? 15 : h < 265 ? 20 : 26; }
    private int upgradeRowHeight() { return h < 245 ? 12 : h < 265 ? 14 : 19; }
    private int upgradeChanceY() { return Math.min(y + 140 + upgradeCardHeight(), actionY() - 2 * upgradeRowHeight() - 5); }

    private void buildFilters() {
        int bw = (bodyWidth - 16 - PLINKO * 2) / (PLINKO + 1);
        boolean stats = section == STATS;
        for (int game = 0; game <= PLINKO; game++) {
            int index = game;
            var name = t(game == 0 ? "history.all" : SECTIONS[game]);
            var filter = raisedButton(body + 8 + game * (bw + 2), y + 58, bw, 19, name, () -> {
                if (!stats) openHistory(index);
                else if (statsFilter != index) {
                    statsFilter = index;
                    detailsStatsScroll = 0;
                    if (index == SLOTS) { slotsStats.best = false; slotsStats.reset(); }
                    rebuild();
                }
            });
            filters[game] = filter;
            filter.setTooltip(Tooltip.create(name));
        }
        if (stats && statsFilter == CASES) {
            int width = bodyWidth - 16;
            String[] tabs = {"cases.stats.overview", "cases.stats.rarity", "cases.stats.difficulty"};
            for (int i = 0; i < tabs.length; i++) {
                int tab = i;
                int left = width * i / tabs.length, right = width * (i + 1) / tabs.length;
                var name = t(tabs[i]);
                var button = raisedButton(body + 8 + left, y + 81, right - left - 2, 17, name, () -> {
                    casesStatsTab = tab;
                    detailsStatsScroll = 0;
                    rebuild();
                });
                button.selected(casesStatsTab == i);
                button.navigation(casesStatsTab == i ? 1 : 0);
                button.setTooltip(Tooltip.create(name));
            }
        } else if (stats && statsFilter == SLOTS) {
            slotsStatsToggle(y + 81, t("cases.stats.overview"), SlotsView.t("stats.best_wins"), slotsStats.best, best -> {
                slotsStats.best = best;
                slotsStats.reset();
                rebuild();
            });
            if (slotsStats.best) slotsStatsToggle(y + 102, SlotsView.t("stats.by_multiplier"),
                    SlotsView.t("stats.by_payout"), slotsStats.byPayout, byPayout -> {
                        slotsStats.byPayout = byPayout;
                        slotsStats.reset();
                        rebuild();
                    });
        }
        if (stats && statsFilter == LOTTERY || !stats && historyFilter == LOTTERY) {
            int room = bodyWidth - 16;
            int tab = stats ? lotteryStatsTab : lotteryHistoryTab;
            Component[] labels = {LotteryView.t("all"), LotteryView.name(LotteryRules.Type.LUCKY),
                LotteryView.name(LotteryRules.Type.TREASURE)};
            for (int i = 0; i < 3; i++) {
                int index = i, left = room * i / 3, right = room * (i + 1) / 3;
                var control = raisedButton(body + 8 + left, y + 81, right - left - 2, 17, labels[i], () -> {
                    if (stats) {
                        lotteryStatsTab = index;
                        lotteryStats.reset();
                    } else lotteryHistoryTab = index;
                    scroll = 0;
                    rebuild();
                });
                control.fitLabel();
                control.selected(i == tab);
                control.navigation(i == tab ? 1 : 0);
            }
        }
        updateFilters();
    }

    private void slotsStatsToggle(int top, Component left, Component right, boolean second,
                                  java.util.function.Consumer<Boolean> select) {
        int room = bodyWidth - 16;
        for (int i = 0; i < 2; i++) {
            boolean choice = i == 1;
            int offset = room * i / 2, end = room * (i + 1) / 2;
            Component name = choice ? right : left;
            var button = raisedButton(body + 8 + offset, top, end - offset - 2, 17, name, () -> select.accept(choice));
            button.selected(second == choice);
            button.navigation(second == choice ? 1 : 0);
            button.fitLabel();
        }
    }

    private void updateFilters() {
        int selected = section == STATS ? statsFilter : historyFilter;
        for (int i = 0; i < filters.length; i++) {
            if (filters[i] != null) filters[i].selected(selected == i);
        }
    }

    private int settingsTop() { return y + 58; }
    private int settingsBottom() { return y + h - 13; }
    private int settingsMaxScroll() { return Math.max(0, settingsExtent - (settingsBottom() - settingsTop())); }

    private void buildSettings() {
        int x = body + 8, width = Math.max(1, bodyWidth - 22), top = settingsTop();
        settingsBaseWidth = width;
        fullscreenButton = new GamblingButton(x, top, width, 19, fullscreenLabel(), false, b -> toggleFullscreen());
        fullscreenButton.raised();
        fullscreenButton.fitLabel();
        fullscreenButton.setTooltip(Tooltip.create(t("settings.fullscreen.hint")));
        addSettingRow(fullscreenButton, null, 0);
        var sounds = new GamblingButton(x, top + 25, width, 20, t(GamblingConfig.RESULT_SOUNDS.get() ? "sound.on" : "sound.off"),
                true, b -> {
            var option = GamblingConfig.RESULT_SOUNDS;
            option.set(!option.get());
            if (!option.get()) stopResultSound();
            GamblingConfig.CLIENT_SPEC.save();
            b.setMessage(t(option.get() ? "sound.on" : "sound.off"));
        });
        int row = setting(sounds, "settings.sound.hint");
        row = setting(new SettingSlider(x, row, width, GamblingConfig.RESULT_VOLUME, 0, 100, "settings.volume"), "settings.volume.hint");
        qualityOffset = row - top;
        row = casesSetting(x, row + font.lineHeight + 4, width, "quality", GamblingConfig.CasesQuality.values(), GamblingConfig.CASES_QUALITY);
        themeOffset = row - top;
        row += font.lineHeight + 6;
        var themes = GamblingPalette.values();
        int available = width - (themes.length - 1) * 3;
        for (int i = 0; i < themes.length; i++) {
            var theme = themes[i];
            int left = available * i / themes.length;
            int buttonWidth = available * (i + 1) / themes.length - left;
            var choice = new GamblingButton(x + left + i * 3, row, buttonWidth, 29,
                    t("settings.theme." + theme.key()), false, b -> {
                if (palette() == theme) return;
                GamblingConfig.GUI_THEME.set(theme);
                GamblingConfig.CLIENT_SPEC.save();
            });
            choice.themePreview(theme);
            choice.visible = row + choice.getHeight() > settingsTop() && row < settingsBottom();
            addSettingRow(choice, null, i == themes.length - 1 ? 0 : 3);
        }
        row += 32;
        settingsBaseExtent = row - top;
        layoutSettings();
    }

    private int settingsNoteStep() { return font.lineHeight + 2; }

    private SettingRow addSettingRow(AbstractWidget control, Component note, int gap) {
        var text = note == null ? List.<FormattedCharSequence>of() : font.split(note, Math.max(1, control.getWidth() - 8));
        var row = new SettingRow(addWidget(control), note, control.getX() - body - 8,
                control.getWidth() + gap, gap, control.getY() - settingsTop(), text);
        settingsRows.add(row);
        return row;
    }

    private void layoutSettings() {
        int left = body + 8, top = settingsTop(), width = Math.max(1, bodyWidth - 22);
        int delta = 0, themeShift = 0, qualityShift = 0;
        for (var row : settingsRows) {
            var control = row.control;
            int start = row.horizontal * width / settingsBaseWidth;
            int end = (row.horizontal + row.span) * width / settingsBaseWidth;
            int span = Math.max(1, end - start - row.gap);
            control.setX(left + start);
            control.setY(top + row.vertical + delta);
            control.setWidth(span);
            if (row.note != null && span != row.wrapAt) {
                row.lines = font.split(row.note, Math.max(1, span - 8));
                row.wrapAt = span;
            }
            int shift = (row.lines.size() - row.originalLines) * settingsNoteStep();
            delta += shift;
            if (row.vertical < themeOffset) themeShift += shift;
            if (row.vertical < qualityOffset) qualityShift += shift;
        }
        settingsExtent = settingsBaseExtent + delta;
        settingsScroll = Math.min(settingsScroll, settingsMaxScroll());
        themeHeading = top + themeOffset + themeShift - settingsScroll;
        casesQualityHeading = top + qualityOffset + qualityShift - settingsScroll;
        for (var row : settingsRows) {
            var control = row.control;
            control.setY(control.getY() - settingsScroll);
            control.visible = control.getY() + control.getHeight() > top && control.getY() < settingsBottom();
        }
    }

    private <E extends Enum<E>> int casesSetting(int x, int row, int width, String key, E[] values,
                                                  ForgeConfigSpec.EnumValue<E> option) {
        for (int i = 0; i < values.length; i++) {
            E value = values[i];
            int left = width * i / values.length, right = width * (i + 1) / values.length;
            var button = new GamblingButton(x + left, row, right - left - 3, 18,
                    t("cases.settings." + key + "." + value.name().toLowerCase(Locale.ROOT)), false, b -> {
                option.set(value);
                GamblingConfig.CLIENT_SPEC.save();
                rebuild();
            });
            button.raised();
            button.selected(option.get() == value);
            button.navigation(option.get() == value ? 1 : 0);
            button.visible = row + button.getHeight() > settingsTop() && row < settingsBottom();
            addSettingRow(button, null, 3);
        }
        return row + 24;
    }

    private int setting(AbstractWidget control, String key) {
        var row = addSettingRow(control, t(key), 0);
        return control.getY() + control.getHeight() + 11 + row.lines.size() * settingsNoteStep();
    }

    private int mineRandomY() { return actionY() - RANDOM_TILE_HEIGHT - 4; }

    private void buildMines(int right, int rightWidth) {
        mineSlider = addRenderableWidget(new MineSlider(right + 7, y + 109, rightWidth - 14));
        var random = t("mines.open_random");
        mineRandomButton = raisedButton(right + 7, mineRandomY(), rightWidth - 14, RANDOM_TILE_HEIGHT,
                random, () -> request(MINE_RANDOM, 0));
        mineRandomButton.wrapLabel();
        mineRandomButton.setTooltip(Tooltip.create(random));
        mineRandomButton.active = false;
        int left = body + 8, top = y + 58;
        int boardWidth = right - 6 - left;
        int available = Math.min(boardWidth - 6, autoY() - 7 - top);
        int gap = Math.max(3, Math.min(7, available / 21));
        int cell = Math.max(1, Math.min(fullscreen() ? 94 : 40, (available - 4 * gap) / 5));
        int pitch = cell + gap;
        int extent = 5 * cell + 4 * gap;
        int startX = left + (boardWidth - extent) / 2;
        int startY = top + (autoY() - 6 - top - extent) / 2;
        for (int i = 0; i < mineTiles.length; i++) {
            int index = i;
            mineTiles[i] = button(startX + i % 5 * pitch, startY + i / 5 * pitch, cell, cell,
                    Component.empty(), false, () -> {
                        if (!mineAuto.active()) request(MINE_REVEAL, index);
                    });
        }
    }

    private final class MineSlider extends AbstractSliderButton {
        MineSlider(int x, int y, int width) {
            super(x, y, width, 18, Component.empty(), (mineCount - 1) / 23.0);
            updateMessage();
        }

        @Override protected void updateMessage() { setMessage(t("mines.count", mineCount)); }

        @Override protected void applyValue() {
            mineCount = 1 + (int) Math.round(value * 23);
            updateMessage();
        }

        @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            panel(g, getX(), getY(), width, height, palette().card);
            int trackX = getX() + 8, trackY = getY() + height - 6, trackWidth = width - 16;
            int end = trackX + (int) Math.round(trackWidth * value);
            g.fill(trackX, trackY, trackX + trackWidth, trackY + 2, palette().background);
            g.fill(trackX, trackY, end, trackY + 2, palette().motionFill());
            panel(g, end - 3, trackY - 2, 7, 6, active ? palette().accent : palette().secondaryText());
            GamblingTheme.drawCentered(g, font, getMessage(), getX() + width / 2, getY() + 2, palette().text);
        }

        void sync() {
            value = (mineCount - 1) / 23.0;
            updateMessage();
        }
    }

    private MineBoard mineBoard() { return visible == null ? MineBoard.EMPTY : visible.mines(); }

    private final class SettingSlider extends AbstractSliderButton {
        private final ForgeConfigSpec.IntValue option;
        private final int min, max;
        private final Component label;
        private double displayed;
        private long painted;

        SettingSlider(int x, int y, int width, ForgeConfigSpec.IntValue option, int min, int max, String label) {
            super(x, y, width, 24, t(label), (option.get() - min) / (double) (max - min));
            this.option = option;
            this.min = min;
            this.max = max;
            this.label = t(label);
            displayed = value;
            updateMessage();
        }

        private Component measure() {
            return min == 0 ? Component.literal(option.get() + "%")
                    : t("settings.seconds", String.format(Locale.ROOT, "%.1f", option.get() / 10.0));
        }

        @Override protected void updateMessage() {
            if (option != null) setMessage(label.copy().append(" ").append(measure()));
        }

        @Override protected void applyValue() {
            option.set(min + (int) Math.round(value * (max - min)));
        }

        @Override public void onRelease(double x, double y) {
            super.onRelease(x, y);
            GamblingConfig.CLIENT_SPEC.save();
        }

        @Override public boolean keyPressed(int key, int scan, int modifiers) {
            int step = switch (key) {
                case org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT, org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN -> -1;
                case org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, org.lwjgl.glfw.GLFW.GLFW_KEY_UP -> 1;
                default -> 0;
            };
            if (step == 0) return super.keyPressed(key, scan, modifiers);
            int next = Math.max(min, Math.min(max, option.get() + step));
            value = (next - min) / (double) (max - min);
            applyValue();
            updateMessage();
            GamblingConfig.CLIENT_SPEC.save();
            return true;
        }

        @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            long now = Util.getMillis();
            double target = (option.get() - min) / (double) (max - min);
            displayed += (target - displayed) * -Math.expm1(-(now - painted) / 60.0);
            painted = now;
            panel(g, getX(), getY(), width, height, palette().card);
            String units = measure().getString();
            int space = font.width(units);
            draw(g, label.getString(), getX() + 7, getY() + 4, palette().text, width - space - 19);
            GamblingTheme.drawText(g, font, units, getX() + width - space - 7, getY() + 4, palette().accentText());
            float trackX = getX() + 8, trackY = getY() + 17, track = width - 16;
            float filled = (float) (track * displayed);
            GamblingShapes.rect(g, trackX, trackY, track, 3, 1.5f, palette().background);
            if (filled > 0) GamblingShapes.rect(g, trackX, trackY, filled, 3, 1.5f, palette().motionFill());
            if (isHoveredOrFocused()) GamblingShapes.glow(g, trackX + filled - 3, trackY - 2, 7, 7, 4, palette().accent, .55f);
            GamblingShapes.rect(g, trackX + filled - 3, trackY - 2, 7, 7, 4, palette().accentText());
        }
    }

    private void drawSettings(GuiGraphics g, int mx, int my, float partial) {
        int left = body + 8, right = body + bodyWidth - 7;
        int top = settingsTop(), bottom = settingsBottom();
        g.enableScissor(left - 1, top, right, bottom);
        try {
            GamblingTheme.drawText(g, font, t("settings.theme"), left, themeHeading, palette().accentText());
            draw(g, t("cases.settings.quality").getString(),
                    left, casesQualityHeading, palette().accentText(), right - left);
            for (var row : settingsRows) {
                var widget = row.control;
                widget.render(g, mx, my >= top && my < bottom ? my : -1, partial);
                int textY = widget.getY() + widget.getHeight() + 4;
                for (var line : row.lines) {
                    GamblingTheme.drawText(g, font, line, left + 4, textY, palette().secondaryText());
                    textY += font.lineHeight + 2;
                }
            }
        } finally {
            g.disableScissor();
        }
        if (settingsMaxScroll() != 0) {
            int track = bottom - top;
            int thumb = Math.max(12, track * track / settingsExtent);
            panel(g, right - 4, top, 4, track, palette().background);
            int offset = (track - thumb) * settingsScroll / settingsMaxScroll();
            panel(g, right - 4, top + offset, 4, thumb, palette().secondaryText());
        }
    }

    private List<Result> filteredHistory() {
        if (visible == null) return List.of();
        return historyFilter == 0 ? historyByTime : historyByTime.stream().filter(r -> r.game() == historyFilter
            && (historyFilter != LOTTERY || lotteryHistoryTab == 0 || r.detail() == lotteryHistoryTab - 1)).toList();
    }

    private void openHistory(int filter) {
        boolean rebuildTabs = (historyFilter == LOTTERY) != (filter == LOTTERY);
        historyFilter = filter;
        if (section != HISTORY) select(HISTORY);
        else if (rebuildTabs) { scroll = 0; rebuild(); }
        else {
            scroll = 0;
            historySlider.sync();
            updateFilters();
        }
    }

    private int maxScroll() {
        return Math.max(0, filteredHistory().size() - historyRows());
    }

    private final class HistorySlider extends AbstractSliderButton {
        HistorySlider(int x, int y, int height) {
            super(x, y, 8, height, t("history.scroll"), 0);
        }

        @Override protected void updateMessage() {}

        @Override protected void applyValue() { scroll = (int) Math.round(value * maxScroll()); }

        void sync() {
            int max = maxScroll();
            scroll = Math.min(scroll, max);
            active = max > 0;
            value = active ? (double) scroll / max : 0;
        }

        private int thumb() {
            return !active ? height : Math.max(12, height * historyRows() / filteredHistory().size());
        }

        private void move(double mouseY) {
            value = Math.max(0, Math.min(1, (mouseY - getY() - thumb() / 2.0) / Math.max(1, height - thumb())));
            applyValue();
        }

        @Override public void onClick(double mx, double my) { move(my); }
        @Override protected void onDrag(double mx, double my, double dx, double dy) { move(my); }

        @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            panel(g, getX(), getY(), width, height, palette().background);
            int start = getY() + (int) Math.round(value * (height - thumb()));
            panel(g, getX() + 1, start, width - 2, thumb(), isHoveredOrFocused() && active ? palette().accent : palette().border);
        }
    }

    private GamblingButton button(int x, int y, int w, int h, Component label, boolean primary, Runnable action) {
        return addRenderableWidget(new GamblingButton(x, y, w, h, label, primary, button -> action.run()));
    }

    private GamblingButton raisedButton(int x, int y, int w, int h, Component label, Runnable action) {
        var button = button(x, y, w, h, label, false, action);
        button.raised();
        return button;
    }

    private static int quickOffset(int width, int count, int index) {
        int pitch = quickWidth(width, count) + 2;
        return (width + 2 - pitch * count) / 2 + index * pitch;
    }

    private static int quickWidth(int width, int count) { return (width + 2) / count - 2; }

    private final class BetAmountControl {
        private final GamblingButton[] quick = new GamblingButton[3];

        BetAmountControl(int x, int y, int width) { this(x, y, width, 15); }

        BetAmountControl(int x, int y, int width, int quickHeight) { this(x, y, width, quickHeight, wagerText); }

        BetAmountControl(int x, int y, int width, int quickHeight, String text) {
            wager = input(x, y, width, section == LOTTERY ? "lottery.price" : "stake", text);
            Component[] labels = {Component.literal("½"), Component.literal("2×"), t("max")};
            for (int i = 0; i < quick.length; i++) {
                int mode = i;
                quick[i] = raisedButton(x + quickOffset(width, 3, i), y + 21, quickWidth(width, 3),
                        quickHeight, labels[i], () -> change(mode));
                quick[i].setTooltip(Tooltip.create(labels[i]));
            }
        }

        private void change(int mode) {
            if (state == null || stakeLocked()) return;
            long max = panelWagerLimit();
            long minimum = minimumWager();
            if (max < minimum) return;
            long amount = number(wager);
            long next = mode == 0 ? amount / 2 : mode == 2 || amount > max / 2 ? max : amount * 2;
            wager.setValue(Long.toString(Math.max(minimum, Math.min(max, next))));
        }

        void refresh(boolean locked) {
            wager.setEditable(!locked);
            for (var button : quick) button.active = !locked && state != null && panelWagerLimit() >= minimumWager();
        }
    }

    private EditBox input(int x, int y, int w, String name, String text) {
        return input(x, y, w, name, text, false);
    }

    private EditBox input(int x, int y, int w, String name, String text, boolean multiplier) {
        EditBox box = new EditBox(font, x + 6, y + 5, w - 12, 9, t(name)) {
            private boolean editable = true;

            @Override public void setEditable(boolean editable) {
                this.editable = editable;
                super.setEditable(editable);
            }

            @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                var theme = palette();
                boolean invalid = editable && !getValue().isEmpty() && invalidInput(name, getValue());
                GamblingShapes.outline(g, x, y, w, 19, GamblingShapes.INPUT,
                        invalid ? theme.loss() : isFocused() ? theme.accent : theme.inputBorder(),
                        editable ? theme.input : mix(theme.input, theme.disabled(), .35f));
                setTextColor(theme.text);
                setTextColorUneditable(theme.secondaryText());
                super.renderWidget(new GamblingInputGraphics(g, theme, getValue().isEmpty()), mx, my, partial);
            }
        };
        box.setBordered(false);
        box.setMaxLength(multiplier ? 7 : 64);
        box.setFilter(value -> multiplier ? value.matches("[0-9.,]*") : GamblingRules.acceptsEmcInput(value));
        box.setHint(t(name));
        box.setTooltip(Tooltip.create(t(name)));
        box.setValue(text);
        box.setResponder(value -> {
            if (multiplier && !stakeLocked()) {
                int accepted = GamblingRules.parseCrashAutoTarget(value);
                if (accepted > 0) autoTarget().set(accepted);
            }
            updatePlay();
        });
        return addRenderableWidget(box);
    }

    private boolean invalidInput(String name, String value) {
        if (name.equals("auto.target")) return GamblingRules.parseCrashAutoTarget(value) < 0;
        long amount = GamblingRules.parseEmc(value);
        return switch (name) {
            case "mines.auto.count" -> amount < 1 || amount > GamblingRules.MINE_CELLS;
            case "target" -> amount <= number(wager) || state != null && amount > upgradeLimit(number(wager));
            default -> amount == 0 || state != null && (amount < minimumWager() || amount > panelWagerLimit());
        };
    }

    private int historyTop() { return y + (historyFilter == LOTTERY ? 102 : 83); }

    private GamblingCards.Box lotteryBoard() {
        int left = body + 8, top = y + 58;
        return new GamblingCards.Box(left, top, crashControlsX() - left - 6, bottom - top);
    }

    private int plinkoRows() {
        var lock = plinko.lock();
        return lock == null ? GamblingConfig.PLINKO_ROWS.get() : lock.getInt("rows");
    }

    private int plinkoDifficulty() {
        var lock = plinko.lock();
        return lock == null ? GamblingConfig.PLINKO_DIFFICULTY.get() : lock.getInt("difficulty");
    }

    private long plinkoLimit(int rows, int difficulty, boolean mass) {
        return state == null ? 0 : PlinkoRules.maximumStake(state.limits().max(), balanceTo,
                PlinkoState.reserved(state.plinko()), rows, difficulty, mass);
    }

    private boolean plinkoReady() {
        long now = Util.getMillis();
        return state != null && state.betReady() && state.limits().allows(PLINKO) && sent == 0 && closing == 0
                && !mineBoard().active() && !slotsView.active() && !lottery.active() && !running()
                && roundReveal.pending() == null && !casesView.locked(now) && !slotsView.locked(now) && !crashPlaying(now);
    }

    private void buildPlinko() {
        int left = crashControlsX() + 7, room = body + bodyWidth - 15 - left;
        var lock = plinko.lock();
        betAmount = new BetAmountControl(left, y + 70, room, 16, lock == null ? plinkoWagerText : Long.toString(lock.getLong("stake")));
        plinkoSlider = addRenderableWidget(new RowsSlider(left, y + 110, room));
        plinkoPrevious = raisedButton(left, y + 131, 18, 19, Component.literal("‹"), () -> changePlinkoDifficulty(-1));
        plinkoNext = raisedButton(left + room - 18, y + 131, 18, 19, Component.literal("›"), () -> changePlinkoDifficulty(1));
        plinkoMass = new GamblingButton(left, actionY() - 29, room, 26, PlinkoView.t("mass"), false,
                b -> openPlinkoPurchase(number(wager), plinkoRows(), plinkoDifficulty())) {
            @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                var p = palette();
                int fill = mix(p.card, PlinkoView.CORAL, active ? (isHoveredOrFocused() ? .54f : .37f) : .15f);
                GamblingShapes.rect(g, getX(), getY() + 3, width, height - 3, 5, mix(p.raisedDepth(), fill, .32f));
                GamblingShapes.outline(g, getX(), getY(), width, height - 3, 5, mix(p.border, PlinkoView.CORAL, .46f), fill);
                GamblingCards.text(g, font, getMessage(), getX() + width / 2, getY() + 3, width - 5, 1, p.text);
                GamblingCards.text(g, font, PlinkoView.t("cost_99"), getX() + width / 2, getY() + 13, width - 5, .82f, p.secondaryText());
            }
        };
        addRenderableWidget(plinkoMass);
        play = button(left, actionY(), room, ACTION_HEIGHT, PlinkoView.t("launch"), true,
                () -> sendPlinko(false, number(wager), plinkoRows(), plinkoDifficulty()));
        play.fitLabel();
        raisedButton(body + 8, bottom - 19, 39, 19, Component.literal("↶"), () -> openHistory(PLINKO))
                .setTooltip(Tooltip.create(t("history")));
    }

    private final class RowsSlider extends AbstractSliderButton {
        RowsSlider(int left, int top, int room) {
            super(left, top, room, 18, Component.empty(), (plinkoRows() - PlinkoRules.MIN_ROWS)
                    / (double) (PlinkoRules.MAX_ROWS - PlinkoRules.MIN_ROWS));
            updateMessage();
        }

        @Override protected void updateMessage() { setMessage(PlinkoView.t("rows", plinkoRows())); }

        @Override protected void applyValue() {
            if (stakeLocked()) return;
            GamblingConfig.PLINKO_ROWS.set(PlinkoRules.MIN_ROWS
                    + (int) Math.round(value * (PlinkoRules.MAX_ROWS - PlinkoRules.MIN_ROWS)));
            GamblingConfig.CLIENT_SPEC.save();
            updatePlay();
        }

        @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            renderCountSlider(g, getX(), getY(), width, height, getMessage(),
                    (plinkoRows() - PlinkoRules.MIN_ROWS) / (double) (PlinkoRules.MAX_ROWS - PlinkoRules.MIN_ROWS), active);
        }
    }

    private void renderCountSlider(GuiGraphics g, int left, int top, int room, int height,
                                   Component caption, double value, boolean active) {
        var p = palette();
        panel(g, left, top, room, height, p.card);
        int trackX = left + 8, trackY = top + height - 6, trackWidth = room - 16;
        int end = trackX + (int) Math.round(trackWidth * value);
        g.fill(trackX, trackY, trackX + trackWidth, trackY + 2, p.background);
        g.fill(trackX, trackY, end, trackY + 2, p.motionFill());
        panel(g, end - 3, trackY - 2, 7, 6, active ? p.accent : p.secondaryText());
        GamblingCards.text(g, font, caption, left + room / 2, top + 2, room - 4, 1, p.text);
    }

    private void changePlinkoDifficulty(int step) {
        if (stakeLocked()) return;
        int last = plinkoDifficulty(), next = last + step;
        if (!PlinkoRules.valid(plinkoRows(), next)) return;
        plinko.changeDifficulty(last, Util.getMillis());
        GamblingConfig.PLINKO_DIFFICULTY.set(next);
        GamblingConfig.CLIENT_SPEC.save();
        updatePlay();
    }

    private void updatePlinko(long now, boolean locked) {
        long stake = number(wager);
        play.active = plinkoReady() && plinko.canDrop(now) && stake >= minimumWager() && stake <= panelWagerLimit();
        plinkoMass.active = !locked && plinkoReady() && plinkoLimit(plinkoRows(), plinkoDifficulty(), true) >= minimumWager();
        plinkoSlider.active = !locked;
        plinkoSlider.updateMessage();
        plinkoPrevious.active = !locked && plinkoDifficulty() > 0;
        plinkoNext.active = !locked && plinkoDifficulty() + 1 < PlinkoRules.DIFFICULTIES;
    }

    private void sendPlinko(boolean mass, long stake, int rows, int difficulty) {
        long now = Util.getMillis();
        if (!plinkoReady() || !plinko.canDrop(now) || mass && plinko.busy(now) || minecraft.getConnection() == null
                || stake < minimumWager() || stake > plinkoLimit(rows, difficulty, mass)) return;
        sent = now;
        message = "";
        GamblingNetwork.request(new Request(mass ? PLINKO_MASS : PLINKO_DROP, menuId, state.token(), stake, 0,
                rows * PlinkoRules.DIFFICULTIES + difficulty));
        updatePlay();
    }

    private void drawPlinko(GuiGraphics g, int mx, int my, long now) {
        int left = body + 8, right = crashControlsX(), top = y + 58, room = body + bodyWidth - 15 - right - 7;
        insetPanel(g, right, top, room + 14, bottom - top, palette().background);
        draw(g, t("stake").getString(), right + 7, top + 2, palette().text, room);
        plinko.drawDifficulty(g, font, new GamblingCards.Box(right + 28, y + 131, room - 42, 19), plinkoDifficulty(), now);
        plinko.recent(g, font, new GamblingCards.Box(left, top, 39, bottom - top - 22), now);
        var field = new GamblingCards.Box(left + 44, top, right - left - 49, bottom - top);
        plinko.draw(g, font, field, visiblePlinkoBounds(field), plinkoRows(), plinkoDifficulty(), number(wager),
                plinkoPurchase == null && plinko.summary() == null ? mx : -1, my, now);
        long stake = number(wager);
        if (state != null && !stakeLocked() && !wager.getValue().isBlank() && (stake < minimumWager() || stake > panelWagerLimit())) {
            var reason = stake < minimumWager() ? PlinkoView.t("minimum", format(minimumWager()))
                    : PlinkoView.t("maximum", format(panelWagerLimit()));
            int reasonY = actionY() - 29 >= y + 164 ? y + 153 : y + 46;
            GamblingCards.text(g, font, reason, right + 7 + room / 2, reasonY, room, .9f, palette().loss());
        }
    }

    private GamblingCards.Box visiblePlinkoBounds(GamblingCards.Box box) {
        if (!compactViewport()) return box;
        int left = Math.max(box.x(), layout.x()), top = Math.max(box.y(), layout.y());
        int right = Math.min(box.x() + box.w(), layout.x() + layout.width());
        int lower = Math.min(box.y() + box.h(), layout.y() + layout.height());
        return new GamblingCards.Box(left, top, Math.max(0, right - left), Math.max(0, lower - top));
    }

    private GamblingCards.Box plinkoDialog() {
        if (plinkoPurchase == null && section == PLINKO)
            return new GamblingCards.Box(crashControlsX(), y + 58, body + bodyWidth - 8 - crashControlsX(), bottom - y - 58);
        return plinkoDialogForPurchase();
    }

    private void openPlinkoPurchase(long stake, int rows, int difficulty) {
        if (!plinkoReady() || plinko.busy(Util.getMillis())) return;
        purchaseRows = rows;
        purchaseDifficulty = difficulty;
        var box = plinkoDialogForPurchase();
        message = "";
        plinkoPurchase = new EditBox(font, box.x() + 13, box.y() + box.h() - 72, box.w() - 26, 10, t("stake"));
        plinkoPurchase.setBordered(false);
        plinkoPurchase.setMaxLength(64);
        plinkoPurchase.setFilter(GamblingRules::acceptsEmcInput);
        plinkoPurchase.setValue(stake > 0 ? Long.toString(stake) : "");
        plinkoPurchase.setFocused(false);
        plinkoPurchase.setResponder(value -> { if (sent == 0) message = ""; });
        setFocused(null);
        plinko.closeSummary();
    }

    private GamblingCards.Box plinkoDialogForPurchase() {
        int room = Math.min(256, width - 20), tall = Math.min(218, height - 16);
        return new GamblingCards.Box((width - room) / 2, (height - tall) / 2, room, tall);
    }

    private GamblingCards.Box plinkoConfirm(GamblingCards.Box box, boolean right) {
        int room = (box.w() - 19) / 2;
        return new GamblingCards.Box(box.x() + 7 + (right ? room + 5 : 0), box.y() + box.h() - 25, room, 19);
    }

    private GamblingCards.Box plinkoQuick(GamblingCards.Box box, int mode) {
        return GamblingCards.cell(new GamblingCards.Box(box.x() + 7, box.y() + box.h() - 60, box.w() - 14, 14), 3, 1, 3, mode);
    }

    private void plinkoDialogButton(GuiGraphics g, GamblingCards.Box box, Component label, int mx, int my, boolean active) {
        var p = palette();
        int fill = active ? mix(p.card, PlinkoView.CORAL, box.contains(mx, my) ? .65f : .36f) : p.disabled();
        GamblingShapes.outline(g, box.x(), box.y(), box.w(), box.h(), 5, p.border, fill);
        GamblingCards.text(g, font, label, box.center(), box.y() + (box.h() - 8) / 2, box.w() - 3, 1, active ? p.text : p.secondaryText());
    }

    private void drawPlinkoDialog(GuiGraphics g, int mx, int my, float partial, long now) {
        var p = palette();
        var box = plinkoDialog();
        int left = box.x() + 7, room = box.w() - 14, center = box.center(), floor = box.y() + box.h();
        g.pose().pushPose();
        g.pose().translate(0, 0, 670);
        boolean buying = plinkoPurchase != null;
        if (buying || section == HISTORY) g.fill(0, 0, width, height, 0xb0000000);
        GamblingShapes.outline(g, box.x(), box.y(), box.w(), box.h(), 8, mix(p.border, PlinkoView.CORAL, .65f), p.panel);
        if (buying) {
            GamblingCards.text(g, font, PlinkoView.t("mass"), center, box.y() + 9, room, 1.15f, p.text);
            GamblingCards.text(g, font, PlinkoView.t("mass_description"), center, floor - 103, room, .9f, p.secondaryText());
            PlinkoView.demo(g, new GamblingCards.Box(left, box.y() + 23, room, Math.max(20, box.h() - 133)), now, purchaseDifficulty);
            GamblingCards.text(g, font, t("stake"), center, floor - 89, room, .85f, p.text);
            plinkoPurchase.setX(left + 6);
            plinkoPurchase.setY(floor - 72);
            GamblingShapes.outline(g, left, floor - 77, room, 16, 5, plinkoPurchase.isFocused() ? p.accent : p.inputBorder(), p.input);
            plinkoPurchase.setTextColor(p.text);
            plinkoPurchase.render(g, mx, my, partial);
            for (int i = 0; i < 3; i++)
                plinkoDialogButton(g, plinkoQuick(box, i), i == 2 ? t("max") : Component.literal(i == 0 ? "½" : "2×"), mx, my, sent == 0);
            long stake = number(plinkoPurchase), limit = plinkoLimit(purchaseRows, purchaseDifficulty, true);
            boolean valid = state != null && stake >= minimumWager() && stake <= limit;
            var cost = BigInteger.valueOf(stake).multiply(BigInteger.valueOf(PlinkoRules.MASS_COST));
            var label = valid ? PlinkoView.t("cost", format(cost)) : state != null && stake < minimumWager()
                    ? PlinkoView.t("minimum", format(minimumWager())) : PlinkoView.t("maximum", format(limit));
            if (!message.isEmpty()) label = t("status." + message);
            GamblingCards.text(g, font, label, center, floor - 40, room, 1, valid && message.isEmpty() ? p.text : p.loss());
            plinkoDialogButton(g, plinkoConfirm(box, false), Component.translatable("gui.cancel"), mx, my, sent == 0);
            plinkoDialogButton(g, plinkoConfirm(box, true), Component.translatable("gui.yes"), mx, my, valid && plinkoReady());
        } else {
            var round = plinko.summary();
            long paid = round.getLong("payout"), cost = round.getLong("cost"), net = paid - cost;
            boolean mass = PlinkoState.mass(round);
            GamblingCards.text(g, font, PlinkoView.t(mass ? "mass" : "launch"), center, box.y() + 7, room, 1, p.text);
            GamblingCards.text(g, font, t("cases.payout_label"), center, box.y() + 21, room, .85f, p.secondaryText());
            GamblingCards.text(g, font, Component.literal(format(paid) + " EMC"), center, box.y() + 33, room, 1.45f, p.text);
            GamblingCards.text(g, font, PlinkoView.t("cost", format(cost)), center, box.y() + 50, room, .9f, p.secondaryText());
            GamblingCards.text(g, font, Component.literal(signed(BigInteger.valueOf(net)) + " EMC  ·  " + PlinkoView.ratio(paid, cost)),
                    center, box.y() + 62, room, 1, net > 0 ? p.winText() : net < 0 ? p.loss() : p.text);
            GamblingCards.text(g, font, PlinkoView.t("ball_count", round.getIntArray("paths").length), center, box.y() + 74, room, .85f, p.secondaryText());
            plinkoDialogButton(g, plinkoConfirm(box, false), Component.translatable("gui.done"), mx, my, true);
            if (mass) plinkoDialogButton(g, plinkoConfirm(box, true), PlinkoView.t("repeat"), mx, my, plinkoReady() && !plinko.busy(now));
            var bounds = section == HISTORY ? box : visiblePlinkoBounds(box);
            plinko.distribution(g, font, new GamblingCards.Box(left, box.y() + 86, room, Math.max(24, box.h() - 115)),
                    bounds, round, bounds.contains(mx, my) ? mx : -1, my, now);
        }
        g.pose().popPose();
    }

    private void clickPlinkoDialog(double mx, double my) {
        var box = plinkoDialog();
        if (plinkoPurchase == null) {
            if (plinkoConfirm(box, false).contains(mx, my)) plinko.closeSummary();
            else if (plinkoConfirm(box, true).contains(mx, my) && PlinkoState.mass(plinko.summary())) {
                var round = plinko.summary();
                if (section == HISTORY) select(PLINKO);
                if (section == PLINKO) openPlinkoPurchase(round.getLong("stake"), round.getInt("rows"), round.getInt("difficulty"));
            }
            return;
        }
        if (sent != 0) return;
        if (plinkoConfirm(box, false).contains(mx, my)) { plinkoPurchase = null; return; }
        if (plinkoConfirm(box, true).contains(mx, my)) {
            sendPlinko(true, number(plinkoPurchase), purchaseRows, purchaseDifficulty);
            return;
        }
        for (int i = 0; i < 3; i++) {
            if (!plinkoQuick(box, i).contains(mx, my)) continue;
            long max = plinkoLimit(purchaseRows, purchaseDifficulty, true), stake = number(plinkoPurchase);
            if (state != null && max >= minimumWager()) {
                long next = i == 0 ? Math.min(max, stake / 2) : i == 2 || stake > max / 2 ? max : stake * 2;
                plinkoPurchase.setValue(Long.toString(Math.max(minimumWager(), next)));
                message = "";
            }
            return;
        }
        plinkoPurchase.setFocused(plinkoPurchase.mouseClicked(mx, my, 0));
    }

    private void drawPlinkoStats(GuiGraphics g, int left, int top, int room, int mx, int my) {
        int columns = room >= 320 ? 3 : 2;
        int rows = 12 / columns;
        int available = bottom - top;
        int cardHeight = Math.max(32, Math.min(54, (available - 30 - rows * 6) / (rows + 1)));
        int content = (rows + 1) * cardHeight + rows * 6 + 30;
        detailsStatsMaxScroll = Math.max(0, content - available);
        detailsStatsScroll = Math.min(detailsStatsScroll, detailsStatsMaxScroll);
        int usable = room - (detailsStatsMaxScroll > 0 ? 8 : 0);
        g.enableScissor(left, top, left + usable, bottom);
        try {
            drawStatistics(g, left, top - detailsStatsScroll, usable, mx, my >= top && my < bottom ? my : -1,
                    columns, cardHeight);
        } finally {
            g.disableScissor();
        }
        drawStatsScrollbar(g, left + room - 5, top, bottom, content);
    }
    private void buildLottery() {
        int left = crashControlsX() + 7, room = body + bodyWidth - 15 - left;
        betAmount = new BetAmountControl(left, y + 70, room, 18, lottery.active() ? Long.toString(lottery.price()) : lotteryWagerText);
        int typeHeight = h < 240 ? 28 : 36;
        lotteryType = raisedButton(left, y + 111, room, typeHeight, LotteryView.t("type"),
            () -> lottery.open(LotteryView.Dialog.TYPES));
        lotteryType.fitLabel();
        lotteryPaytable = raisedButton(left, y + 113 + typeHeight, room, 18, LotteryView.t("paytable"),
            () -> lottery.open(LotteryView.Dialog.PAYTABLE));
        lotteryPaytable.fitLabel();
        lotteryAuto = raisedButton(left, actionY() - 20, room, 17, Component.empty(), lottery::toggleAuto);
        lotteryAuto.fitLabel();
        play = button(left, actionY(), room, ACTION_HEIGHT, LotteryView.t("buy"), true, () -> request(LOTTERY, lottery.type().ordinal()));
        play.fitLabel();
        lotteryPaytable.setTooltip(Tooltip.create(LotteryView.t("minimum",
            EmcFormatter.exact(state == null ? LotteryRules.MIN_PRICE : minimumWager()))));
    }

    private void tickLottery(long now) {
        boolean shown = section == LOTTERY && closing == 0;
        lottery.tick(now, shown);
        if (state == null || minecraft.getConnection() == null) return;
        if (lotterySent != 0 && now - lotterySent > 2200 && received > lotterySent) {
            lottery.retry();
            lottery.repeatTimedOut();
            lotterySent = 0;
            sent = 0;
        }
        if (sent == 0 && lotterySent == 0 && !running() && !mineBoard().active() && !slotsView.active()) {
            var stroke = lottery.nextStroke();
            if (stroke != null) {
                sendLottery(LOTTERY_SCRATCH, stroke.cell(), stroke.mask(), now);
            } else if (shown && lottery.nextAuto(now)) {
                sendLottery(LOTTERY_AUTO, 0, null, now);
            }
        }
        if (shown) updatePlay();
    }

    private void repeatLottery() {
        if (state == null || !state.limits().allows(LOTTERY) || sent != 0 || !state.betReady()
                || closing != 0 || minecraft.getConnection() == null) return;
        lottery.requestRepeat();
        sendLottery(LOTTERY_REBUY, 0, null, Util.getMillis());
    }

    private void sendLottery(int action, int cell, LotteryScratch mask, long now) {
        lotterySent = sent = now;
        message = "";
        GamblingNetwork.request(new Request(action, menuId, state.token(), 0, 0, cell, lottery.id(), mask));
    }

    private void buildSlots() {
        int left = crashControlsX() + 7, room = body + bodyWidth - 8 - left - 7;
        betAmount = new BetAmountControl(left, y + 71, room, 18);
        int row = y + 114, half = quickWidth(room, 2);
        slotsAutoButton = raisedButton(left, row, half, 16, Component.empty(), () -> {
            if (slotsView.auto()) slotsView.stopPaid();
            else slotsView.open(SlotsView.Dialog.AUTO);
            updatePlay();
        });
        slotsAutoButton.fitLabel();
        slotsBuyButton = raisedButton(left + room - half, row, half, 16, SlotsView.t("buy"),
                () -> { slotsView.stopPaid(); slotsView.open(SlotsView.Dialog.BUY); });
        slotsBuyButton.fitLabel();
        var paytable = raisedButton(left, row + 19, room, 16, SlotsView.t("paytable"),
                () -> slotsView.open(SlotsView.Dialog.PAYTABLE));
        paytable.fitLabel();
        paytable.setTooltip(Tooltip.create(SlotsView.t("paytable")));
        slotsBuyButton.setTooltip(Tooltip.create(SlotsView.t("buy")));
        slotsAutoButton.setTooltip(Tooltip.create(SlotsView.t("autoplay_tooltip")));
        int bottomRow = bottom - ACTION_INSET - SLOT_ACTION_HEIGHT;
        play = button(left, bottomRow, room - SLOT_ACTION_HEIGHT - 4, SLOT_ACTION_HEIGHT,
                SlotsView.t("spin"), true, this::spinSlots);
        play.fitLabel();
        slotsSpeed = button(left + room - SLOT_ACTION_HEIGHT, bottomRow, SLOT_ACTION_HEIGHT, SLOT_ACTION_HEIGHT,
                SlotsView.t("speed"), false, () -> { slotsView.speed = 1 - slotsView.speed; updateSlotsSpeed(); });
        slotsSpeed.lightning();
        updateSlotsSpeed();
    }

    private void updateSlotsSpeed() {
        boolean fast = slotsView.speed == 1;
        slotsSpeed.selected(fast);
        Component caption = SlotsView.t("speed_value", SlotsView.t(fast ? "instant" : "normal"),
                String.format(GamblingClient.locale(), fast ? "%.1f" : "%.0f", fast ? .5 : 1));
        slotsSpeed.setTooltip(Tooltip.create(caption));
        slotsSpeed.setMessage(caption);
    }

    private void spinSlots() {
        if (closing != 0 || Util.getMillis() - opened < TRANSITION) return;
        updatePlay();
        if (play == null || !play.active) return;
        if (slotsView.active()) {
            slotsView.continuing = true;
            request(SLOTS_NEXT, 0);
        } else startSlots();
    }

    private void startSlots() {
        if (slotsView.needsReset(number(wager), 0)) {
            slotsView.stop();
            slotsView.open(SlotsView.Dialog.RESET);
            return;
        }
        request(SLOTS, 0);
    }

    private void clickSlotsDialog(int action) {
        if (action < 0) request(SLOTS_ACK, 0);
        else request(SLOTS, action);
    }

    private void cancelSlotsDialog() {
        if (slotsView.cancelReset() && wager != null) wager.setValue(Long.toString(slotsView.progressWager()));
    }

    private int slotsStatsTop() { return y + (slotsStats.best ? 123 : 102); }

    private void drawSlotsStats(GuiGraphics g, int x, int w, int mx, int my) {
        var tooltip = slotsStats.draw(g, font, visible, x, slotsStatsTop(), w, bottom, mx, my);
        if (!tooltip.isEmpty()) setTooltipForNextRenderPass(tooltip.stream()
                .flatMap(row -> font.split(row, Math.min(256, width - 18)).stream()).toList(),
                DefaultTooltipPositioner.INSTANCE, false);
    }

    private static int gameBit(int game) { return 1 << (game - CRASH); }

    private boolean homeGameVisible(int game) { return (displayedGames & gameBit(game)) != 0; }

    private void updateGameAvailability(long now) {
        if (state == null) return;
        int enabled = state.limits().enabled();
        slotsView.paidControls(state.limits().allows(SLOTS));
        int paid = (running() ? gameBit(CRASH) : 0)
                | (mineBoard().active() ? gameBit(MINES) : 0)
                | (slotsView.active() ? gameBit(SLOTS) : 0)
                | (lottery.active() ? gameBit(LOTTERY) : 0)
                | (plinko.busy(now) || section == PLINKO && plinko.summary() != null ? gameBit(PLINKO) : 0);
        int visible = enabled | paid, continuation = paid & ~enabled;
        boolean changed = visible != displayedGames || continuation != displayedContinuation;
        displayedGames = visible;
        displayedContinuation = continuation;
        if (homeTarget != 0 && !homeGameVisible(homeTarget)) homeTarget = 0;
        if (homeInfoGame != 0 && !homeGameVisible(homeInfoGame)) homeInfoGame = 0;
        if (changed) {
            int previousY = navigation[section].getY();
            for (int i = CRASH; i <= PLINKO; i++) {
                navigation[i].visible = homeGameVisible(i);
                navigation[i].setY(navigationY(i));
            }
            int shift = navigation[section].getY() - previousY;
            if (!Float.isNaN(navIndicatorY)) navIndicatorY += shift;
            navIndicatorFrom += shift;
        }
        if (section >= CRASH && section <= PLINKO && !homeGameVisible(section)
                && sent == 0 && roundReveal.pending() == null && !crashPlaying(now)
                && (section != SLOTS || !slotsView.locked(now) && !slotsView.modal(now))
                && (section != LOTTERY || !lottery.busy(now))) {
            select(0);
        } else if (changed && section == 0) {
            rebuild();
        }
    }

    private void select(int index) {
        if (section == index || index >= CRASH && index <= PLINKO && !homeGameVisible(index)) return;
        homeInfoGame = 0;
        homeTarget = 0;
        if (section == LOTTERY) lottery.leave();
        if (section == PLINKO || section == HISTORY) plinko.leave();
        if (section == SLOTS) {
            slotsView.leave();
            stopCaseSpinSound();
        }
        if (section == CASES) casesView.leave();
        if (section == CASES || section == ROULETTE || section == UPGRADER) stopCaseSpinSound();
        mineAuto.stop();
        previousSection = section;
        navIndicatorFrom = Float.isNaN(navIndicatorY) ? navigation[section].getY() : navIndicatorY;
        section = index;
        if (section == PLINKO && state != null) plinko.accept(state.plinko(), received, true);
        scroll = 0;
        changed = Util.getMillis();
        rebuild();
        navigation[section].depress(changed);
    }

    private static long number(EditBox box) {
        return box == null ? 0 : GamblingRules.parseEmc(box.getValue());
    }

    private int crashControlsX() {
        return body + bodyWidth - 8 - layout.controls();
    }

    private long panelWagerLimit() {
        if (state == null) return 0;
        if (section == PLINKO) return plinkoLimit(plinkoRows(), plinkoDifficulty(), false);
        return GamblingWagers.maximum(state.limits(), section, wagerChoice(), balanceTo);
    }

    private int wagerChoice() {
        return switch (section) {
            case CASES -> caseDifficulty.ordinal();
            case MINES -> mineCount;
            case LOTTERY -> lottery.type().ordinal();
            default -> choice;
        };
    }

    private long minimumWager() {
        if (section == SLOTS) return Math.max(SlotsRules.MIN_WAGER, state.limits().min());
        return section == LOTTERY ? Math.max(LotteryRules.MIN_PRICE, state.limits().min()) : state.limits().min();
    }

    private boolean stakeLocked() {
        return section == PLINKO && plinko.busy(Util.getMillis()) || section == LOTTERY && lottery.active() || running() || mineBoard().active() || sent != 0 || roundReveal.pending() != null
                || slotsView.active() || slotsView.locked(Util.getMillis())
                || casesView.locked(Util.getMillis()) || crashPlaying(Util.getMillis());
    }

    private int autoY() { return bottom - (section == MINES ? 77 : 55); }

    private ForgeConfigSpec.BooleanValue autoEnabled() {
        return GamblingConfig.CRASH_AUTO;
    }

    private ForgeConfigSpec.IntValue autoTarget() {
        return GamblingConfig.CRASH_AUTO_TARGET;
    }

    private static String autoText(int target) {
        return BigDecimal.valueOf(target, 2).stripTrailingZeros().toPlainString();
    }

    private void buildAutoControls() {
        int left = body + 8, width = crashControlsX() - left - 6, top = autoY();
        int inset = left + 5, inner = width - 10;
        int inputWidth = Math.max(22, (inner - 12) / 2);
        int toggleWidth = inner - inputWidth - 12;
        autoToggle = raisedButton(inset, top + 13, toggleWidth, 17, t("auto"), () -> {
            var option = autoEnabled();
            option.set(!option.get());
            GamblingConfig.CLIENT_SPEC.save();
            updatePlay();
        });
        autoToggle.setTooltip(Tooltip.create(t("auto.hint")));
        autoField = input(inset + inner - inputWidth - 8, top + 12, inputWidth, "auto.target",
                autoDraft == null ? autoText(autoTarget().get()) : autoDraft, true);
        for (int i = 0; i < AUTO_PRESETS.length; i++) {
            int preset = AUTO_PRESETS[i];
            autoButtons[i] = raisedButton(inset + quickOffset(inner, 5, i), top + 33, quickWidth(inner, 5),
                    18, Component.literal(autoText(preset) + "×"), () -> {
                        autoField.setValue(autoText(preset));
                        GamblingConfig.CLIENT_SPEC.save();
                    });
        }
    }

    private void buildMineAutoControls() {
        int left = body + 13, width = crashControlsX() - left - 11, top = autoY();
        int toggleWidth = Math.min(51, width / 3);
        mineOpenToggle = raisedButton(left + width - toggleWidth, top + 4, toggleWidth, 15, t("auto.off"), () -> {
            mineOpenEnabled = !mineOpenEnabled;
            if (!mineOpenEnabled) mineAuto.stop();
            updatePlay();
        });
        int field = Math.max(23, width / 5);
        mineOpenField = input(left, top + 20, field, "mines.auto.count", mineOpenCount);
        mineOpenField.setMaxLength(2);
        mineOpenField.setFilter(text -> text.matches("[0-9]*"));
        mineOpenField.setResponder(text -> {
            mineOpenCount = text;
            updatePlay();
        });
        int presets = width - field - 3;
        for (int i = 0; i < MINE_PRESETS.length; i++) {
            int count = MINE_PRESETS[i];
            mineOpenPresets[i] = raisedButton(left + field + 3 + quickOffset(presets, 4, i), top + 21,
                    quickWidth(presets, 4), 17, Component.literal(Integer.toString(count)),
                    () -> mineOpenField.setValue(Integer.toString(count)));
        }
        for (int i = 0; i < MINE_SPEEDS.length; i++) {
            int index = i;
            mineOpenSpeeds[i] = raisedButton(left + quickOffset(width, 3, i), top + 41, quickWidth(width, 3), 15,
                    t("mines.auto." + MINE_SPEEDS[i]), () -> { mineOpenSpeed = index; updatePlay(); });
        }
        mineOpenAction = button(left, top + 59, width, 16, t("mines.auto.open", 0), true, () -> {
            if (mineAuto.active()) mineAuto.stop();
            else {
                var board = mineBoard();
                if (board.active() && sent == 0 && mineOpenEnabled) {
                    mineAuto.start(mineOpenAmount(), closedCells(board), MINE_INTERVALS[mineOpenSpeed], Util.getMillis());
                }
            }
            updatePlay();
        });
        mineOpenAction.fitLabel();
    }

    private static int closedCells(MineBoard board) {
        return GamblingRules.MINE_CELLS - Integer.bitCount(board.revealed());
    }

    private int mineOpenAmount() {
        if (mineOpenCount.isEmpty()) return 0;
        return Math.min(25, Integer.parseInt(mineOpenCount));
    }

    private void tickMineAuto(long now) {
        if (section != MINES || closing != 0 || !mineOpenEnabled || state == null || !state.mines().active()) {
            mineAuto.stop();
            return;
        }
        if (sent != 0 || roundReveal.pending() != null || now < mineVisualReadyAt) return;
        int cell = mineAuto.next(state.mines().revealed(), now, ThreadLocalRandom.current());
        if (cell >= 0) request(MINE_REVEAL, cell);
    }

    private void applyChance(int index) {
        long amount = GamblingRules.upgradeTarget(number(wager), CHANCES[index], state.limits().rtp());
        if (amount == 0) return;
        selectedChance = index;
        target.setValue(Long.toString(amount));
    }

    private void applyUpgradePreset(int multiplier) {
        long stake = number(wager);
        if (!stakeLocked() && stake > 0 && stake < Long.MAX_VALUE) {
            selectedChance = -1;
            target.setValue(Long.toString(GamblingRules.cappedPayout(stake, multiplier, 10)));
        }
    }

    private void request(int action) {
        request(action, action == MINES ? mineCount : choice);
    }

    private void request(int action, int selection) {
        long now = Util.getMillis();
        if (closing != 0 || minecraft.getConnection() == null) return;
        if (action != STATUS && (state == null || sent != 0 || roundReveal.pending() != null
                || casesView.locked(now) || crashPlaying(now) || slotsView.locked(now))) return;
        if (action >= CRASH && action <= LOTTERY && !state.limits().allows(action)) return;
        if (action == SLOTS_QUOTE && !state.limits().allows(SLOTS)) return;
        if (action == LOTTERY && (section != LOTTERY || play == null || !play.active || lottery.active())) return;
        if (action >= CRASH && action <= SLOTS_NEXT && action != CASH_OUT && action != MINE_REVEAL
                && action != MINE_CASH_OUT && !state.betReady()) return;
        long chosen = action == UPGRADER ? number(target) : action == SLOTS_QUOTE && slotsView.repeatPurchase() ? 1 : 0;
        long stake = action == SLOTS_QUOTE || action == SLOTS && slotsView.confirmingBuy()
            ? slotsView.quotedWager() : number(wager);
        if (action == CRASH) {
            chosen = autoEnabled().get() ? GamblingRules.parseCrashAutoTarget(autoField.getValue()) : 0;
            if (!GamblingRules.validAutoTarget(chosen)) return;
            GamblingConfig.CLIENT_SPEC.save();
        }
        UUID mineRound = EMPTY;
        if (action == MINE_RANDOM) {
            MineBoard board = mineBoard();
            if (section != MINES || !canOpenMine(board) || EMPTY.equals(board.roundId())
                    || closedCells(board) == 0 || caseDrops) return;
            mineRound = board.roundId();
        }
        if (action == CASES) requestedCaseDuration = animationDuration(CASES);
        if (action == ROULETTE) rouletteDuration = animationDuration(ROULETTE);
        if (action == UPGRADER) upgradeDuration = animationDuration(UPGRADER);
        if (action == MINE_CASH_OUT) mineAuto.stop();
        if (action == ROULETTE) {
            rouletteHiddenAt = now;
        }
        if (action == STATUS) polled = now;
        else {
            sent = now;
            message = "";
        }
        if (action == UPGRADER) {
            upgradeChanceAtBet = GamblingRules.upgradeChance(number(wager), number(target), state.limits().rtp());
        }
        GamblingNetwork.request(new Request(action, menuId, state == null ? EMPTY : state.token(),
                stake, chosen, selection, mineRound));
        updatePlay();
    }

    void accept(State incoming) {
        if (incoming.menu() != menuId || closing != 0 && !lottery.hasQueuedStroke()) return;
        long now = Util.getMillis();
        State previous = state;
        if (previous != null && incoming.played() < previous.played()) return;
        boolean backgroundPlinko = incoming.status().equals("plinko_result");
        plinko.accept(incoming.plinko(), now, section == PLINKO && closing == 0);
        int plinkoWin = plinko.takeBigWin();
        if (plinkoWin > 0) bigWinParticles.start(now, plinkoWin);
        boolean lotteryReply = !incoming.status().equals("ready") && !backgroundPlinko;
        if (lotteryReply) lotterySent = 0;
        lottery.accept(incoming.lottery(), incoming.status(), section == LOTTERY && closing == 0, now);
        boolean slotsAction = incoming.status().equals("slots_rolled") || incoming.status().equals("slots_bought");
        if (section == SLOTS && sent != 0 && !slotsAction && !backgroundPlinko && !List.of("ready", "slots_ack", "slots_quote").contains(incoming.status()))
            slotsView.stop();
        slotsView.accept(incoming.slots(), section == SLOTS && slotsAction, now);
        if (section == SLOTS && !backgroundPlinko) slotsView.purchaseReply(incoming.status());
        if (incoming.crashTime() >= 0 && (previous == null || previous.crashTime() < 0)) {
            crashPlayback = null;
            crashFrame = 0;
        }
        Result latest = incoming.history().isEmpty() ? null : incoming.history().get(0);
        if (previous == null) {
            roundReveal.sync(incoming.history());
            casesView.show(lastResult(incoming, CASES));
            var previousSpin = lastResult(incoming, ROULETTE);
            if (previousSpin != null) {
                rouletteOutcome = previousSpin.detail();
                rouletteCard = previousSpin;
            }
        } else if (latest != null && latest.game() != LOTTERY && latest.game() != PLINKO && roundReveal.pending() == null
                && (previous.history().isEmpty() || !latest.id().equals(previous.history().get(0).id()))) {
            stageResult(latest, now);
        }
        if (!incoming.status().equals("ready") && !backgroundPlinko) {
            sent = 0;
            message = List.of("wait", "open_gui", "plinko_started").contains(incoming.status()) ? "" : incoming.status();
            if (rouletteHiddenAt != 0 && !spinning(now) && roundReveal.pending() == null
                    && !List.of("result", "running", "slots_rolled", "slots_bought", "slots_ack",
                "lottery_bought", "lottery_scratch", "lottery_result").contains(message)) rouletteHiddenAt = 0;
        }
        if (incoming.status().equals("plinko_started")) plinkoPurchase = null;
        if (section == PLINKO && plinko.lock() != null && wager != null) wager.setValue(Long.toString(plinko.lock().getLong("stake")));
        boolean rejected = !backgroundPlinko && !List.of("ready", "running", "result").contains(incoming.status());
        mineAuto.confirm(incoming.mines().active(), incoming.mines().revealed(), rejected, now);
        state = incoming;
        if (section == LOTTERY && wager != null && lottery.active() && number(wager) != lottery.price()) {
            wager.setValue(Long.toString(lottery.price()));
        }
        if (section == SLOTS && wager != null && slotsView.active() && number(wager) != incoming.slots().getLong("wager")) {
            wager.setValue(Long.toString(incoming.slots().getLong("wager")));
        }
        if (incoming.mines().active()) mineCount = incoming.mines().count();
        received = now;
        if (roundReveal.pending() == null) present(incoming, now);
        else revealIfReady(now);
        updateGameAvailability(now);
        updatePlay();
    }

    private void stageResult(Result result, long now) {

        int duration = switch (result.game()) {
            case ROULETTE -> rouletteDuration;
            case UPGRADER -> upgradeDuration;
            case CASES -> requestedCaseDuration == 0 ? animationDuration(CASES) : requestedCaseDuration;
            case SLOTS -> (int) slotsView.delay(now);
            case CRASH -> 0;
            default -> 180;
        };
        if (!roundReveal.stage(result, now + duration)) return;
        if (result.game() == CASES) {
            casesView.start(result, now, duration);
            requestedCaseDuration = 0;
        }
        if (result.game() == CRASH) {
            crashPlayback = result.crashCashout() && result.finalCrash() >= result.detail()
                    ? CrashPlayback.begin(now, section == CRASH && crashFrame != 0 ? crashVisual : result.detail(),
                            result.finalCrash()) : null;
        }
        if (result.game() == ROULETTE) {
            if (rouletteHiddenAt == 0) rouletteHiddenAt = now;
            rouletteStart = Math.max(0, rouletteOutcome);
            rouletteOutcome = result.detail();
            rouletteTravel = ROULETTE_POCKETS + Math.floorMod(rouletteOutcome - rouletteStart, ROULETTE_POCKETS);
            rouletteSpinAt = now;
            rouletteSoundStep = rouletteStart;
        }
        if (result.game() == UPGRADER) {
            if (result.detail() >= 2) upgradeChanceAtBet = (result.detail() - 2) / 1_000_000.0;
            double fraction = ThreadLocalRandom.current().nextDouble(0.12, 0.88);
            upgradeWon = result.payout() > 0;
            double position = upgradeWon ? upgradeChanceAtBet * fraction
                    : upgradeChanceAtBet + (1 - upgradeChanceAtBet) * fraction;
            spinFrom = dialPointer;
            double delta = (0.5 - upgradeChanceAtBet / 2 + position) - spinFrom;
            spinTo = spinFrom + 2 + delta - Math.floor(delta);
            upgradeSpinAt = now;
            upgradeSoundStep = (int) Math.floor(spinFrom * GamblingPlots.DIAL_MARKS);
        }
    }

    private void present(State snapshot, long now) {
        BigInteger balance = new BigInteger(snapshot.balance());
        if (visible == null || !balance.equals(balanceTo)) {
            balanceFrom = visible == null ? balance : animatedBalance(now);
            balanceTo = balance;
            balanceAt = now;
        }
        roundHistory.accept(visible, snapshot, now);
        if (section == MINES && mineBoard().active()) {
            int newlyRevealed = snapshot.mines().revealed() & ~mineBoard().revealed();
            if (newlyRevealed != 0) mineVisualReadyAt = now + MineAutoOpen.TILE_ANIMATION_MS;
            for (int i = 0; i < mineTiles.length; i++) {
                if ((newlyRevealed & (1 << i)) != 0) mineTiles[i].pulse(now, MineAutoOpen.TILE_ANIMATION_MS);
            }
            if (snapshot.mines().exploded() >= 0) mineTiles[snapshot.mines().exploded()].pulse(now, MineAutoOpen.TILE_ANIMATION_MS);
        }
        visible = snapshot;
        historyByTime = snapshot.history().stream().sorted(Comparator.comparingLong(Result::completedAt).reversed()).toList();
        lastCrash = lastResult(snapshot, CRASH);
        if (historySlider != null) historySlider.sync();
    }

    private void revealIfReady(long now) {
        if (closing != 0) return;
        var result = roundReveal.reveal(now, true);
        if (result == null) return;
        if (result.game() == CASES) stopCaseSpinSound();
        playResultSound(result);
        if (result.game() != SLOTS && GamblingSounds.isBigWin(result.wager(), result.payout())) bigWinParticles.start(now);
        present(state, now);
        resultGlow.start(result, now);
        if (result.game() == ROULETTE) {
            rouletteCard = result;
            rouletteShownAt = now;
            rouletteHiddenAt = 0;
        }
        updatePlay();
    }

    private void playResultSound(Result result) {
        if (closing != 0 || !GamblingConfig.RESULT_SOUNDS.get() || GamblingConfig.RESULT_VOLUME.get() == 0) return;
        var sound = GamblingSounds.result(result.wager(), result.payout());
        if (sound == null || result.game() == SLOTS && sound == GamblingSounds.LOSE) return;
        stopResultSound();
        resultSound = SimpleSoundInstance.forUI(sound.get(), 1, GamblingConfig.RESULT_VOLUME.get() / 100f);
        minecraft.getSoundManager().play(resultSound);
    }

    private void stopResultSound() {
        if (resultSound == null) return;
        minecraft.getSoundManager().stop(resultSound);
        resultSound = null;
    }

    private void playCaseSpinSound(long now) { playCaseSpinSound(now, 1); }

    private void playCaseSpinSound(long now, float gain) {
        int volume = GamblingConfig.RESULT_VOLUME.get();
        if (closing != 0 || section == SLOTS && !GamblingConfig.CASES_SPIN_SOUND.get() || volume == 0
                || caseSpinSoundAt >= 0 && now - caseSpinSoundAt < CASE_SPIN_SOUND_INTERVAL_MS) return;
        stopCaseSpinSound();
        caseSpinSoundAt = now;
        caseSpinSound = SimpleSoundInstance.forUI(GamblingSounds.SPIN.get(), 1, volume / 100f * .65f * gain);
        minecraft.getSoundManager().play(caseSpinSound);
    }

    private void stopCaseSpinSound() {
        if (caseSpinSound == null) return;
        minecraft.getSoundManager().stop(caseSpinSound);
        caseSpinSound = null;
    }

    private boolean running() { return state != null && state.crashTime() >= 0; }

    private boolean crashPlaying(long now) { return crashPlayback != null && crashPlayback.playing(now); }

    private String betButtonText(String defaultKey) {
        return state != null && state.limits().allows(section) && !running() && !mineBoard().active()
                && (!state.betReady() || crashPlaying(Util.getMillis())) ? "bet.waiting" : defaultKey;
    }

    private static Result lastResult(State snapshot, int game) {
        return snapshot.history().stream().filter(result -> result.game() == game).findFirst().orElse(null);
    }

    private boolean spinning(long now) {
        return rouletteSpinAt != 0 && now - rouletteSpinAt < rouletteDuration;
    }

    private boolean upgradeSpinning(long now) {
        return upgradeSpinAt != 0 && now - upgradeSpinAt < upgradeDuration;
    }

    private long upgradeLimit(long stake) {
        return GamblingRules.upgradePayoutLimit(stake, state.limits().rtp());
    }

    private void updatePlay() {
        if (play == null) return;
        boolean locked = stakeLocked();
        long now = Util.getMillis();
        if (betAmount != null) betAmount.refresh(locked);
        if (animationSpeed != null) animationSpeed.active = !locked;
        if (section == PLINKO) { updatePlinko(now, locked); return; }
        if (section == LOTTERY) {
            boolean available = state != null && state.betReady() && sent == 0 && !locked && !lottery.busy(now)
                && state.limits().allows(LOTTERY) && closing == 0;
            long price = number(wager);
            play.active = available && price >= minimumWager() && price <= panelWagerLimit();
            play.setMessage(LotteryView.t(lottery.played() ? "buy_again" : "buy"));
            lotteryType.setMessage(LotteryView.name(lottery.type()));
            lotteryType.active = !lottery.active() && !lottery.busy(now) && sent == 0;
            lotteryType.setTooltip(Tooltip.create(LotteryView.t("type")));
            lotteryAuto.active = lottery.automatic() || lottery.active() && !lottery.busy(now);
            lotteryAuto.setMessage(LotteryView.t(lottery.automatic() ? "stop" :
                lottery.type() == LotteryRules.Type.LUCKY ? "scratch_all" : "random"));
            lotteryPaytable.active = !lottery.automatic() && !lottery.busy(now);
            return;
        }
        if (section == SLOTS) {
            boolean available = state != null && state.betReady() && (state.limits().allows(SLOTS) || slotsView.active())
                    && sent == 0 && !running() && !mineBoard().active() && roundReveal.pending() == null
                    && !slotsView.locked(now) && !slotsView.modal(now) && (slotsView.active() || !lottery.active());
            play.active = available && (slotsView.active() || number(wager) >= minimumWager() && number(wager) <= panelWagerLimit());
            play.setMessage(SlotsView.t(slotsView.active() ? "resume" : "spin"));
            slotsAutoButton.active = slotsView.auto() || available && !slotsView.active();
            slotsAutoButton.setMessage(slotsView.auto()
                    ? Component.literal("↻ " + (slotsView.autoRemaining < 0 ? "∞" : slotsView.autoRemaining))
                    : SlotsView.t("auto"));
            slotsBuyButton.active = available && !slotsView.active();
            slotsSpeed.active = !slotsView.locked(now) && !slotsView.modal(now) && sent == 0;
            return;
        }
        boolean canSkipCrash = section == CRASH && crashPlaying(now);
        crashSkipButton = canSkipCrash;
        play.active = canSkipCrash || state != null && !slotsView.active() && !slotsView.locked(now) && roundReveal.pending() == null && sent == 0 && !casesView.locked(now)
                && !crashPlaying(now)
                && (section == CRASH && running()
                || state.betReady() && !running() && !mineBoard().active() && state.limits().allows(section));
        if (play.active && state != null && !running() && !mineBoard().active() && !canSkipCrash) {
            long stake = number(wager);
            play.active = stake >= minimumWager() && stake <= panelWagerLimit();
        }
        play.setMessage(t(canSkipCrash ? "crash.skip" : section == CRASH && running() ? "cashout"
                : betButtonText(section == CASES ? "cases.open" : "play")));
        if (autoField != null) {
            boolean enabled = autoEnabled().get();
            boolean canChange = !locked && state != null;
            int selected = GamblingRules.parseCrashAutoTarget(autoField.getValue());
            autoToggle.active = canChange;
            autoToggle.selected(enabled);
            autoToggle.setMessage(t(enabled ? "auto.on" : "auto.off"));
            autoField.setEditable(canChange && enabled);
            for (int i = 0; i < autoButtons.length; i++) {
                autoButtons[i].active = canChange && enabled;
                autoButtons[i].selected(enabled && selected == AUTO_PRESETS[i]);
            }
            if (!canSkipCrash && !locked && enabled && state != null
                    && selected <= 0) {
                play.active = false;
                play.setTooltip(Tooltip.create(t("status.auto")));
            } else play.setTooltip(null);
        }
        if (section == MINES) {
            updateMines();
            return;
        }
        if (section == CASES) {
            for (int i = 0; i < caseChoices.length; i++) {
                caseChoices[i].active = !locked;
                caseChoices[i].selected(i == caseDifficulty.ordinal());
            }
            if (state != null) {
                long stake = number(wager);
                play.active &= stake >= minimumWager();
            }
            return;
        }
        if (section == ROULETTE) {
            for (int i = 0; i < rouletteChoices.length; i++) {
                rouletteChoices[i].active = !locked;
                rouletteChoices[i].selected(choice == i);
            }
            if (spinning(Util.getMillis())) play.active = false;
        }
        if (section == UPGRADER) {
            target.setEditable(!locked);
            for (var preset : upgradeButtons) preset.active = !locked;
            long stake = number(wager), payout = number(target);
            int match = -1;
            for (int i = 0; i < CHANCES.length; i++) {
                long preset = state == null ? 0 : GamblingRules.upgradeTarget(stake, CHANCES[i], state.limits().rtp());
                chanceButtons[i].active = !locked && preset > 0;
                if (preset > 0 && payout == preset && (match < 0 || i == selectedChance)) match = i;
            }
            selectedChance = match;
            for (int i = 0; i < CHANCES.length; i++) chanceButtons[i].selected(i == match);
        }
        if (section == UPGRADER && state != null) {
            long stake = number(wager), payout = number(target);
            play.active &= payout > stake && payout <= upgradeLimit(stake);
            play.active &= !upgradeSpinning(Util.getMillis());
        }
    }

    private boolean canOpenMine(MineBoard board) {
        return board.active() && !mineAuto.active() && roundReveal.pending() == null && sent == 0;
    }

    private void updateMines() {
        MineBoard board = mineBoard();
        mineSlider.active = !stakeLocked();
        if (board.active()) mineSlider.sync();
        if (board.active()) play.active = roundReveal.pending() == null && sent == 0 && board.revealed() != 0;
        String multiplier = board.wager() == 0 || board.active() && board.revealed() == 0
                ? "1.00×" : String.format(Locale.ROOT, "%.2f×", (double) board.payout() / board.wager());
        play.setMessage(board.active() ? t("mines.take", multiplier) : t(betButtonText("play")));
        if (board.active()) play.setTooltip(Tooltip.create(t(board.revealed() != 0 ? "cashout" : "status.mine_pick")));
        for (int i = 0; i < mineTiles.length; i++) {
            boolean safe = (board.revealed() & (1 << i)) != 0;
            boolean exploded = board.exploded() == i;
            boolean mine = (board.visibleMines() & (1 << i)) != 0;
            GamblingButton tile = mineTiles[i];
            tile.active = canOpenMine(board) && !safe;
            tile.setMessage(Component.literal(safe ? "+" : exploded ? "!" : mine ? "×" : ""));
            tile.setTileColor(safe ? palette().safeTile() : exploded ? palette().explodedTile() : mine ? palette().mineTile() : palette().raised());
        }
        mineRandomButton.active = canOpenMine(board) && !EMPTY.equals(board.roundId()) && closedCells(board) > 0
                && !caseDrops;
        boolean busy = mineAuto.active();
        int amount = board.active() ? Math.min(mineOpenAmount(), closedCells(board)) : mineOpenAmount();
        mineOpenToggle.setMessage(t(mineOpenEnabled ? "auto.on" : "auto.off"));
        mineOpenToggle.selected(mineOpenEnabled);
        mineOpenField.setEditable(mineOpenEnabled && !busy);
        for (int i = 0; i < mineOpenPresets.length; i++) {
            mineOpenPresets[i].active = mineOpenEnabled && !busy;
            mineOpenPresets[i].selected(mineOpenEnabled && mineOpenAmount() == MINE_PRESETS[i]);
        }
        for (int i = 0; i < mineOpenSpeeds.length; i++) {
            mineOpenSpeeds[i].active = mineOpenEnabled && !busy;
            mineOpenSpeeds[i].selected(mineOpenEnabled && mineOpenSpeed == i);
        }
        mineOpenAction.active = busy || mineOpenEnabled && board.active() && amount > 0
                && sent == 0 && roundReveal.pending() == null;
        mineOpenAction.setMessage(busy ? t("mines.auto.stop") : t("mines.auto.open", amount));
    }

    @Override
    public void tick() {
        long now = Util.getMillis();
        if (minecraft.player == null || minecraft.player.containerMenu != (parent == null ? minecraft.player.inventoryMenu : parent.getMenu())) {
            minecraft.setScreen(null);
            return;
        }
        if (section == 0 && closing == 0 && homeTarget != 0 && now >= homeSelectAt) select(homeTarget);
        revealIfReady(now);
        if (now - polled >= (sent != 0 && now - sent > 2000 ? 250 : running() ? 350 : 1000)) request(STATUS);
        updateGameAvailability(now);
        tickMineAuto(now);
        tickLottery(now);
        if (section == PLINKO) {
            if (plinkoPurchase != null) plinkoPurchase.tick();
            updatePlay();
        }
        if (section == SLOTS && closing == 0) {
            slotsView.tick(now);
            if (slotsView.wantsQuote() && state != null && state.limits().allows(SLOTS) && state.betReady() && sent == 0
                    && roundReveal.pending() == null && !slotsView.locked(now)
                    && !casesView.locked(now) && !crashPlaying(now) && minecraft.getConnection() != null) {
                slotsView.quoteSent();
                request(SLOTS_QUOTE, slotsView.buy);
            }
            updatePlay();
            if (slotsView.reels(now) && now >= slotsSoundAt) {
                playCaseSpinSound(now, .65f);
                slotsSoundPlaying = true;
                slotsSoundAt = now + 180;
            } else if (slotsSoundPlaying && !slotsView.reels(now)) {
                stopCaseSpinSound();
                slotsSoundPlaying = false;
            }
            if (play != null && play.active && !slotsView.modal(now)) {
                if (slotsView.active() && slotsView.continuing) request(SLOTS_NEXT, 0);
                else if (!slotsView.active() && slotsView.auto()) startSlots();
            }
        }
        boolean caseLocked = casesView.locked(now);
        if (caseWasLocked != caseLocked) {
            caseWasLocked = caseLocked;
            updatePlay();
        }
        boolean crashLocked = crashPlaying(now);
        if (crashPlaybackWasLocked != crashLocked) {
            crashPlaybackWasLocked = crashLocked;
            updatePlay();
        }
        if (rouletteSpinAt != 0 && !spinning(now)) {
            if (now - rouletteSpinAt >= rouletteDuration) rouletteSpinAt = 0;
            updatePlay();
        }
        if (upgradeSpinAt != 0 && !upgradeSpinning(now)) {
            if (now - upgradeSpinAt >= (upgradeDuration + UPGRADE_RESULT_HOLD)) upgradeSpinAt = 0;
            updatePlay();
        }
        if (wager != null) wager.tick();
        if (target != null) target.tick();
        if (autoField != null) autoField.tick();
        if (mineOpenField != null) mineOpenField.tick();
    }

    @Override
    public void resize(net.minecraft.client.Minecraft client, int width, int height) {
        lottery.release();
        var focus = getFocused();
        int input = focus == wager && wager != null ? 1 : focus == target && target != null ? 2
                : focus == autoField && autoField != null ? 3 : focus == mineOpenField && mineOpenField != null ? 4 : 0;
        int cursor = input == 0 ? 0 : ((EditBox) focus).getCursorPosition();
        var previousTiles = section == MINES ? mineTiles.clone() : null;
        if (parent != null) parent.resize(client, width, height);
        super.resize(client, width, height);
        if (previousTiles != null) {
            for (int i = 0; i < mineTiles.length; i++) mineTiles[i].copyPulse(previousTiles[i]);
        }
        EditBox restored = switch (input) {
            case 1 -> wager; case 2 -> target; case 3 -> autoField; case 4 -> mineOpenField; default -> null;
        };
        if (restored != null && restored.isActive()) {
            setFocused(restored);
            restored.setCursorPosition(cursor);
            restored.setHighlightPos(cursor);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        tooltipLines = List.of();
        casesTooltip = null;
        tooltipFromFocus = false;
        long now = Util.getMillis();
        balanceHovered = false;
        animateLayout(now);
        revealIfReady(now);
        if (parent != null) parent.render(g, -10, -10, partial);
        boolean anim = true;
        double progress = !anim ? (closing == 0 ? 1 : 0) : closing == 0
                ? ease((now - opened) / (double) TRANSITION)
                : 1 - ease((now - closing) / (double) TRANSITION);
        if (closing != 0 && progress == 0) {
            if (lottery.hasQueuedStroke() && now - closing < 1800) return;
            minecraft.setScreen(parent);
            return;
        }

        g.pose().pushPose();
        g.pose().translate(0, 0, 500);
        g.fill(0, 0, width, height, (int)(180 * progress) << 24);
        boolean clip = compactViewport();
        if (clip) g.enableScissor(layout.x(), layout.y(), layout.x() + layout.width(), layout.y() + layout.height());
        else {
            g.pose().translate(width / 2f, height / 2f, 0);
            float scale = (float)(0.96 + 0.04 * progress);
            g.pose().scale(scale, scale, 1);
            g.pose().translate(-width / 2f, -height / 2f, 0);
        }
        int hoverX = !clip || insideViewport(mx, my) ? mx : -1;
        int hoverY = hoverX == -1 ? -1 : my;
        try {
            drawWindow(g, homeInfoGame == 0 ? hoverX : -1, homeInfoGame == 0 ? hoverY : -1, partial, now, anim, progress);
        } finally {
            if (clip) g.disableScissor();
            g.pose().popPose();
        }
        if (homeInfoGame != 0) {
            flushOverlay(g);
            drawHomeInformation(g, mx, my);
            return;
        }
        if (plinkoPurchase != null || plinko.summary() != null && (section == PLINKO || section == HISTORY)) {
            flushOverlay(g);
            drawPlinkoDialog(g, mx, my, partial, now);
            return;
        }
        if (caseDrops) {
            flushOverlay(g);
            casesTooltip = casesView.drawDrops(g, font, width, height, mx, my, now);
            tooltipLines = List.of();
        }
        if (lottery.modal()) {
            flushOverlay(g);
            lottery.drawDialog(g, font, width, height, mx, my, now,
                state == null ? LotteryRules.MIN_PRICE : Math.max(LotteryRules.MIN_PRICE, state.limits().min()),
                state != null && state.limits().allows(LOTTERY));
        } else if (section == SLOTS && slotsView.modal(now)) {
            flushOverlay(g);
            slotsView.drawDialog(g, font, width, height, mx, my, number(wager), now);
        } else if (casesTooltip != null || !tooltipLines.isEmpty()) drawTooltip(g, mx, my);
    }

    private void drawWindow(GuiGraphics g, int mx, int my, float partial, long now, boolean anim, double progress) {
        int fade = (int)(255 * progress) << 24;
        bigWinParticles.draw(g, now, x, y, w, h, width, height, progress);
        if (section == SLOTS) slotsView.perimeter(g,x,y,w,h,now);
        if (section == LOTTERY) lottery.perimeter(g, x, y, w, h, now);
        GamblingShapes.rect(g, x + 2, y + 3, w, h, GamblingShapes.WINDOW,
                GamblingMesh.alpha(palette().shadow(), (int)(palette().shadowOpacity() * progress)));
        GamblingShapes.rect(g, x, y, w, h, GamblingShapes.WINDOW, (palette().background & 0xFFFFFF) | fade);
        panel(g, x + GAP, y + 34, side, h - 42, (palette().sidebar() & 0xFFFFFF) | fade);
        panel(g, body, y + 34, bodyWidth, h - 42, (palette().panel & 0xFFFFFF) | fade);
        if (progress > 0.30) {
            drawHeader(g, mx, my, now);
            int divider = y + h - 16 - 3 * navigationHeight();
            g.hLine(x + GAP + 8, x + GAP + side - 8, divider, palette().border);
            drawContent(g, now, anim, mx, my);
            if (section >= CRASH && section <= CASES) {
                int barLeft = body + 13 + font.width(t(SECTIONS[section]));
                int barWidth = body + bodyWidth - 30 - barLeft;
                var hovered = roundHistory.draw(g, font, visible, section, barLeft, y + 40, barWidth,
                        mx, my, now, anim, fade >>> 24);
                if (hovered != null) showRoundTooltip(hovered);
            }
            float nav = anim ? (float) ease((now - changed) / 155.0) : 1;
            for (int i = 0; i < navigation.length; i++) {
                navigation[i].navigation(i == section ? previousSection == section ? 1 : nav : i == previousSection ? 1 - nav : 0);
            }
            super.render(g, mx, my, partial);
            if (section == SETTINGS) drawSettings(g, mx, my, partial);
            var selected = navigation[section];
            navIndicatorY = previousSection == section || Float.isNaN(navIndicatorY)
                    ? selected.getY() : navIndicatorFrom + (selected.getY() - navIndicatorFrom) * nav;
            if (selected.visible) {
                GamblingShapes.rect(g, selected.getX() - 1, navIndicatorY + 2, 5, selected.getHeight() - 7,
                        2.5f, palette().navGlow());
                GamblingShapes.rect(g, selected.getX(), navIndicatorY + 3, 2, selected.getHeight() - 9, 1, palette().navMarker());
            }
        }
    }

    private void drawHeader(GuiGraphics g, int mx, int my, long now) {
        var p = palette();
        int right = x + w - 33, top = y + 7, baseline = y + 12;
        int labelWidth = font.width("EMC");
        int textLeft = x + 10;
        int titleRoom = Math.max(0, right - textLeft - labelWidth - BalanceDisplay.LABEL_GAP - 41);
        String name = title.getString();
        int titleWidth = font.width(name);
        if (titleWidth > titleRoom) {
            name = titleRoom > 10 ? truncate(name, titleRoom) : "";
            titleWidth = font.width(name);
        }
        GamblingTheme.drawText(g, font, name, textLeft, baseline, p.text);
        int budget = Math.max(0, right - textLeft - titleWidth - 10 - labelWidth - BalanceDisplay.LABEL_GAP);
        BigInteger actual = visible == null ? null : balanceTo;
        BigInteger animated = actual == null ? null : actual.bitLength() > 256 || balanceFrom.bitLength() > 256
                ? actual : animatedBalance(now);
        var badge = balanceDisplay.frame(actual, animated, decimalComma(), font::width, right, budget, now);
        if (right - badge.left() < BalanceDisplay.PAD * 2) return;

        int labelX = Math.round(badge.left()) - BalanceDisplay.LABEL_GAP - labelWidth;
        boolean reducedGlow = GamblingConfig.CASES_QUALITY.get() == GamblingConfig.CasesQuality.LOW;
        GamblingPlots.balanceHalo(g, labelX + labelWidth / 2.0, baseline + (font.lineHeight - 1) / 2.0,
                labelWidth, p.accent, p.balanceGlowOpacity(reducedGlow), reducedGlow);
        g.drawString(font, "EMC", labelX, baseline, p.balanceLabel(), false);
        GamblingShapes.outline(g, badge.left(), top, right - badge.left(), BalanceDisplay.HEIGHT,
                GamblingShapes.INPUT, p.border, p.balanceSurface());
        int digits = font.width(badge.number());
        GamblingTheme.drawText(g, font, badge.number(), Math.round((badge.left() + right - digits) / 2), baseline, p.accent);
        balanceHovered = actual != null && badge.contains(mx, my, top);
        if (balanceHovered) balanceTooltip(actual);
    }

    private void balanceTooltip(BigInteger actual) {
        if (!actual.equals(balanceTooltipValue) || balanceTooltipWidth != width) {
            String exact = balanceDisplay.exact();
            String text = exact.length() <= 460 ? exact + " EMC" : exact.substring(0, 68) + " … "
                    + exact.substring(exact.length() - 44) + " EMC";
            var lines = new ArrayList<>(font.split(Component.literal(text), Math.max(50, Math.min(420, width - 22))));
            if (exact.length() > 460)
                lines.addAll(font.split(t("balance.copy"), Math.max(50, Math.min(420, width - 22))));
            balanceTooltipValue = actual;
            balanceTooltipWidth = width;
            balanceTooltipLines = List.copyOf(lines);
        }
        setTooltipForNextRenderPass(balanceTooltipLines, DefaultTooltipPositioner.INSTANCE, false);
    }

    @Override
    public void setTooltipForNextRenderPass(List<FormattedCharSequence> lines, ClientTooltipPositioner positioner,
                                            boolean focused) {
        if (tooltipFromFocus && !focused) return;
        tooltipLines = lines;
        tooltipPositioner = positioner;
        tooltipFromFocus = focused;
    }

    private void drawTooltip(GuiGraphics g, int mx, int my) {
        flushOverlay(g);
        var info = casesTooltip;
        List<FormattedCharSequence> header = List.of();
        var lines = tooltipLines;
        int headerHeight = 0;
        if (info != null) {
            int wrap = Math.min(250, width - 22);
            var title = new ArrayList<>(font.split(CasesView.itemName(info.item()), wrap - 20));
            title.addAll(font.split(CasesView.rarity(info.item()).copy()
                    .withStyle(style -> style.withColor(CasesView.rarityText(info.item()))), wrap - 20));
            header = title;
            headerHeight = Math.max(19, header.size() * 11) + 6;
            lines = info.details().stream().flatMap(line -> font.split(line, wrap).stream()).toList();
        }
        int w = lines.stream().mapToInt(font::width).max().orElse(0);
        if (info != null) w = Math.max(w, 22 + header.stream().mapToInt(font::width).max().orElse(0));
        int h = headerHeight + lines.size() * 11 - 2;
        float scale = Math.min(1, Math.min((width - 16f) / Math.max(1, w), (height - 16f) / Math.max(1, h)));
        int fittedW = (int) Math.ceil(w * scale), fittedH = (int) Math.ceil(h * scale);
        var positioner = info == null ? tooltipPositioner : DefaultTooltipPositioner.INSTANCE;
        var position = positioner.positionTooltip(width, height, mx, my, fittedW, fittedH);
        int x = Math.max(5, Math.min(width - fittedW - 5, position.x()));
        int y = Math.max(5, Math.min(height - fittedH - 5, position.y()));
        g.pose().pushPose();
        try {
            g.pose().translate(x, y, 650);
            g.pose().scale(scale, scale, 1);
            int edge = info == null ? palette().tooltipBorder()
                    : mix(palette().tooltipBorder(), CasesView.border(info.item()), .44f);
            GamblingShapes.outline(g, -4, -4, w + 8, h + 8, 5, edge, palette().tooltip());
            if (info != null) {
                CasesView.item(g, info.item(), 1, 1);
                for (int i = 0; i < header.size(); i++) drawText(g, font, header.get(i), 22, i * 11, palette().text);
                g.hLine(0, w - 1, headerHeight - 4, edge);
            }
            for (int i = 0; i < lines.size(); i++) {
                GamblingTheme.drawText(g, font, lines.get(i), 0, headerHeight + i * 11, palette().text);
            }
            g.flush();
        } finally {
            g.pose().popPose();
        }
    }

    private static void flushOverlay(GuiGraphics g) {
        // Item models have their own depth offset. Complete their batches before starting the overlay.
        g.flush();
        boolean depthMask = org.lwjgl.opengl.GL11.glGetBoolean(org.lwjgl.opengl.GL11.GL_DEPTH_WRITEMASK);
        try {
            RenderSystem.depthMask(true);
            RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
        } finally {
            RenderSystem.depthMask(depthMask);
        }
    }

    private void drawContent(GuiGraphics g, long now, boolean anim, int mx, int my) {
        int left = body + 8, top = y + 44, room = bodyWidth - 16;
        double blend = anim ? ease((now - changed) / (double) TRANSITION) : 1;
        int text = mix(palette().secondaryText(), palette().text, (float) blend);
        if (section != 0) draw(g, t(SECTIONS[section]).getString(), left, top, text, room);

        if (section == 0) {
            drawHome(g, left, top, room);
        } else if (section == CRASH) {
            boolean running = running();
            Result cashout = !running && lastCrash != null && lastCrash.crashCashout() ? lastCrash : null;
            boolean crashed = !running && lastCrash != null && lastCrash.payout() == 0;
            int at = running ? Math.min(state.cap(), GamblingRules.crashAt(state.crashTime() + now - received))
                    : lastCrash != null && lastCrash.detail() >= 0 ? lastCrash.detail() : 100;
            int targetColor = crashed ? palette().loss() : cashout != null
                    ? palette().win() : palette().accentText();
            int color = crashColor(now, targetColor, anim);
            int right = crashControlsX(), panelWidth = left + room - right;
            int cardTop = top + 14;
            crashChart(g, left, cardTop, right - left - 6, autoY() - cardTop - 5, at, color, cashout, now, anim);
            insetPanel(g, right, cardTop, panelWidth, bottom - cardTop, palette().background);
            draw(g, t("stake").getString(), right + 7, cardTop + 4, palette().text, panelWidth - 14);
            long estimated = cashout != null ? cashout.payout()
                    : running ? GamblingRules.multiply(state.wager(), at, 100) : initialPayout();
            drawPayout(g, right + 7, panelWidth - 14, estimated, cashout, mx, my, actionY(), Integer.MIN_VALUE);
            drawAutoPanel(g, left, right - left - 6);
        } else if (section == MINES) {
            int right = crashControlsX(), panelWidth = left + room - right, cardTop = top + 14;
            int boardWidth = right - left - 6, boardHeight = autoY() - cardTop - 5;
            GamblingShapes.glow(g, left, cardTop, boardWidth, boardHeight, GamblingShapes.PANEL,
                    resultGlow.color(), resultGlow.amount(MINES, now, anim));
            insetPanel(g, left, cardTop, boardWidth, boardHeight, palette().board());
            insetPanel(g, right, cardTop, panelWidth, bottom - cardTop, palette().background);
            draw(g, t("stake").getString(), right + 7, cardTop + 4, palette().text, panelWidth - 14);
            MineBoard board = mineBoard();
            drawPayout(g, right + 7, panelWidth - 14, board.active() ? board.payout() : initialPayout(),
                    null, mx, my, mineRandomY(), y + 131);
            drawMineAutoPanel(g, left, boardWidth);
        } else if (section == CASES) {
            int right = crashControlsX(), controlsWidth = left + room - right, cardTop = top + 14;
            insetPanel(g, right, cardTop, controlsWidth, bottom - cardTop, palette().background);
            draw(g, t("stake").getString(), right + 7, cardTop + 4, palette().text, controlsWidth - 14);
            draw(g, t("cases.difficulty").getString(), right + 7, casesDifficultyY() - 11, palette().secondaryText(), controlsWidth - 14);
            if (casesView.draw(g, font, left, cardTop, right - left - 6, bottom - cardTop, caseDifficulty,
                    visible == null ? null : lastResult(visible, CASES), now, fullscreen())) {
                playCaseSpinSound(now);
            }
        } else if (section == ROULETTE) {
            drawRoulettePage(g, left, top, room, now);
        } else if (section == UPGRADER) {
            int right = crashControlsX(), controlsWidth = left + room - right;
            insetPanel(g, right, top + 14, controlsWidth, bottom - top - 14, palette().background);
            draw(g, t("stake").getString(), right + 7, y + 60, palette().text, controlsWidth - 14);
            draw(g, t("target").getString(), right + 7, y + 107, palette().text, controlsWidth - 14);
            drawUpgradeLimit(g, right + 7, controlsWidth - 14, mx, my);
            drawUpgrader(g, left, top + 14, right - left - 6, bottom, now, anim);
        } else if (section == SLOTS) {
            int right = crashControlsX(), cardTop = top + 14;
            insetPanel(g,right,cardTop,left+room-right,bottom-cardTop,palette().background);
            draw(g,t("stake").getString(),right+7,cardTop+4,palette().text,left+room-right-14);
            int progressY = y + 155, progressWidth = left + room - right - 14;
            boolean rightHasDetail = bottom - ACTION_INSET - SLOT_ACTION_HEIGHT - progressY >= 49;
            var board = slotsBoard();
            slotsView.draw(g, font, board.x(), board.y(), board.w(), board.h(), now, !rightHasDetail);
            slotsView.drawProgress(g, font, right + 7, progressY, progressWidth, rightHasDetail, now);
            Component progressTip = slotsView.progressTooltip(right + 7, progressY, progressWidth, mx, my);
            if (progressTip != null) setTooltipForNextRenderPass(font.split(progressTip, Math.min(220, width - 16)),
                    DefaultTooltipPositioner.INSTANCE, false);
        } else if (section == PLINKO) {
            drawPlinko(g, mx, my, now);
        } else if (section == LOTTERY) {
            int right = crashControlsX(), cardTop = top + 14;
            insetPanel(g, right, cardTop, left + room - right, bottom - cardTop, palette().background);
            draw(g, LotteryView.t("price").getString(), right + 7, cardTop + 4, palette().text, left + room - right - 14);
            if (actionY() - 18 >= y + 181) GamblingCards.text(g, font,
                LotteryView.t("minimum", EmcFormatter.exact(state == null ? LotteryRules.MIN_PRICE : minimumWager())),
                right + (left + room - right) / 2, y + 170, left + room - right - 14, .9f, palette().secondaryText());
            lottery.draw(g, font, lotteryBoard(), now);
        } else if (section == HISTORY) {
            int rows = historyRows();
            drawHistory(g, left, historyTop(), room - 13, rows, scroll, mx, my);
            var results = filteredHistory();
            if (!results.isEmpty()) {
                draw(g, t("history.range", scroll + 1, Math.min(results.size(), scroll + rows),
                        results.size()).getString(), left, y + h - 21, palette().secondaryText(), room);
            }
        } else if (section == STATS && visible != null) {
            if (statsFilter == CASES) drawCasesStatistics(g, left, top + 59, room, mx, my);
            else if (statsFilter == SLOTS) drawSlotsStats(g, left, room, mx, my);
            else if (statsFilter == PLINKO) drawPlinkoStats(g, left, top + 39, room, mx, my);
            else if (statsFilter == LOTTERY) lotteryStats.statistics(g, font, visible.lottery().getCompound("stats"),
                lotteryStatsTab, new GamblingCards.Box(left, y + 102, room, bottom - y - 102));
            else drawStatistics(g, left, top + 39, room, mx, my);
        }

        if (section < CRASH || section > PLINKO) return;
        int footer = y + 24;
        if (state == null) {
            draw(g, t("connecting").getString(), left, footer + 1, palette().secondaryText(), room);
        } else if (section == SLOTS && lottery.active() && !slotsView.active()) {
            draw(g, t("status.lottery_active").getString(), left, footer + 1, palette().warning(), room);
        } else if (section != SLOTS && slotsView.active()) {
            draw(g,t("status.slots_resume").getString(),left,footer+1,palette().warning(),room);
        } else if (section == ROULETTE && spinning(now)) {
            draw(g, t("roulette.spinning").getString(), left, footer + 1, palette().accent, room);
        } else if (section == UPGRADER && upgradeSpinning(now)) {
            draw(g, t("upgrade.rolling").getString(), left, footer + 1, palette().accent, room);
        } else if (!message.isEmpty() && !List.of("result", "running", "slots_rolled", "slots_bought", "slots_ack",
                "lottery_bought", "lottery_scratch", "lottery_result").contains(message)) {
            int ink = switch (message) {
                case "mine_pick", "stale", "auto" -> palette().warning();
                default -> palette().loss();
            };
            draw(g, t("status." + message).getString(), left, footer + 1, ink, room);
        }
    }

    private void drawHistory(GuiGraphics g, int left, int y, int room, int rows, int offset, int mx, int my) {
        List<Result> list = filteredHistory();
        if (list.isEmpty()) draw(g, t(historyFilter == 0 ? "empty" : "history.empty.game").getString(), left, y, palette().secondaryText(), room);
        for (int i = offset; i < Math.min(list.size(), offset + rows); i++) {
            Result r = list.get(i);
            var plinkoRound = r.game() == PLINKO ? PlinkoState.find(PlinkoState.history(visible.plinko()), r.id()) : null;
            String detail = switch (r.game()) {
                case CRASH -> r.detail() < 0 ? "—" : multiple(r.detail());
                case ROULETTE -> "#" + r.detail();
                case SLOTS -> multiple(r.detail());
                case PLINKO -> PlinkoView.t("history_detail", r.detail() >> 2, PlinkoView.difficulty(r.detail() & 3)).getString()
                        + " · " + PlinkoView.ratio(r.payout(), r.wager());
                case LOTTERY -> LotteryView.name(LotteryRules.Type.fromId(r.detail())).getString();
                case MINES -> RoundHistoryBar.minesLabel(r) + "  ·  " + t("mines.safe", r.detail()).getString();
                case CASES -> {
                    var drop = CasesRules.Outcome.decode(r.detail());
                    yield CasesView.multiplier(drop.multiplier()) + " · " + CasesView.itemName(drop.item()).getString()
                            + " · " + t(drop.difficulty().key()).getString();
                }
                default -> t(r.payout() > 0 ? "success" : "loss").getString();
            };
            long delta = r.payout() - r.wager();
            int row = y + HISTORY_ROW * (i - offset);
            boolean openTicket = (r.game() == LOTTERY || plinkoRound != null) && mx >= left && mx < left + room && my >= row && my < row + HISTORY_ROW - 3;
            insetPanel(g, left, row, room, HISTORY_ROW - 3, openTicket ? palette().hover
                : i % 2 == 0 ? palette().background : palette().card);
            if (openTicket) setTooltipForNextRenderPass(font.split(plinkoRound == null ? LotteryView.t("history_view")
                : PlinkoView.t("ball_count", plinkoRound.getIntArray("paths").length), Math.min(160, width - 16)),
                DefaultTooltipPositioner.INSTANCE, false);
            String change = signed(BigInteger.valueOf(delta)) + " EMC";
            int changeWidth = Math.min(room / 2, font.width(change));
            draw(g, t(SECTIONS[r.game()]).getString() + " " + detail + "  •  " + format(r.wager()),
                    left + 5, row + 6, palette().text, room - changeWidth - 16);
            int ink = delta < 0 ? palette().loss() : palette().flat()
                    ? delta == 0 ? palette().secondaryText() : palette().winText() : palette().accentText();
            draw(g, change, left + room - changeWidth - 5, row + 6, ink, changeWidth);
            if ((r.game() == CASES || r.game() == CRASH || r.game() == SLOTS) && mx >= left && mx < left + room
                    && my >= row && my < row + HISTORY_ROW - 3) {
                showRoundTooltip(r);
            }
        }
    }

    private void showRoundTooltip(Result result) {
        if (result.game() == CASES) {
            casesTooltip = CasesTooltip.history(result);
        } else {
            int wrap = Math.min(260, width - 16);
            setTooltipForNextRenderPass(RoundHistoryBar.tooltip(result).stream()
                    .flatMap(line -> font.split(line, wrap).stream()).toList(), DefaultTooltipPositioner.INSTANCE, false);
        }
    }

    private void drawHome(GuiGraphics g, int left, int top, int room) {
        centered(g, "Project Gambling", left + room / 2, top - 2, 1.35f, room, palette().text);
        if (palette().flat()) {
            int center = left + room / 2;
            int titleHalf = Math.round(font.width("Project Gambling") * 1.35f / 2);
            int length = Math.min(48, room / 2 - titleHalf - 15);
            if (length >= 7) {
                GamblingShapes.rect(g, center - titleHalf - 9 - length, top + 3, length, 1, .5f, palette().border);
                GamblingShapes.rect(g, center + titleHalf + 9, top + 3, length, 1, .5f, palette().border);
            }
            GamblingCards.text(g, font, t("home.subtitle"), center, top + 17, room, 1, palette().secondaryText());
        } else {
            draw(g, t("home.subtitle").getString(), left, top + 17, palette().secondaryText(), room);
        }
        if (displayedGames == 0) {
            var grid = homeGrid();
            var empty = font.split(t(state == null ? "config.loading" : "home.no_games"), Math.max(1, room - 20));
            int lineY = grid.y() + (grid.h() - empty.size() * font.lineHeight) / 2;
            for (var line : empty) {
                GamblingTheme.drawText(g, font, line, left + (room - font.width(line)) / 2, lineY, palette().secondaryText());
                lineY += font.lineHeight;
            }
        }
        int info = homeInfoY();
        insetPanel(g, left, info, room, 54, palette().background);
        draw(g, t("emc.shortcuts").getString(), left + 6, info + 4, palette().text, room - 12);
        String[] shortcuts = {"k", "m", "b", "t"};
        int space = room - 12, step = space / shortcuts.length;
        for (int i = 0; i < shortcuts.length; i++) {
            int at = left + 6 + i * step;
            if (palette().flat()) {
                GamblingShapes.rect(g, at, info + 16, step - 3, 14, 5, palette().raisedDepth());
                GamblingShapes.outline(g, at, info + 15, step - 3, 14, 5, palette().border,
                        mix(palette().card, palette().panel, .50f));
            } else insetPanel(g, at, info + 15, step - 3, 14, palette().card);
            GamblingCards.text(g, font, t("home.shortcut." + shortcuts[i]), at + (step - 3) / 2,
                    info + 18, step - 6, 1, palette().secondaryText());
        }
        GamblingCards.text(g, font, t("home.combine"), left + room / 2, info + 33, room - 12, 1, palette().secondaryText());
        GamblingCards.text(g, font, t("home.example"), left + room / 2, info + 43, room - 12, 1, palette().accent);
    }

    private record HomeInfoLayout(int game, int width, int height, GamblingCards.Box bounds,
                                  List<FormattedCharSequence> description,
                                  List<List<FormattedCharSequence>> rules, int contentHeight) {}

    private HomeInfoLayout homeInfoLayout() {
        if (homeInfoLayout != null && homeInfoLayout.game() == homeInfoGame
                && homeInfoLayout.width() == width && homeInfoLayout.height() == height) return homeInfoLayout;
        int dialogWidth = Math.min(300, width - 18), textWidth = dialogWidth - 38;
        var description = font.split(t("card." + SECTIONS[homeInfoGame]), textWidth);
        var rules = new ArrayList<List<FormattedCharSequence>>();
        String body = homeRules(homeInfoGame).getString();
        int contentHeight = 26 + description.size() * font.lineHeight;
        String[] paragraphs = body.split("(?<=[.!?])\\s+|(?<=。)");
        int first = homeInfoGame == CRASH && paragraphs.length > 1 ? 1 : 0;
        for (int i = first; i < paragraphs.length; i++) {
            String paragraph = paragraphs[i];
            if (paragraph.isBlank()) continue;
            var lines = font.split(Component.literal(paragraph.strip()), textWidth - 8);
            rules.add(lines);
            contentHeight += 4 + lines.size() * (font.lineHeight + 1);
        }
        int dialogHeight = Math.min(height - 16, contentHeight + 69);
        var bounds = new GamblingCards.Box((width - dialogWidth) / 2, (height - dialogHeight) / 2,
                dialogWidth, dialogHeight);
        homeInfoLayout = new HomeInfoLayout(homeInfoGame, width, height, bounds, description, rules, contentHeight);
        return homeInfoLayout;
    }

    private static GamblingCards.Box homeInfoClose(GamblingCards.Box dialog) {
        return new GamblingCards.Box(dialog.x() + 10, dialog.y() + dialog.h() - 26, dialog.w() - 20, 19);
    }

    private void drawHomeInformation(GuiGraphics g, int mx, int my) {
        var info = homeInfoLayout();
        var box = info.bounds();
        var p = palette();
        int game = homeInfoGame, accent = GamblingCards.gameColor(game);
        int edge = mix(p.dialogBorder(), accent, .42f);
        g.pose().pushPose();
        try {
            g.pose().translate(0, 0, 600);
            g.fill(0, 0, width, height, 0x9a000000);
            GamblingShapes.outline(g, box.x(), box.y(), box.w(), box.h(), 8, edge, p.panel);
            int headerLeft = box.x() + 13, headerTop = box.y() + 11;
            GamblingButton.gameIcon(g, game, headerLeft, headerTop, 18);
            draw(g, t(SECTIONS[game]).getString(), headerLeft + 29, headerTop + 5, p.text, box.w() - 56);
            GamblingShapes.rect(g, headerLeft, headerTop + 24, box.w() - 26, 1, .5f, edge);

            var close = homeInfoClose(box);
            int top = box.y() + 43, bottom = close.y() - 3;
            int scrollMax = Math.max(0, info.contentHeight() - (bottom - top));
            homeInfoScroll = Math.min(homeInfoScroll, scrollMax);
            g.enableScissor(box.x() + 10, top, box.x() + box.w() - 8, Math.max(top, bottom));
            try {
                int lineY = top - homeInfoScroll;
                int blurbHeight = 10 + font.lineHeight * info.description().size();
                GamblingShapes.rect(g, headerLeft, lineY, box.w() - 26, blurbHeight, 5,
                        mix(p.inset(), accent, p.flat() ? .10f : .16f));
                lineY += 5;
                for (var line : info.description()) {
                    GamblingTheme.drawText(g, font, line, headerLeft + 6, lineY, p.secondaryText());
                    lineY += font.lineHeight;
                }
                lineY += 10;
                draw(g, t("home.modal_rules").getString(), headerLeft + 3, lineY, GamblingCards.textAccent(accent), box.w() - 32);
                lineY += 11;
                for (var paragraph : info.rules()) {
                    GamblingShapes.rect(g, headerLeft + 1, lineY + 3, 3, 3, 1.5f, edge);
                    for (var line : paragraph) {
                        GamblingTheme.drawText(g, font, line, headerLeft + 10, lineY, p.text);
                        lineY += font.lineHeight + 1;
                    }
                    lineY += 4;
                }
            } finally {
                g.disableScissor();
            }
            if (scrollMax > 0) {
                int viewport = bottom - top;
                int handle = Math.max(8, viewport * viewport / info.contentHeight());
                int offset = (viewport - handle) * homeInfoScroll / scrollMax;
                GamblingShapes.rect(g, box.x() + box.w() - 8, top + offset, 2, handle, 1, edge);
            }
            GamblingCards.buttonFace(g, font, close, t("home.modal_close"), accent, true, close.contains(mx, my) ? 1 : 0);
        } finally {
            g.pose().popPose();
        }
    }

    private static Component homeRules(int game) {
        return switch (game) {
            case CRASH -> t("home.rules.crash", GamblingRules.CRASH_MAX_MULTIPLIER / 100);
            case ROULETTE -> t("home.rules.roulette");
            case UPGRADER -> t("home.rules.upgrader");
            case MINES -> t("home.rules.mines", GamblingRules.MINE_CELLS - 1);
            case CASES -> t("home.rules.cases", CasesRules.Difficulty.ALL.size(), CasesRules.ITEM_COUNT,
                    CasesRules.Difficulty.HARD.drops.get(CasesRules.SUPREME).multiplier() / 100);
            case SLOTS -> t("home.rules.slots", SlotsRules.MAX_WIN);
            case PLINKO -> t("home.rules.plinko");
            case LOTTERY -> t("home.rules.lottery", LotteryRules.Type.LUCKY.maximum, LotteryRules.Type.TREASURE.maximum);
            default -> Component.empty();
        };
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (homeInfoGame != 0) {
            homeInfoScroll = Math.max(0, homeInfoScroll - (int) Math.signum(amount) * 18);
            return true;
        }
        if (plinkoPurchase != null || plinko.summary() != null) return true;
        if (lottery.modal()) { lottery.scrollDialog(amount); return true; }
        if (caseDrops) return true;
        if (section == SLOTS && slotsView.modal(Util.getMillis())) {
            slotsView.scrollDialog(amount);
            return true;
        }
        if (panViewport(mx, my, amount)) return true;
        if (compactViewport() && !insideViewport(mx, my)) return true;
        if (section == STATS && statsFilter == SLOTS && mx >= body && mx < body + bodyWidth
                && my >= slotsStatsTop() && my < bottom) {
            slotsStats.scroll(amount);
            return true;
        }
        if (section == SETTINGS && mx >= body && mx < body + bodyWidth && my >= settingsTop() && my < settingsBottom()) {
            settingsScroll = Math.max(0, Math.min(settingsMaxScroll(), settingsScroll - (int) Math.signum(amount) * 24));
            layoutSettings();
            return true;
        }
        if (section == HISTORY && state != null && mx >= body && mx < body + bodyWidth
                && my >= y + 34 && my < y + h - 8) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int)Math.signum(amount)));
            if (historySlider != null) historySlider.sync();
            return true;
        }
        if (section == STATS && statsFilter == LOTTERY && mx >= body && mx < body + bodyWidth
                && my >= y + 102 && my < bottom) {
            lotteryStats.scroll(amount);
            return true;
        }
        if (section == STATS && (statsFilter == CASES || statsFilter == PLINKO) && mx >= body && mx < body + bodyWidth
                && my >= y + (statsFilter == PLINKO ? 83 : 103) && my < bottom) {
            detailsStatsScroll = Math.max(0, Math.min(detailsStatsMaxScroll, detailsStatsScroll - (int) Math.signum(amount) * 24));
            return true;
        }
        return super.mouseScrolled(mx, my, amount);
    }

    private int historyRows() {
        return Math.max(1, (h - (historyTop() - y) - 25) / HISTORY_ROW);
    }

    private void drawRoulettePage(GuiGraphics g, int left, int top, int room, long now) {
        boolean expanded = hasRouletteSidePanel();
        int right = crashControlsX(), cardTop = top + 14;
        int centerRoom = expanded ? right - left - 6 : room;
        int controls = left + room - right;
        if (expanded) {
            insetPanel(g, left, cardTop, centerRoom, bottom - cardTop, palette().panel);
            insetPanel(g, right, cardTop, controls, bottom - cardTop, palette().background);
            draw(g, t("stake").getString(), right + 7, cardTop + 4, palette().text, controls - 14);
        }
        int reelLeft = left + (expanded ? 6 : 0), reelWidth = centerRoom - (expanded ? 12 : 0);
        int tileHeight = expanded ? Math.min(43, Math.max(24, (bottom - cardTop) / 7)) : 24;
        drawRoulette(g, reelLeft, top + 24, reelWidth, tileHeight, now);
        if (state != null) {
            long bet = Math.min(number(wager), GamblingWagers.maximum(state.limits(), ROULETTE, choice, null));
            int pockets = GamblingRules.rouletteWinningPockets(choice);
            String odds = percent(pockets / 37.0);
            double coefficient = state.limits().rtp() * 37.0 / (GamblingRules.SCALE * pockets);
            String multiplier = String.format(Locale.ROOT, "%.2f×", coefficient);
            BigInteger payout = BigInteger.valueOf(GamblingRules.roulettePayout(bet, state.limits().rtp(), choice));
            if (expanded) {
                draw(g, odds + "  •  " + multiplier, right + 7, y + 112, palette().secondaryText(), controls - 14);
                String amount = EmcFormatter.exact(payout) + " EMC";
                if (font.width(amount) > controls - 14) amount = EmcFormatter.format(payout, EmcFormatter.Mode.STATISTICS, decimalComma()) + " EMC";
                draw(g, amount, right + 7, y + 124, palette().accent, controls - 14);
            } else {
                draw(g, odds + "   •   " + multiplier + "   •   " + format(payout) + " EMC",
                        left, top + 61, palette().secondaryText(), room);
            }
        }
        int resultTop = top + 72 + tileHeight - 24;
        drawRouletteResult(g, left, resultTop, centerRoom,
                (expanded ? bottom - 8 : rouletteChoicesY() - 4) - resultTop, now);
    }

    private void drawRoulette(GuiGraphics g, int x, int y, int width, int tileHeight, long now) {
        int cell = Math.max(1, Math.min(fullscreen() ? 68 : 45, (width - 8) / 9));
        float center = x + width / 2f;
        int reelLeft = (int) Math.floor(center - 9 * cell / 2f);
        int reelRight = (int) Math.ceil(center + 9 * cell / 2f);
        boolean moving = spinning(now);
        double position = moving ? rouletteStart + rouletteTravel * SpinAnimation.progress((now - rouletteSpinAt) / (double) rouletteDuration)
                : Math.max(0, rouletteOutcome);
        int index = (int) Math.floor(position);
        if (moving && index != rouletteSoundStep) {
            rouletteSoundStep = index;
            playCaseSpinSound(now, .65f);
        }
        insetPanel(g, x, y - 3, width, tileHeight + 9, palette().background);
        Result settled = visible == null ? null : lastResult(visible, ROULETTE);
        boolean hasResult = !moving && settled != null && settled.detail() == rouletteOutcome;
        float glow = resultGlow.amount(ROULETTE, now, true);
        if (hasResult) GamblingShapes.glow(g, center - cell / 2f + 2, y + 1, cell - 4, tileHeight,
                GamblingShapes.BUTTON, resultGlow.color(), glow);
        g.enableScissor(reelLeft, y, reelRight, y + tileHeight + 2);
        try {
            for (int step = -5; step <= 5; step++) {
                int pocket = index + step;
                int number = Math.floorMod(pocket, ROULETTE_POCKETS);
                float left = (float) (center + (pocket - position) * cell - cell / 2.0);
                int tile = hasResult && step == 0
                        ? settled.outcome() > 0 ? palette().winSurface() : settled.outcome() < 0 ? palette().lossSurface() : palette().card
                        : number % 2 == 0 ? palette().card : palette().panel;
                g.pose().pushPose();
                g.pose().translate(left, 0, 0);
                int ink = palette().text;
                if (palette().flat()) {
                    int edge = !moving && step == 0 ? palette().accent : palette().border;
                    if (hasResult && step == 0) {
                        if (settled.outcome() > 0) ink = palette().winText();
                        if (settled.outcome() < 0) ink = palette().loss();
                        edge = ink;
                    }
                    GamblingShapes.outline(g, 2, y + 1, cell - 4, tileHeight, GamblingShapes.BUTTON, edge, tile);
                } else {
                    panel(g, 2, y + 1, cell - 4, tileHeight, tile);
                }
                if (hasResult && step == 0 && glow > 0) {
                    g.pose().translate(cell / 2f, y + 1 + tileHeight / 2f, 0);
                    g.pose().scale(1 + 0.22f * glow, 1 + 0.22f * glow, 1);
                    g.pose().translate(-cell / 2f, -y - 1 - tileHeight / 2f, 0);
                }
                GamblingTheme.drawCentered(g, font, !moving && rouletteOutcome < 0 && step == 0
                        ? "?" : Integer.toString(number), cell / 2, y + 1 + (tileHeight - 8) / 2, ink);
                g.pose().popPose();
            }
        } finally {
            g.disableScissor();
        }
        GamblingPlots.roulettePointers(g, center, y + 1, y + tileHeight + 1);
    }

    private int crashColor(long now, int target, boolean animated) {
        float progress = animated ? (float) ease((now - crashColorAt) / 260.0) : 1;
        int current = mix(crashColorFrom, crashColorTo, progress);
        if (target == crashColorTo) return current;
        crashColorFrom = current;
        crashColorTo = target;
        crashColorAt = now;
        return animated ? current : target;
    }

    private void crashChart(GuiGraphics g, int x, int y, int w, int h, int at, int color, Result cashout,
                            long now, boolean animated) {
        insetPanel(g, x, y, w, h, palette().flat() ? palette().inset() : palette().background);
        boolean active = running();
        boolean continued = cashout != null && cashout.finalCrash() >= cashout.detail();
        boolean reset = !animated || crashFrame == 0 || active && !crashWasRunning;
        double frameBlend = reset ? 1 : -Math.expm1(-Math.max(0, now - crashFrame) / 55.0);
        if (continued) {
            crashVisual = crashPlayback == null ? cashout.finalCrash() : crashPlayback.multiplier(now);
        } else if (reset) {
            crashVisual = at;
        } else {
            crashVisual += (at - crashVisual) * frameBlend;
        }
        crashWasRunning = active;
        crashFrame = now;

        double multiplier = Math.max(1, crashVisual / 100);
        int maxMultiplier = GamblingRules.CRASH_MAX_MULTIPLIER / GamblingRules.HUNDREDTHS;
        double requiredStep = ((continued ? multiplier : Math.max(multiplier, at / 100.0)) - 1) / 3;
        int step = maxMultiplier / 4;
        for (int candidate : CRASH_GRID_STEPS) {
            if (candidate < requiredStep) continue;
            step = candidate;
            break;
        }
        int targetCeiling = step == 1 ? 5 : step * 4;
        crashCeiling += (targetCeiling - crashCeiling) * frameBlend;
        double ceiling = Math.min(maxMultiplier, Math.max(multiplier + .01, crashCeiling));
        int x0 = x + Math.max(30, font.width("x" + maxMultiplier) + 10), x1 = x + w - 8, y0 = y + h - 8;
        if (x1 <= x0 || h <= 16) return;
        int plotHeight = h - 16;
        for (int i = 0; i <= 4; i++) {
            int value = step == 1 ? 1 + i : i == 0 ? 1 : i * step;
            double height = (value - 1) / (ceiling - 1);
            if (height > 1.01) continue;
            int lineY = y0 - (int) Math.round(plotHeight * Math.min(1, height));
            g.hLine(x0, x1, lineY, palette().chartGrid());
            GamblingTheme.drawText(g, font, "x" + value, x + 5, lineY - 4, palette().secondaryText());
        }
        double end = Math.log(multiplier) / Math.log(ceiling);
        float glow = continued ? 0 : resultGlow.amount(CRASH, now, animated);
        int postColor = mix(palette().secondaryText(), palette().accentText(), .25f);
        int trace = continued ? palette().accentText() : color;
        if (palette().flat()) {
            if (active || continued || cashout == null && at == 100) trace = mix(trace, palette().text, .48f);
            postColor = mix(postColor, palette().text, .45f);
        }
        double split = continued ? Math.log(cashout.detail() / 100.0) / Math.log(ceiling) : -1;
        g.enableScissor(x0 - 6, y + 2, x + w - 2, y + h - 2);
        try {
            GamblingPlots.curve(g, x0, y0, x1 - x0, plotHeight, ceiling, end, trace,
                    resultGlow.color(), glow, split, postColor);
        } finally {
            g.disableScissor();
        }

        int center = x + w / 2;
        String label = multiple(continued ? (int) Math.floor(crashVisual + 1e-8) : at);
        float limit = fullscreen() ? Math.min(4.3f, 2.4f + Math.max(0, Math.min(w - 180, h - 105)) / 165f) : 2.4f;
        float labelScale = Math.min(limit, (float) (w - 18) / font.width(label));
        double labelEdge = center + font.width(label) * labelScale / 2 + 7;
        double edgeFraction = Math.min(end, Math.max(0, (labelEdge - x0) / Math.max(1, x1 - x0)));
        int labelY = (int) Math.min(y + h / 2 - 10, GamblingPlots.curveY(y0, plotHeight, ceiling, edgeFraction)
                - labelScale * font.lineHeight - 6);
        if (continued) color = postColor;
        if (palette().flat() && (active || continued || cashout == null && at == 100))
            color = mix(color, palette().text, .70f);
        glowingText(g, label, center, Math.max(y + 3, labelY), labelScale, w - 18, color,
                glow > 0 ? resultGlow.color() : color, 0.45f + glow * 0.75f);
    }

    private void drawUpgrader(GuiGraphics g, int left, int top, int width, int controls, long now, boolean anim) {
        long stake = number(wager), targetPayout = number(target);
        double chance = state != null && stake > 0 && targetPayout > stake
                ? GamblingRules.upgradeChance(stake, targetPayout, state.limits().rtp()) : 0;
        long elapsed = now - upgradeSpinAt;
        boolean showingRoll = upgradeSpinAt != 0 && elapsed < (upgradeDuration + UPGRADE_RESULT_HOLD);
        boolean spinning = showingRoll && anim && elapsed < upgradeDuration;
        boolean result = showingRoll && !spinning && roundReveal.pending() == null;
        double shownChance = showingRoll ? upgradeChanceAtBet : chance;
        if (!anim || dialFrame == 0) dialChance = shownChance;
        else dialChance += (shownChance - dialChance) * -Math.expm1(-(now - dialFrame) / 85.0);
        if (Math.abs(dialChance - shownChance) < 0.000001) dialChance = shownChance;
        dialFrame = now;

        int grade = GamblingRules.upgradeGrade(shownChance);
        int color = palette().risk(grade);
        int resultColor = upgradeWon ? palette().win() : palette().loss();
        double spinProgress = anim ? Math.min(1, elapsed / (double) upgradeDuration) : 1;
        int radius = 62;
        float wheelScale = Math.min(fullscreen() ? 3.2f : 1.5f, Math.min(width - 8, controls - top - 8) / 150f);
        float cx = left + width / 2f, cy = top + (controls - top) / 2f;
        if (wheelScale > 0) {
            if (showingRoll) {
                double eased = SpinAnimation.progress(spinProgress);
                dialPointer = spinFrom + (spinTo - spinFrom) * eased;
                int step = (int) Math.floor(dialPointer * GamblingPlots.DIAL_MARKS);
                if (spinning && step != upgradeSoundStep) {
                    upgradeSoundStep = step;
                    playCaseSpinSound(now, .50f);
                }
            } else {
                dialPointer = 0.5 + dialChance / 2;
            }
            double resultAge = anim ? Math.max(0, elapsed - upgradeDuration) : 400;
            float tint = result ? (float) ease(resultAge / 360.0) : 0;
            float flash = result ? resultGlow.amount(UPGRADER, now, anim) : 0;
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().scale(wheelScale, wheelScale, 1);
            try {
                GamblingPlots.dial(g, 0, 0, radius, dialChance, dialPointer, resultColor, flash);

                float scale = 1.95f * (1 + flash * 0.19f);
                int ink = mix(palette().text, resultColor, tint);
                int glow = result ? mix(color, resultColor, tint) : color;
                glowingText(g, percent(showingRoll ? shownChance : dialChance), 0, -11, scale, radius * 2 - 24,
                        ink, glow, 0.42f + flash * 0.52f);
                String status = spinning ? "upgrade.rolling" : result ? (upgradeWon ? "success" : "loss")
                        : "upgrade.grade." + UPGRADE_GRADES[grade];
                if (result) glowingText(g, t(status).getString(), 0, 8, 1, radius * 2 - 21, ink, resultColor, .20f + flash * .23f);
                else centered(g, t(status).getString(), 0, 8, 1f, radius * 2 - 21, color);
            } finally {
                g.pose().popPose();
            }
        }
    }

    private void glowingText(GuiGraphics g, String label, int x, int y, float size, int width,
                             int ink, int glow, float strength) {
        int measured = Math.max(1, font.width(label));
        float scale = Math.min(size, (float) width / measured);
        g.pose().pushPose();
        try {
            g.pose().translate(x, y, 0);
            int glowColor = GamblingMesh.alpha(glow, (int) (strength * 28));
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                g.pose().pushPose();
                g.pose().translate(1.05 * Math.cos(angle), 1.05 * Math.sin(angle), 0);
                g.pose().scale(scale, scale, 1);
                g.drawString(font, label, -measured / 2, 0, glowColor, false);
                g.pose().popPose();
            }
            g.pose().scale(scale, scale, 1);
            g.drawString(font, label, -measured / 2, 0, ink, false);
        } finally {
            g.pose().popPose();
        }
    }

    private void drawCasesStatistics(GuiGraphics g, int x, int top, int room, int mx, int my) {
        CasesStatistics stats = visible.casesStats();
        int foot = stats.partial() ? 14 : 0;
        int limit = bottom - foot;
        int columns = room >= 300 ? 3 : 2;
        int content = switch (casesStatsTab) {
            case 1 -> CasesRules.ITEM_COUNT * 22;
            case 2 -> 3 * 52;
            default -> ((9 + columns - 1) / columns) * 44 + 30;
        };
        detailsStatsMaxScroll = Math.max(0, content - (limit - top));
        detailsStatsScroll = Math.min(detailsStatsScroll, detailsStatsMaxScroll);
        int contentY = top - detailsStatsScroll;
        int usable = room - (detailsStatsMaxScroll > 0 ? 8 : 0);
        g.enableScissor(x, top, x + usable, limit);
        try {
            if (casesStatsTab == 1) drawCasesRarities(g, x, contentY, usable, stats);
            else if (casesStatsTab == 2) drawCasesDifficulties(g, x, contentY, usable, stats, mx, my >= top && my < limit ? my : -1);
            else drawStatistics(g, x, contentY, usable, mx, my >= top && my < limit ? my : -1);
        } finally {
            g.disableScissor();
        }
        drawStatsScrollbar(g, x + room - 5, top, limit, content);
        if (stats.partial()) draw(g, t("cases.stats.partial").getString(), x, limit + 3, palette().secondaryText(), room);
    }

    private void drawStatsScrollbar(GuiGraphics g, int x, int top, int end, int content) {
        if (detailsStatsMaxScroll == 0) return;
        int track = end - top;
        int thumb = Math.max(8, track * track / content);
        GamblingShapes.rect(g, x, top, 4, track, 2, palette().inset());
        GamblingShapes.rect(g, x, top + (track - thumb) * detailsStatsScroll / detailsStatsMaxScroll,
                4, thumb, 2, palette().border);
    }
    private void drawCasesRarities(GuiGraphics g, int x, int y, int width, CasesStatistics stats) {
        long total = Math.max(stats.rounds(), visible.gameTotals().get(CASES).rounds());
        int labelWidth = Math.min(92, width / 3), barWidth = width - labelWidth - 57;
        for (int item = 0; item < stats.drops().size(); item++) {
            int row = y + item * 22;
            long count = stats.drops().get(item);
            insetPanel(g, x, row, width, 20, palette().background);
            CasesView.item(g, item, x + 3, row + 2);
            draw(g, CasesView.rarity(item).getString(), x + 23, row + 6, CasesView.rarityText(item), labelWidth - 3);
            int barX = x + labelWidth + 23;
            if (barWidth > 0) {
                GamblingShapes.rect(g, barX, row + 7, barWidth, 6, 3, palette().card);
                float fill = total == 0 ? 0 : (float) Math.min(barWidth, count * (double) barWidth / total);
                if (fill > 0) GamblingShapes.rect(g, barX, row + 7, fill, 6, 3, CasesView.border(item));
            }
            String value = format(count);
            draw(g, value, x + width - 5 - Math.min(30, font.width(value)), row + 6, palette().text, 30);
        }
    }

    private void drawCasesDifficulties(GuiGraphics g, int x, int y, int width, CasesStatistics stats, int mx, int my) {
        for (var difficulty : CasesRules.Difficulty.ALL) {
            var totals = stats.difficulties().get(difficulty.ordinal());
            BigInteger net = totals.paid().subtract(totals.wagered());
            int ink = net.signum() > 0 ? palette().winText() : net.signum() < 0 ? palette().loss() : palette().secondaryText();
            int top = y + difficulty.ordinal() * 52, left = x + 6, column = (width - 16) / 2;
            insetPanel(g, x, top, width, 48, palette().background);
            draw(g, t(difficulty.key()).getString(), left, top + 5, palette().accent, width - 12);
            String best = totals.rounds() == 0 ? "—" : CasesView.multiplier(totals.best());
            draw(g, t("cases.stats.opened").getString() + " · " + format(totals.rounds()), left, top + 17, palette().text, column);
            draw(g, t("round.multiplier", best).getString(), left + column + 4, top + 17, palette().text, column);
            draw(g, t("round.wager", shortEmc(totals.wagered())).getString(), left, top + 28, palette().secondaryText(), column);
            draw(g, t("round.paid", shortEmc(totals.paid())).getString(), left + column + 4, top + 28, palette().secondaryText(), column);
            draw(g, t("net", (net.signum() > 0 ? "+" : "") + shortEmc(net)).getString(), left, top + 39, ink, width - 12);
            if (mx >= x && mx < x + width && my >= top && my < top + 48) {
                var lines = List.of(t("round.wager", format(totals.wagered())), t("round.paid", format(totals.paid())),
                        t("net", signed(net)));
                setTooltipForNextRenderPass(lines.stream().flatMap(line -> font.split(line, Math.min(260, this.width - 16)).stream())
                        .toList(), DefaultTooltipPositioner.INSTANCE, false);
            }
        }
    }

    private String shortEmc(BigInteger amount) {
        return EmcFormatter.format(amount, EmcFormatter.Mode.STATISTICS, decimalComma());
    }

    private record StatCard(Component label, String icon, String value, BigInteger emc, boolean signed, int color) {
        StatCard(Component label, String icon, String value, int color) {
            this(label, icon, value, null, false, color);
        }

        StatCard(Component label, String icon, BigInteger amount, boolean signed, int color) {
            this(label, icon, (signed && amount.signum() > 0 ? "+" : "") + format(amount) + " EMC", amount, signed, color);
        }
    }

    private void drawStatistics(GuiGraphics g, int x, int y, int width, int mx, int my) {
        boolean cases = statsFilter == CASES;
        int columns = width >= (cases ? 292 : 320) ? 3 : 2;
        int rows = ((cases ? 9 : 6) + columns - 1) / columns;
        boolean partial = visible.gameTotals().get(statsFilter).partial();
        int cardHeight = cases ? 38 : Math.min(54, (h - 133 - (partial ? 13 : 0)) / rows);
        drawStatistics(g, x, y, width, mx, my, columns, cardHeight);
    }

    private void drawStatistics(GuiGraphics g, int x, int y, int room, int mx, int my, int columns, int cardHeight) {
        Totals stats = visible.gameTotals().get(statsFilter);
        BigInteger turnover = new BigInteger(stats.turnover()), paid = new BigInteger(stats.paid()), net = new BigInteger(stats.net());
        double wins = stats.rounds() == 0 ? 0 : (double) stats.wins() / stats.rounds();
        var p = palette();
        int netColor = net.signum() > 0 ? p.winText() : net.signum() < 0 ? p.loss() : p.text;
        var cards = new ArrayList<>(List.of(
                new StatCard(t("stats.label.turnover"), "↔", turnover, false, p.accent),
                new StatCard(t("stats.label.paid"), "↓", paid, false, p.accent),
                new StatCard(t("stats.label.net"), "±", net, true, netColor),
                new StatCard(t("stats.label.rounds"), "#", format(stats.rounds()), p.text),
                new StatCard(t("stats.label.wins"), "+", format(stats.wins()), p.winText()),
                new StatCard(t("stats.label.rate"), "%", statsFilter == PLINKO && stats.rounds() == 0 ? "—" : percent(wins), p.winText())));
        if (statsFilter == CASES) {
            var cases = visible.casesStats();
            cards.add(new StatCard(t("cases.stats.opened"), "#", format(Math.max(stats.rounds(), cases.rounds())), p.text));
            cards.add(new StatCard(t("cases.stats.best"), "×", cases.rounds() == 0 ? "—" : CasesView.multiplier(cases.best()), p.accent));
            cards.add(new StatCard(t("cases.stats.biggest"), "↓", BigInteger.valueOf(cases.biggestPayout()), false, p.accent));
        }
        if (statsFilter == PLINKO) {
            var plinkoStats = visible.plinko().getCompound("stats");
            cards.add(new StatCard(PlinkoView.t("balls"), "#", format(plinkoStats.getLong("balls")), p.text));
            cards.add(new StatCard(PlinkoView.t("single"), "•", format(plinkoStats.getLong("single")), p.text));
            cards.add(new StatCard(PlinkoView.t("mass_rounds"), "+", format(plinkoStats.getLong("mass")), p.text));
            cards.add(new StatCard(PlinkoView.t("best_ball"), "×", plinkoStats.getInt("bestBall") == 0 ? "—"
                    : PlinkoView.ratio(plinkoStats.getInt("bestBall"), 10), p.accent));
            cards.add(new StatCard(PlinkoView.t("best_mass"), "×", plinkoStats.getLong("bestCost") == 0 ? "—"
                    : PlinkoView.ratio(plinkoStats.getLong("bestPaid"), plinkoStats.getLong("bestCost")), p.accent));
            cards.add(new StatCard(PlinkoView.t("maximum_paid"), "↓", BigInteger.valueOf(plinkoStats.getLong("max")), false, p.accent));
        }
        int gap = 6, cardWidth = (room - (columns - 1) * gap) / columns;
        for (int i = 0; i < cards.size(); i++) {
            var box = new GamblingCards.Box(x + i % columns * (cardWidth + gap), y + i / columns * (cardHeight + gap),
                    cardWidth, cardHeight);
            drawStatCard(g, box, cards.get(i), mx, my, statsFilter == CASES || statsFilter == PLINKO);
        }
        int barY = y + ((cards.size() + columns - 1) / columns) * (cardHeight + gap) + 1;
        drawWinLossBar(g, x, barY, room, stats, wins);
        if (statsFilter == PLINKO) {
            String rtp = turnover.signum() == 0 ? "—" : new BigDecimal(paid.multiply(BigInteger.valueOf(100)))
                    .divide(new BigDecimal(turnover), 2, java.math.RoundingMode.HALF_UP).toPlainString() + "%";
            drawStatCard(g, new GamblingCards.Box(x, barY + 29, room, cardHeight),
                    new StatCard(t("lottery.personal_rtp"), "%", rtp, p.accent), mx, my, true);
        } else if (stats.partial() && statsFilter != CASES) {
            draw(g, t(statsFilter == 0 ? "stats.partial.all" : "stats.partial.game").getString(),
                    x, barY + 25, p.secondaryText(), room);
        }
    }

    private void drawStatCard(GuiGraphics g, GamblingCards.Box box, StatCard card, int mx, int my, boolean fitLabel) {
        var p = palette();
        insetPanel(g, box.x(), box.y(), box.w(), box.h(), p.background);
        boolean roomy = box.h() >= 40;
        int labelY = box.y() + (roomy ? 5 : 3);
        drawText(g, font, card.icon(), box.x() + 6, labelY, card.color());
        String name = card.label().getString();
        int labelWidth = box.w() - 22;
        if (fitLabel && font.width(name) > labelWidth) {
            float scale = labelWidth / (float) Math.max(1, font.width(name));
            g.pose().pushPose();
            try {
                g.pose().translate(box.x() + 17, labelY, 0);
                g.pose().scale(scale, scale, 1);
                drawText(g, font, name, 0, 0, p.secondaryText());
            } finally { g.pose().popPose(); }
        } else {
            draw(g, name, box.x() + 17, labelY, p.secondaryText(), labelWidth);
        }
        String value = card.value();
        if (card.emc() != null) {
            value = (card.signed() && card.emc().signum() > 0 ? "+" : "") + shortEmc(card.emc());
            centered(g, "EMC", box.center(), box.y() + (roomy ? 34 : 22),
                    roomy ? .60f : .53f, box.w() - 12, p.secondaryText());
        }
        centered(g, value, box.center(), box.y() + (roomy ? 19 : 12), roomy ? 1.5f : 1.05f, box.w() - 12, card.color());
        if (box.contains(mx, my)) {
            setTooltipForNextRenderPass(font.split(Component.literal(name + " · " + card.value()), Math.min(260, this.width - 16)),
                    DefaultTooltipPositioner.INSTANCE, false);
        }
    }

    private void drawWinLossBar(GuiGraphics g, int x, int barY, int room, Totals stats, double wins) {
        var p = palette();
        double losses = stats.rounds() == 0 ? 0 : (double) stats.losses() / stats.rounds();
        GamblingShapes.rect(g, x, barY, room, 8, 4, p.card);
        int winWidth = (int) Math.round(wins * room), loseWidth = (int) Math.round(losses * room);
        statsSegment(g, x, barY, room, x, x + winWidth, p.winBar());
        statsSegment(g, x, barY, room, x + winWidth, Math.min(x + room, x + winWidth + loseWidth), p.lossBar());
        draw(g, t("wins", format(stats.wins())).getString(), x, barY + 13, p.winText(), room / 2);
        String lossesText = t("stats.losses", (stats.partial() && statsFilter == 0 ? "≥" : "") + format(stats.losses())).getString();
        draw(g, lossesText, x + room / 2, barY + 13, p.loss(), room - room / 2);
    }
    private static void statsSegment(GuiGraphics g, int x, int y, int width, int from, int to, int color) {
        if (to <= from) return;
        g.enableScissor(from, y - 1, to, y + 9);
        try {
            GamblingShapes.rect(g, x, y, width, 8, 4, color);
        } finally {
            g.disableScissor();
        }
    }

    private boolean decimalComma() {
        return DecimalFormatSymbols.getInstance(GamblingClient.locale()).getDecimalSeparator() == ',';
    }

    private void exactTooltip(BigInteger value, boolean signed) {
        String exact = (signed && value.signum() > 0 ? "+" : "") + EmcFormatter.exact(value);
        setTooltipForNextRenderPass(font.split(Component.literal(exact + " EMC"), Math.max(80, width - 24)),
                DefaultTooltipPositioner.INSTANCE, false);
    }

    private long initialPayout() {
        long amount = number(wager);
        int factor = autoField != null && autoEnabled().get() ? GamblingRules.parseCrashAutoTarget(autoField.getValue()) : -1;
        return factor > 0 ? GamblingRules.cappedPayout(amount, factor, 100) : amount;
    }

    private void drawPayout(GuiGraphics g, int x, int width, long emc, Result cashout, int mx, int my,
                            int below, int minimumTop) {
        int center = x + width / 2;
        int titleHeight = font.lineHeight;
        var title = font.split(t(cashout == null ? "potential" : "cases.payout_label"), width - 8);
        int standardControls = GamblingLayout.target(this.width, height, false).controls() - 14;
        int digitsScale = Math.min(width, standardControls) >= 105 ? 2 : 1;
        int cardHeight = 8 + title.size() * titleHeight + font.lineHeight * (digitsScale + 1) + 5;
        int y = below - 4 - cardHeight;
        if (y < minimumTop) {
            int height = below - 4 - minimumTop;
            if (height <= 0) return;
            var exact = BigInteger.valueOf(emc);
            String amount = EmcFormatter.exact(exact) + " EMC";
            if (font.width(amount) > width - 8) amount = EmcFormatter.format(exact, EmcFormatter.Mode.STATISTICS, decimalComma()) + " EMC";
            insetPanel(g, x, minimumTop, width, height, palette().panel);
            centered(g, t("potential").getString(), center, minimumTop + 3, 1, width - 8, palette().secondaryText());
            centered(g, amount, center, minimumTop + height - font.lineHeight - 2, 1, width - 8, palette().winText());
            if (mx >= x && mx < x + width && my >= minimumTop && my < below - 4) exactTooltip(exact, false);
            return;
        }
        insetPanel(g, x, y, width, cardHeight, palette().panel);
        int textY = y + 4;
        for (var line : title) {
            GamblingTheme.drawText(g, font, line, center - font.width(line) / 2, textY, palette().secondaryText());
            textY += titleHeight;
        }
        textY += 2;
        BigInteger value = BigInteger.valueOf(emc);
        String amount = EmcFormatter.exact(value);
        if (font.width(amount) > width - 8) amount = EmcFormatter.format(value, EmcFormatter.Mode.STATISTICS, decimalComma());
        if (font.width(amount) * digitsScale > width - 8) digitsScale = 1;
        centered(g, amount, center, textY, digitsScale, Math.max(1, width - 8), palette().win());
        GamblingTheme.drawCentered(g, font, "EMC", center, y + cardHeight - font.lineHeight - 4, palette().secondaryText());
        if (mx >= x && mx < x + width && my >= y && my < y + cardHeight) {
            if (cashout == null) exactTooltip(value, false);
            else showRoundTooltip(cashout);
        }
    }

    private void drawAutoPanel(GuiGraphics g, int x, int width) {
        insetPanel(g, x, autoY(), width, bottom - autoY(), palette().background);
        draw(g, t("auto").getString(), x + 5, autoY() + 2, palette().secondaryText(), width - 10);
        GamblingTheme.drawText(g, font, "×", x + width - 12, autoY() + 17, autoEnabled().get() ? palette().text : palette().secondaryText());
    }

    private void drawMineAutoPanel(GuiGraphics g, int x, int width) {
        insetPanel(g, x, autoY(), width, bottom - autoY(), palette().background);
        String title = t("mines.auto.title").getString();
        int space = mineOpenToggle.getX() - x - 9;
        centered(g, title, x + 5 + space / 2, autoY() + 8, 1, space, palette().secondaryText());
    }

    private void drawUpgradeLimit(GuiGraphics g, int x, int width, int mx, int my) {
        int y = upgradeChanceY() - upgradeCardHeight() - 2;
        int height = upgradeCardHeight();
        insetPanel(g, x, y, width, height, palette().panel);
        String title = t("upgrade.limit.label").getString();
        centered(g, title, x + width / 2, y + 2, .92f, width - 8, palette().secondaryText());
        BigInteger amount = state == null ? BigInteger.ZERO : BigInteger.valueOf(upgradeLimit(number(wager)));
        String text = state == null ? "—" : EmcFormatter.format(amount, EmcFormatter.Mode.STATISTICS, decimalComma()) + " EMC";
        int ink = number(target) > 0 && BigInteger.valueOf(number(target)).compareTo(amount) > 0 ? palette().loss() : palette().accentText();
        centered(g, text, x + width / 2, y + (height > 20 ? 14 : 11), 1, width - 8, ink);
        if (state != null && mx >= x && mx < x + width && my >= y && my < y + height) exactTooltip(amount, false);
    }

    private void drawRouletteResult(GuiGraphics g, int left, int top, int room, int available, long now) {
        boolean white = palette().flat();
        int height = Math.min(white ? fullscreen() ? 116 : 88 : fullscreen() ? 146 : 105, available);
        if (height < 30 || room < 40) return;
        int width = Math.min(room - (fullscreen() ? 12 : 0), Math.min(fullscreen() ? 440 : 300, Math.max(100, room * 3 / 4)));
        int x = left + (room - width) / 2, y = top + (available - height) / 2;
        int center = x + width / 2;
        boolean compact = height < 48;
        GamblingShapes.outline(g, x, y, width, height, GamblingShapes.PANEL, palette().dialogBorder(), white ? palette().inset() : palette().background);
        String title = t("roulette.result").getString();
        int titleY = y + (compact ? 3 : 9);
        int half = font.width(title) / 2;
        int ext = Math.min(44, Math.max(0, width / 2 - half - 16));
        if (ext > 0) {
            GamblingShapes.rect(g, center - half - 6 - ext, titleY + 4, ext, 1, .5f, palette().card);
            GamblingShapes.rect(g, center + half + 6, titleY + 4, ext, 1, .5f, palette().card);
        }
        centered(g, title, center, titleY, 1, width - 12, palette().secondaryText());
        if (rouletteCard == null) return;
        double hide = rouletteHiddenAt == 0 ? 1 : 1 - ease((now - rouletteHiddenAt) / 160.0);
        long visibleTime = rouletteShownAt == 0 ? 1000 : now - rouletteShownAt;
        if (hide <= 0) return;

        int ink = rouletteCard.outcome() > 0 ? white ? palette().winText() : palette().win() : rouletteCard.outcome() < 0 ? palette().loss() : palette().secondaryText();
        int lineY = y + height - (compact ? 11 : 22);
        int nominalTop = y + (compact ? 12 : 21);
        float preferred = Math.min(fullscreen() ? 4.7f : 3.6f, Math.max(1f, (lineY - nominalTop - 2) / (float) font.lineHeight));
        String number = Integer.toString(rouletteCard.detail());
        if (white && !compact) {
            int badgeWidth = Math.min(86, width - 18);
            GamblingShapes.rect(g, center - badgeWidth / 2f, nominalTop + 1, badgeWidth,
                    lineY - nominalTop - 1, 7, mix(palette().panel, ink, .08f));
        }
        var band = GamblingVisualLayout.rouletteNumber(titleY + font.lineHeight, lineY,
                font.lineHeight - 1, preferred, font.width(number), width - 16);
        resultText(g, number, center, band.top(), band.scale(), width - 16, ink, hide * ease(visibleTime / 200.0));
        double line = width * .24 * hide * ease((visibleTime - 70) / 340.0);
        if (line > .25) GamblingShapes.rect(g, (float) (center - line), lineY, (float) (2 * line), 2, 1, ink);
        String net = signed(BigInteger.valueOf(rouletteCard.payout() - rouletteCard.wager())) + " EMC";
        if (white && !compact) {
            int chipWidth = Math.min(width - 18, Math.max(70, (int) (font.width(net) * 1.33f) + 18));
            GamblingShapes.rect(g, center - chipWidth / 2f, lineY + 4, chipWidth, 16, 5,
                    mix(palette().panel, ink, .15f));
        }
        resultText(g, net, center, lineY + (compact ? 3 : 7), compact ? .88f : 1.33f,
                width - 16, ink, hide * ease((visibleTime - 240) / 200.0));
    }

    private void resultText(GuiGraphics g, String text, int x, float y, float scale, int width, int ink, double opacity) {
        int alpha = (int) (255 * opacity);
        if (alpha < 5 || scale <= 0) return;
        int measured = Math.max(1, font.width(text));
        float fitted = Math.min(scale, width / (float) measured);
        g.pose().pushPose();
        try {
            g.pose().translate(x - measured * fitted / 2, y, 0);
            g.pose().scale(fitted, fitted, 1);
            GamblingTheme.drawText(g, font, text, 0, 0, GamblingMesh.alpha(ink, alpha));
        } finally { g.pose().popPose(); }
    }

    private void centered(GuiGraphics g, String text, int x, int y, float maxScale, int maxWidth, int color) {
        int measured = Math.max(1, font.width(text));
        float scale = Math.min(maxScale, (float) maxWidth / measured);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        GamblingTheme.drawText(g, font, text, -measured / 2, 0, color);
        g.pose().popPose();
    }

    private BigInteger animatedBalance(long now) {
        if (now - balanceAt >= TRANSITION || balanceFrom.equals(balanceTo)) return balanceTo;
        long numerator = (long)(ease((now - balanceAt) / (double) TRANSITION) * 1000);
        return balanceFrom.add(balanceTo.subtract(balanceFrom).multiply(BigInteger.valueOf(numerator))
                .divide(BigInteger.valueOf(1000)));
    }

    private void draw(GuiGraphics g, String text, int x, int y, int color, int max) {
        GamblingTheme.drawText(g, font, truncate(text, max), x, y, color);
    }

    private String truncate(String text, int max) {
        return font.width(text) <= max ? text : font.plainSubstrByWidth(text, Math.max(0, max - 7)) + "…";
    }

    static String format(Object value) { return EmcFormatter.exact(value); }
    static String signed(BigInteger value) { return (value.signum() > 0 ? "+" : "") + format(value); }
    private static String multiple(int at) { return String.format(Locale.ROOT, "%.2f×", at / 100.0); }
    private static String percent(double n) { return String.format(GamblingClient.locale(), "%.2f%%", n * 100); }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (plinkoPurchase != null || plinko.summary() != null && (section == PLINKO || section == HISTORY)) {
            if (button == 0) clickPlinkoDialog(x, y);
            return true;
        }
        if (homeInfoGame != 0) {
            if (button == 0 && homeInfoClose(homeInfoLayout().bounds()).contains(x, y)) homeInfoGame = 0;
            return true;
        }
        if (resizeTransition != null && !closeButton.isMouseOver(x, y)
                && (fullscreenButton == null || !fullscreenButton.visible || !fullscreenButton.isMouseOver(x, y)
                    || y < settingsTop() || y >= settingsBottom())) return true;
        if (lottery.modal()) {
            if (button == 0) lottery.clickDialog(width, height, x, y, this::repeatLottery);
            return true;
        }
        if (section == SLOTS && slotsView.modal(Util.getMillis())) {
            if (button == 0) slotsView.click(font, x,y,width,height,number(wager),Util.getMillis(),state != null && state.betReady() && sent == 0, this::clickSlotsDialog, this::cancelSlotsDialog);
            return true;
        }
        if (caseDrops) {
            if (button == 0 && casesView.clickDrops(x, y, width, height)) caseDrops = false;
            return true;
        }
        if (compactViewport() && !insideViewport(x, y)) return true;
        if (section == 0 && button == 0 && closing == 0) {
            for (var info : homeInformation) {
                if (info.mouseClicked(x, y, button)) return true;
            }
        }
        if (section == LOTTERY && button == 0 && closing == 0) {
            if (lottery.begin(x, y, LotteryLayout.brushArea(lotteryBoard()), Util.getMillis())) {
                setFocused(null);
                return true;
            }
        }
        if (section == HISTORY && button == 0 && visible != null && x >= body + 8 && x < body + bodyWidth - 21
                && y >= historyTop() && y < historyTop() + historyRows() * HISTORY_ROW) {
            int rowOffset = (int)(y - historyTop());
            if (rowOffset % HISTORY_ROW >= HISTORY_ROW - 3) return true;
            int index = scroll + rowOffset / HISTORY_ROW;
            List<Result> entries = filteredHistory();
            if (index < entries.size() && entries.get(index).game() == PLINKO) {
                plinko.history(entries.get(index).id());
                return true;
            }
            if (index < entries.size() && entries.get(index).game() == LOTTERY) {
                lottery.history(visible.lottery(), entries.get(index).id());
                return true;
            }
        }
        if (section == SLOTS && button == 0 && slotsBoard().contains(x, y)) {
            spinSlots();
            return true;
        }
        if (section == SETTINGS && x >= body && x < body + bodyWidth && y >= this.y + 34
                && (y < settingsTop() || y >= settingsBottom())) return false;
        return closing == 0 && super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button == 0 && section == LOTTERY && closing == 0 && resizeTransition == null
                && (!compactViewport() || insideViewport(x, y))
                && lottery.drag(x, y, LotteryLayout.brushArea(lotteryBoard()), Util.getMillis())) return true;
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && lottery.release()) return true;
        return super.mouseReleased(x, y, button);
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (plinkoPurchase != null || plinko.summary() != null) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) onClose();
            else if (plinkoPurchase != null) plinkoPurchase.keyPressed(key, scan, modifiers);
            return true;
        }
        if (homeInfoGame != 0) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE || key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER) homeInfoGame = 0;
            else if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN) homeInfoScroll += 18;
            else if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_UP) homeInfoScroll = Math.max(0, homeInfoScroll - 18);
            return true;
        }
        if (lottery.modal()) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) lottery.dismiss();
            return true;
        }
        if (resizeTransition != null && getFocused() != fullscreenButton
                && key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) return true;
        if (section == SLOTS && slotsView.modal(Util.getMillis())) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) cancelSlotsDialog();
            return true;
        }
        if (!caseDrops && balanceHovered && !(getFocused() instanceof EditBox)
                && key == org.lwjgl.glfw.GLFW.GLFW_KEY_C && hasControlDown()) {
            minecraft.keyboardHandler.setClipboard(balanceTo.toString());
            return true;
        }
        if (compactViewport() && getFocused() instanceof AbstractWidget control
                && !insideViewport(control.getX() + control.getWidth() / 2d, control.getY() + control.getHeight() / 2d)
                && key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            setFocused(null);
            return true;
        }
        if (section == SLOTS && wager != null && wager.isFocused() && !slotsView.active()
                && play != null && play.active
                && (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || key == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER)) {
            startSlots();
            return true;
        }
        if (!caseDrops) return super.keyPressed(key, scan, modifiers);
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) caseDrops = false;
        return true;
    }

    @Override public boolean charTyped(char value, int modifiers) {
        if (plinkoPurchase != null) return plinkoPurchase.charTyped(value, modifiers);
        if (plinko.summary() != null) return true;
        return homeInfoGame != 0 || lottery.modal() || caseDrops || section == SLOTS && slotsView.modal(Util.getMillis()) || super.charTyped(value, modifiers);
    }

    @Override
    public void onClose() {
        if (plinkoPurchase != null) { plinkoPurchase = null; return; }
        if (plinko.summary() != null) { plinko.closeSummary(); return; }
        if (homeInfoGame != 0) { homeInfoGame = 0; return; }
        if (lottery.modal()) { lottery.dismiss(); return; }
        lottery.leave();
        if (caseDrops) {
            caseDrops = false;
            return;
        }
        mineAuto.stop();
        slotsView.leave();
        stopResultSound();
        stopCaseSpinSound();
        if (closing == 0) closing = Util.getMillis();
    }

    @Override
    public void removed() {
        if (parent == null && state != null && minecraft.getConnection() != null)
            GamblingNetwork.request(new Request(CLOSE_GUI, menuId, state.token(), 0, 0, 0));
        lottery.leave();
        lottery.dispose();
        mineAuto.stop();
        casesView.leave();
        slotsView.leave();
        bigWinParticles.clear();
        stopResultSound();
        stopCaseSpinSound();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}













