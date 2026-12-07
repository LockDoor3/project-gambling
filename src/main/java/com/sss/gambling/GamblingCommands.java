package com.sss.gambling;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ProjectEGambling.ID)
public final class GamblingCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("projecte_gambling")
                .then(Commands.literal("gui")
                        .requires(source -> GamblingConfig.PUBLIC_GUI.get() || source.hasPermission(2))
                        .executes(ctx -> GamblingServer.openCommand(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("set").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("maxlimit")
                                .then(Commands.argument("amount", StringArgumentType.greedyString())
                                        .executes(ctx -> setLimit(ctx.getSource(), GamblingRules.parseNonnegativeEmc(StringArgumentType.getString(ctx, "amount")), true))))
                        .then(Commands.literal("minlimit")
                                .then(Commands.argument("amount", StringArgumentType.greedyString())
                                        .executes(ctx -> setLimit(ctx.getSource(), GamblingRules.parseNonnegativeEmc(StringArgumentType.getString(ctx, "amount")), false))))));
    }

    private static int setLimit(CommandSourceStack source, long amount, boolean maximum) {
        long min = maximum ? GamblingConfig.MIN.get() : amount;
        long max = maximum ? amount : GamblingConfig.MAX.get();
        if (!GamblingConfig.validWagerLimits(min, max)) {
            source.sendFailure(Component.translatable(maximum ? "gambling.command.max_error" : "gambling.command.min_error"));
            return 0;
        }
        GamblingConfig.setWagerLimits(min, max);
        GamblingConfig.SPEC.save();
        source.sendSuccess(() -> Component.translatable(
                maximum ? "gambling.command.max_set" : "gambling.command.min_set", amount), true);
        return 1;
    }
}

