package com.yonkofruits.registry;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.yonkofruits.YonkoFruitsMod;
import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.core.FruitCatalog;
import com.yonkofruits.core.FruitType;
import com.yonkofruits.network.ModNetwork;
import com.yonkofruits.server.FormHandler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = YonkoFruitsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ModCommands {
    private ModCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("yonkofruit")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("set")
                        .then(Commands.argument("fruit", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    FruitType type = FruitType.byId(StringArgumentType.getString(ctx, "fruit"));
                                    if (type == FruitType.NONE) {
                                        ctx.getSource().sendFailure(Component.literal("Use: gum_nika, dragon, magnet, phoenix"));
                                        return 0;
                                    }
                                    player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
                                        cap.state().setFruit(type);
                                        FormHandler.applyFormAttributes(player);
                                        FormHandler.ensureAvatarEntity(player);
                                        ModNetwork.syncToPlayer(player);
                                    });
                                    ctx.getSource().sendSuccess(() -> Component.literal("Set fruit to " + type.getCanonName()), true);
                                    return 1;
                                })))
                .then(Commands.literal("form")
                        .then(Commands.argument("index", IntegerArgumentType.integer(0, 5))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int index = IntegerArgumentType.getInteger(ctx, "index");
                                    player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
                                        FormHandler.setForm(player, cap.state(), index);
                                        int max = FruitCatalog.getForms(cap.state().getFruit()).size() - 1;
                                        ctx.getSource().sendSuccess(() -> Component.literal("Form set to " + cap.state().getActiveForm().displayName() + " (max index " + max + ")"), true);
                                    });
                                    return 1;
                                })))
                .then(Commands.literal("clear")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
                                cap.state().setFruit(FruitType.NONE);
                                FormHandler.applyFormAttributes(player);
                                FormHandler.removeAvatarEntity(player);
                                ModNetwork.syncToPlayer(player);
                            });
                            ctx.getSource().sendSuccess(() -> Component.literal("Cleared Devil Fruit power."), true);
                            return 1;
                        })));
    }
}
