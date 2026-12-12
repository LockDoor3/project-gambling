package com.sss.gambling;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLConfig;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod.EventBusSubscriber(modid = ProjectEGambling.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GamblingConfigScreen extends Screen {
    private static final String[] GAMES = {"crash", "roulette", "upgrader", "mines", "cases", "slots", "lottery", "plinko"};
    private static final int ROW = 25, CONTENT = 16 * ROW, TOP = 45;
    private final Screen parent;
    private final IntegratedServer server;
    private final Path template;
    private final boolean remote;
    private final List<ForgeConfigSpec.BooleanValue> options = new ArrayList<>(GamblingConfig.gameToggles());
    private final boolean[] toggles = new boolean[GAMES.length + 2];
    private String min, max;
    private int scroll, left, contentWidth;
    private Button save;
    private Component problem;
    private boolean loading, saving;

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((client, parent) -> new GamblingConfigScreen(client, parent)));
    }

    GamblingConfigScreen(Minecraft client, Screen parent) {
        super(label("title"));
        this.parent = parent;
        server = client.getSingleplayerServer();
        remote = server == null && client.getConnection() != null;
        template = FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath())
                .resolve(ProjectEGambling.ID + "-server.toml");
        options.add(GamblingConfig.PROJECTE_UI);
        options.add(GamblingConfig.PUBLIC_GUI);
        if (remote) return;
        if (server != null) {
            loading = true;
            server.execute(() -> {
                for (int i = 0; i < options.size(); i++) toggles[i] = options.get(i).get();
                String minimum = Long.toString(GamblingConfig.MIN.get());
                String maximum = Long.toString(GamblingConfig.MAX.get());
                client.execute(() -> {
                    min = minimum;
                    max = maximum;
                    loading = false;
                    if (client.screen == this) rebuild();
                });
            });
        } else {
            for (int i = 0; i < options.size(); i++) toggles[i] = options.get(i).getDefault();
            min = GamblingConfig.MIN.getDefault().toString();
            max = GamblingConfig.MAX.getDefault().toString();
            if (Files.isRegularFile(template)) {
                try (var config = CommentedFileConfig.builder(template).sync().build()) {
                    config.load();
                    for (int i = 0; i < options.size(); i++) {
                        Object value = config.get(options.get(i).getPath());
                        if (value instanceof Boolean enabled) toggles[i] = enabled;
                    }
                    Object minimum = config.get(GamblingConfig.MIN.getPath());
                    Object maximum = config.get(GamblingConfig.MAX.getPath());
                    if (minimum instanceof Number n) min = Long.toString(n.longValue());
                    if (maximum instanceof Number n) max = Long.toString(n.longValue());
                } catch (RuntimeException error) {
                    problem = label("io_error");
                    LogUtils.getLogger().warn("Could not read gambling defaults", error);
                }
            }
        }
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("gambling.config." + key, args);
    }

    @Override protected void init() { rebuild(); }

    private int bottom() { return height - 58; }

    private void rebuild() {
        clearWidgets();
        setFocused(null);
        left = Math.max(8, (width - 360) / 2);
        contentWidth = width - 2 * left;
        scroll = Mth.clamp(scroll, 0, Math.max(0, CONTENT - (bottom() - TOP)));
        save = null;
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(width / 2 + 3, height - 27, Math.min(114, width / 2 - 9), 20).build());
        if (remote || loading) return;
        save = addRenderableWidget(Button.builder(label("save"), button -> save())
                .bounds(width / 2 - Math.min(114, width / 2 - 9) - 3, height - 27,
                        Math.min(114, width / 2 - 9), 20).build());
        for (int i = 0; i < toggles.length; i++) {
            int index = i, row = i < GAMES.length ? i + 1 : i + 2;
            Component name = i < GAMES.length ? Component.translatable("gambling." + GAMES[i])
                    : label(i == GAMES.length ? "projecte" : "public");
            if (!rowVisible(row)) continue;
            var toggle = addRenderableWidget(Button.builder(toggleText(name, i), button -> {
                toggles[index] = !toggles[index];
                button.setMessage(toggleText(name, index));
            }).bounds(left, rowY(row), contentWidth - 7, 20).build());
            toggle.setTooltip(Tooltip.create(label(i < GAMES.length ? "toggle_hint" : i == GAMES.length
                    ? "projecte_hint" : "public_hint")));
        }
        limitField(13, false);
        limitField(14, true);
        validate();
    }

    private Component toggleText(Component name, int index) {
        return Component.translatable("options.generic_value", name,
                Component.translatable(toggles[index] ? "options.on" : "options.off"));
    }

    private int rowY(int row) { return TOP + row * ROW - scroll; }
    private boolean rowVisible(int row) { return rowY(row) >= TOP && rowY(row) + 20 <= bottom(); }

    private void limitField(int row, boolean upper) {
        if (!rowVisible(row)) return;
        Component name = label(upper ? "maximum" : "minimum");
        int fieldX = left + Math.min(contentWidth / 3, font.width(name) + 6);
        int resetWidth = Math.max(44, Math.min(contentWidth / 3, font.width(label("reset")) + 12));
        int resetX = left + contentWidth - 7 - resetWidth;
        var field = new EditBox(font, fieldX, rowY(row), Math.max(12, resetX - fieldX - 5), 20, name);
        field.setMaxLength(128);
        field.setValue(upper ? max : min);
        field.setResponder(value -> {
            if (upper) max = value;
            else min = value;
            validate();
        });
        field.setTooltip(Tooltip.create(label("limit_hint")));
        addRenderableWidget(field);
        addRenderableWidget(Button.builder(label("reset"), button -> field.setValue(
                (upper ? GamblingConfig.MAX : GamblingConfig.MIN).getDefault().toString()))
                .bounds(resetX, rowY(row), resetWidth, 20).build());
    }

    private boolean valid() {
        return GamblingConfig.validWagerLimits(GamblingRules.parseNonnegativeEmc(min), GamblingRules.parseNonnegativeEmc(max));
    }

    private void validate() {
        if (save != null) save.active = !saving && problem == null && valid();
    }

    private void save() {
        if (remote || saving || !valid()) return;
        long minimum = GamblingRules.parseNonnegativeEmc(min), maximum = GamblingRules.parseNonnegativeEmc(max);
        boolean[] selected = toggles.clone();
        if (server != null) {
            saving = true;
            validate();
            Minecraft client = minecraft;
            server.execute(() -> {
                try {
                    // The world uses this same spec for command changes and for all wager checks.
                    if (client.getSingleplayerServer() != server) throw new IllegalStateException("World closed");
                    GamblingConfig.setWagerLimits(minimum, maximum);
                    for (int i = 0; i < selected.length; i++) options.get(i).set(selected[i]);
                    GamblingConfig.SPEC.save();
                    client.execute(() -> {
                        if (client.screen == this) onClose();
                    });
                } catch (RuntimeException error) {
                    LogUtils.getLogger().warn("Could not save gambling world configuration", error);
                    client.execute(() -> {
                        saving = false;
                        problem = label("io_error");
                        validate();
                    });
                }
            });
            return;
        }
        try {
            Files.createDirectories(template.getParent());
            try (var config = CommentedFileConfig.builder(template).sync().build()) {
                config.load();
                config.set(GamblingConfig.MIN.getPath(), minimum);
                config.set(GamblingConfig.MAX.getPath(), maximum);
                for (int i = 0; i < selected.length; i++) config.set(options.get(i).getPath(), selected[i]);
                config.save();
            }
            onClose();
        } catch (RuntimeException | IOException error) {
            LogUtils.getLogger().warn("Could not save gambling defaults", error);
            problem = label("io_error");
            validate();
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        if (remote || loading || y < TOP || y >= bottom()) return super.mouseScrolled(x, y, amount);
        int next = Mth.clamp(scroll - (int) Math.signum(amount) * ROW, 0, Math.max(0, CONTENT - (bottom() - TOP)));
        if (next != scroll) {
            scroll = next;
            rebuild();
        }
        return true;
    }

    @Override
    public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 10, 0xffffff);
        Component scope = label(remote ? "remote" : loading ? "loading" : server != null ? "world" : "defaults");
        g.drawCenteredString(font, font.plainSubstrByWidth(scope.getString(), width - 16), width / 2, 24, 0xcacaca);
        if (!remote && !loading) {
            heading(g, 0, "games");
            heading(g, 9, "access");
            heading(g, 12, "wagers");
            if (rowVisible(13)) g.drawString(font, font.plainSubstrByWidth(label("minimum").getString(),
                    contentWidth / 3 - 3), left, rowY(13) + 6, 0xffffff);
            if (rowVisible(14)) g.drawString(font, font.plainSubstrByWidth(label("maximum").getString(),
                    contentWidth / 3 - 3), left, rowY(14) + 6, 0xffffff);
            if (rowVisible(15)) g.drawString(font, label("unlimited"), left, rowY(15), 0xcacaca);
            int visible = bottom() - TOP;
            if (visible > 0 && visible < CONTENT) {
                int thumb = Math.max(8, visible * visible / CONTENT);
                int offset = (visible - thumb) * scroll / (CONTENT - visible);
                g.fill(left + contentWidth - 4, TOP, left + contentWidth, bottom(), 0xff404040);
                g.fill(left + contentWidth - 4, TOP + offset, left + contentWidth, TOP + offset + thumb, 0xffaaaaaa);
            }
            Component note = problem != null ? problem : !valid() ? label("invalid")
                    : !toggles[GAMES.length] && !toggles[GAMES.length + 1] ? label("locked") : null;
            if (note != null) {
                var lines = font.split(note, Math.max(1, width - 16));
                for (int i = 0; i < Math.min(3, lines.size()); i++) {
                    g.drawString(font, lines.get(i), 8, bottom() + 2 + i * font.lineHeight, 0xffffb95b);
                }
            }
        }
        super.render(g, x, y, partial);
    }

    private void heading(GuiGraphics g, int row, String name) {
        if (rowVisible(row)) g.drawString(font, label(name), left, rowY(row) + 5, 0xffeeeeee);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
