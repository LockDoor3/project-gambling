package com.sss.gambling;

import java.util.Locale;
import moze_intel.projecte.gameObjs.gui.GUITransmutation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ProjectEGambling.ID, value = Dist.CLIENT)
public final class GamblingClient {
    static void receive(GamblingNetwork.State state) {
        if (Minecraft.getInstance().screen instanceof GamblingScreen screen) screen.accept(state);
    }

    static Locale locale() {
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        return Locale.forLanguageTag(language.replace('_', '-'));
    }

    @SubscribeEvent
    public static void addGamblingButton(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof GUITransmutation parent)) return;
        Component label = Component.translatable("gambling.open");
        int width = Minecraft.getInstance().font.width(label) + 14;
        int x = Math.min(parent.width - width - 2, parent.getGuiLeft() + parent.getXSize() - width);
        int y = Math.max(1, parent.getGuiTop() - 21) - 1;
        event.addListener(Button.builder(label,
                button -> Minecraft.getInstance().setScreen(new GamblingScreen(parent)))
                .bounds(Math.max(1, x), y, width, 20)
                .tooltip(Tooltip.create(Component.translatable("gambling.tooltip"))).build());
    }
}


