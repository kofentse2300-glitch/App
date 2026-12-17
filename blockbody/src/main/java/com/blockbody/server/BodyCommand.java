package com.blockbody.server;

import com.blockbody.body.BodyAccess;
import com.blockbody.eval.BlockEvaluationSummary;
import com.blockbody.eval.BlockEvaluator;
import com.blockbody.eval.BlockProfile;
import com.blockbody.eval.BlockTrait;
import com.blockbody.network.OpenBodyMenuC2SPacket;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.stream.Collectors;

public final class BodyCommand {
    private BodyCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("blockbody")
                .then(Commands.literal("open").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    OpenBodyMenuC2SPacket.openFor(sp);
                    return 1;
                }))
                .then(Commands.literal("inspect").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    ItemStack held = sp.getMainHandItem();
                    if (!(held.getItem() instanceof BlockItem bi)) {
                        ctx.getSource().sendFailure(Component.literal("Hold any block in your main hand to evaluate it!"));
                        return 0;
                    }
                    BlockProfile p = BlockEvaluator.evaluate(bi.getBlock());
                    String traits = p.traits().isEmpty()
                            ? "None"
                            : p.traits().stream().map(BlockTrait::displayName).collect(Collectors.joining(", "));
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "[" + bi.getBlock().getName().getString() + "] (" + p.categoryLabel() + ")\n"
                                    + " Heart Core: +" + (p.heartCoreHalfHearts() / 2.0) + " Hearts\n"
                                    + " Torso: +" + (p.torsoHalfHearts() / 2.0) + " Hearts, +" + String.format("%.1f", p.torsoArmor()) + " Armor\n"
                                    + " Arm: +" + String.format("%.1f", p.armAttackDamage()) + " Dmg, Tier " + p.miningHarvestTier() + ", " + String.format("%.2f", p.miningSpeedMultiplier()) + "x Mine\n"
                                    + " Leg: +" + (p.limbHalfHearts() / 2.0) + " Hearts, " + String.format("%.0f%%", p.fallDamageReduction() * 100f) + " Fall Safe\n"
                                    + " Effects: " + traits
                    ).withStyle(ChatFormatting.AQUA), false);
                    return 1;
                }))
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    BlockEvaluationSummary s = BlockEvaluator.summarize(BodyAccess.get(sp));
                    String traits = s.activeTraits().isEmpty()
                            ? "None"
                            : s.activeTraits().stream().map(BlockTrait::displayName).collect(Collectors.joining(", "));
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Form: " + s.synergyName()
                                    + " | Hearts: " + String.format("%.1f", s.maxHearts())
                                    + " | Armor: " + String.format("%.1f", s.armor())
                                    + " | Dmg: +" + String.format("%.1f", s.attackDamage())
                                    + " | Mine Tier: " + s.miningHarvestTier()
                                    + "\nActive Effects: " + traits
                    ).withStyle(ChatFormatting.GREEN), false);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    BodyAccess.get(sp).clear();
                    BodyGameplayHandler.onBodyChanged(sp);
                    ctx.getSource().sendSuccess(() -> Component.literal("Reset back to Rolling Head (2 Hearts)!").withStyle(ChatFormatting.YELLOW), false);
                    return 1;
                }))
        );
    }
}
