package com.devilfruitsmod.system;

import com.devilfruitsmod.core.GearForm;
import com.devilfruitsmod.core.PlayerFruitState;
import com.devilfruitsmod.registry.ModItems;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class DevilFruitCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("devilfruit")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("give").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    sp.getInventory().add(new ItemStack(ModItems.GUM_GUM_FRUIT.get()));
                    sp.getInventory().add(new ItemStack(ModItems.STRAW_HAT.get()));
                    ctx.getSource().sendSuccess(() -> Component.literal("Granted Gum-Gum Fruit and 3D Straw Hat.").withStyle(ChatFormatting.GOLD), false);
                    return 1;
                }))
                .then(Commands.literal("hat").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    sp.getInventory().add(new ItemStack(ModItems.STRAW_HAT.get()));
                    ctx.getSource().sendSuccess(() -> Component.literal("Granted 3D Straw Hat.").withStyle(ChatFormatting.GOLD), false);
                    return 1;
                }))
                .then(Commands.literal("remove").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    DevilFruitManager.removeFruit(sp);
                    ctx.getSource().sendSuccess(() -> Component.literal("Removed Devil Fruit power.").withStyle(ChatFormatting.GRAY), false);
                    return 1;
                }))
                .then(Commands.literal("form")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    String raw = StringArgumentType.getString(ctx, "name");
                                    GearForm form = GearForm.byNameOrAlias(raw);
                                    if (form == null) {
                                        ctx.getSource().sendFailure(Component.literal("Unknown form '" + raw + "'. Use: base, g2, g3, bounce, snake, g5"));
                                        return 0;
                                    }
                                    DevilFruitManager.setForm(sp, form, false);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Switched to " + form.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
                                    return 1;
                                })))
                .then(Commands.literal("grief")
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .executes(ctx -> {
                                    boolean en = BoolArgumentType.getBool(ctx, "enabled");
                                    TerrainBreaker.terrainDamageEnabled = en;
                                    ctx.getSource().sendSuccess(() -> Component.literal("Devil Fruit terrain destruction: " + (en ? "ON" : "OFF")).withStyle(ChatFormatting.AQUA), false);
                                    return 1;
                                })))
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    PlayerFruitState st = DevilFruitManager.getState(sp);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Fruit: " + (st.hasFruit() ? "Gum-Gum / Nika" : "None")
                                    + " | Form: " + st.getForm().getDisplayName()
                                    + " | Terrain Destruction: " + TerrainBreaker.terrainDamageEnabled
                    ).withStyle(ChatFormatting.WHITE), false);
                    return 1;
                })));
    }

    private DevilFruitCommand() {}
}
