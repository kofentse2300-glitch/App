package com.rigstudio;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.BuiltInPresets;
import com.rigstudio.data.RigState;
import com.rigstudio.network.OpenStudioPacket;
import com.rigstudio.network.RigNetwork;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

public final class RigStudioCommands {
    private RigStudioCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("rigstudio")
                .then(Commands.literal("wand").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    sp.getInventory().add(new ItemStack(RigStudioItems.RIGGING_WAND.get()));
                    ctx.getSource().sendSuccess(() -> Component.literal("Gave Rigging Wand."), false);
                    return 1;
                }))
                .then(Commands.literal("studio")
                        .executes(ctx -> openStudio(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.entity()).executes(ctx -> {
                            Entity e = EntityArgument.getEntity(ctx, "target");
                            if (!(e instanceof LivingEntity living)) {
                                ctx.getSource().sendFailure(Component.literal("Target must be a living entity."));
                                return 0;
                            }
                            return openStudio(ctx.getSource(), living);
                        })))
                .then(Commands.literal("rig")
                        .then(Commands.argument("targets", EntityArgument.entities()).executes(ctx ->
                                setRigged(ctx.getSource(), EntityArgument.getEntities(ctx, "targets"), true))))
                .then(Commands.literal("unrig")
                        .then(Commands.argument("targets", EntityArgument.entities()).executes(ctx ->
                                setRigged(ctx.getSource(), EntityArgument.getEntities(ctx, "targets"), false))))
                .then(Commands.literal("freeze")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> setFrozen(ctx.getSource(), EntityArgument.getEntities(ctx, "targets"), null))
                                .then(Commands.argument("value", BoolArgumentType.bool()).executes(ctx ->
                                        setFrozen(ctx.getSource(), EntityArgument.getEntities(ctx, "targets"),
                                                BoolArgumentType.getBool(ctx, "value"))))))
                .then(Commands.literal("play")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("clip", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            Set<String> names = new TreeSet<>(BuiltInPresets.createAll().keySet());
                                            names.addAll(RigStudioServerEvents.getSyncedClipsSnapshot().keySet());
                                            return SharedSuggestionProvider.suggest(names, builder);
                                        })
                                        .executes(ctx -> playClip(ctx.getSource(),
                                                EntityArgument.getEntities(ctx, "targets"),
                                                StringArgumentType.getString(ctx, "clip"), true))
                                        .then(Commands.argument("loop", BoolArgumentType.bool()).executes(ctx ->
                                                playClip(ctx.getSource(),
                                                        EntityArgument.getEntities(ctx, "targets"),
                                                        StringArgumentType.getString(ctx, "clip"),
                                                        BoolArgumentType.getBool(ctx, "loop")))))))
                .then(Commands.literal("stop")
                        .then(Commands.argument("targets", EntityArgument.entities()).executes(ctx ->
                                stopClip(ctx.getSource(), EntityArgument.getEntities(ctx, "targets")))))
                .then(Commands.literal("list").executes(ctx -> {
                    Set<String> names = new TreeSet<>(BuiltInPresets.createAll().keySet());
                    names.addAll(RigStudioServerEvents.getSyncedClipsSnapshot().keySet());
                    ctx.getSource().sendSuccess(() -> Component.literal("Available clips (" + names.size() + "): " + String.join(", ", names)), false);
                    return names.size();
                }));

        event.getDispatcher().register(root);
    }

    private static int openStudio(CommandSourceStack source, LivingEntity target) {
        try {
            ServerPlayer sp = source.getPlayerOrException();
            if (!RigStudioServerEvents.canEdit(sp, target)) {
                source.sendFailure(Component.literal("Operator permission required to edit another player."));
                return 0;
            }
            RigState state = RigStudioServerEvents.getState(target);
            if (!state.rigged) {
                state.rigged = true;
                RigStudioServerEvents.applyState(target, state);
            } else {
                RigStudioServerEvents.syncToPlayer(sp, target);
            }
            RigNetwork.sendToPlayer(sp, new OpenStudioPacket(target.getId()));
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.literal("Only players can open Studio Mode."));
            return 0;
        }
    }

    private static int setRigged(CommandSourceStack source, Collection<? extends Entity> entities, boolean rigged) {
        ServerPlayer sp = source.getPlayer();
        int count = 0;
        for (Entity e : entities) {
            if (e instanceof LivingEntity living && (sp == null || RigStudioServerEvents.canEdit(sp, living))) {
                RigState state = RigStudioServerEvents.getState(living);
                state.rigged = rigged;
                RigStudioServerEvents.applyState(living, state);
                count++;
            }
        }
        final int updated = count;
        source.sendSuccess(() -> Component.literal((rigged ? "Attached rig to " : "Removed rig from ") + updated + " entity(s)."), false);
        return updated;
    }

    private static int setFrozen(CommandSourceStack source, Collection<? extends Entity> entities, Boolean value) {
        ServerPlayer sp = source.getPlayer();
        int count = 0;
        for (Entity e : entities) {
            if (e instanceof LivingEntity living && (sp == null || RigStudioServerEvents.canEdit(sp, living))) {
                RigState state = RigStudioServerEvents.getState(living);
                if (!state.rigged) {
                    state.rigged = true;
                }
                state.frozen = value != null ? value : !state.frozen;
                RigStudioServerEvents.applyState(living, state);
                count++;
            }
        }
        final int updated = count;
        source.sendSuccess(() -> Component.literal("Updated freeze state on " + updated + " entity(s)."), false);
        return updated;
    }

    private static int playClip(CommandSourceStack source, Collection<? extends Entity> entities, String clipName, boolean loop) {
        ServerPlayer sp = source.getPlayer();
        String safe = AnimationClip.sanitizeName(clipName);
        int count = 0;
        for (Entity e : entities) {
            if (e instanceof LivingEntity living && (sp == null || RigStudioServerEvents.canEdit(sp, living))) {
                RigState state = RigStudioServerEvents.getState(living);
                state.rigged = true;
                state.activeClip = safe;
                state.loop = loop;
                state.playing = true;
                RigStudioServerEvents.applyState(living, state);
                count++;
            }
        }
        final int updated = count;
        source.sendSuccess(() -> Component.literal("Playing '" + safe + "' on " + updated + " entity(s)."), false);
        return updated;
    }

    private static int stopClip(CommandSourceStack source, Collection<? extends Entity> entities) {
        ServerPlayer sp = source.getPlayer();
        int count = 0;
        for (Entity e : entities) {
            if (e instanceof LivingEntity living && (sp == null || RigStudioServerEvents.canEdit(sp, living))) {
                RigState state = RigStudioServerEvents.getState(living);
                state.playing = false;
                RigStudioServerEvents.applyState(living, state);
                count++;
            }
        }
        final int updated = count;
        source.sendSuccess(() -> Component.literal("Stopped playback on " + updated + " entity(s)."), false);
        return updated;
    }
}
