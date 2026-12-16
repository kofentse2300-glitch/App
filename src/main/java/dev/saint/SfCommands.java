package dev.saint;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.saint.entity.Ents;
import dev.saint.entity.Kind;
import dev.saint.entity.Race;
import dev.saint.entity.SfNpc;
import dev.saint.story.Journal;
import dev.saint.story.Puzzles;
import dev.saint.story.Quests;
import dev.saint.story.Shop;
import dev.saint.story.Story;
import dev.saint.story.Waypoints;
import dev.saint.world.PuzzleSites;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** /sf ...: testing and cheating tools. */
public final class SfCommands {
    private SfCommands() {
    }

    private static int say(CommandSourceStack s, String m) {
        s.sendSuccess(() -> Component.literal(m), false);
        return 1;
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        var arg = Commands.argument("id", StringArgumentType.word());
        e.getDispatcher().register(Commands.literal("sf").requires(s -> s.hasPermission(2))
                .then(Commands.literal("quest")
                        .then(Commands.literal("start").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            var q = Quests.ALL.get(StringArgumentType.getString(c, "id"));
                            if (q == null) return say(c.getSource(), "No such quest");
                            Story.start(p, q);
                            return say(c.getSource(), "Started " + q.title);
                        })))
                        .then(Commands.literal("done").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            var q = Quests.ALL.get(StringArgumentType.getString(c, "id"));
                            if (q == null) return say(c.getSource(), "No such quest");
                            Story.cheatComplete(p, q);
                            return say(c.getSource(), "Completed " + q.title);
                        }))))
                .then(Commands.literal("flag").then(Commands.argument("name", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Story.setFlag(p, StringArgumentType.getString(c, "name"));
                    return say(c.getSource(), "Flag set");
                })))
                .then(Commands.literal("tp").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var w = Waypoints.ALL.get(StringArgumentType.getString(c, "id"));
                    if (w == null) return say(c.getSource(), "Places: " + String.join(", ", Waypoints.ALL.keySet()));
                    Waypoints.teleport(p, w);
                    return 1;
                })))
                .then(Commands.literal("puzzle").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var d = PuzzleSites.ALL.get(StringArgumentType.getString(c, "id"));
                    if (d == null) return say(c.getSource(), "No such puzzle");
                    Puzzles.solve(p, d);
                    return say(c.getSource(), "Solved");
                })))
                .then(Commands.literal("npc").then(Commands.argument("race", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Race r = Race.valueOf(StringArgumentType.getString(c, "race").toUpperCase());
                    Director.spawnNpc(p.serverLevel(), r, p.getRandom().nextInt(3), SfNpc.Role.RESIDENT, r.label, "", p.getX() + 2, p.getY(), p.getZ(), false);
                    return say(c.getSource(), "Spawned " + r.label);
                })))
                .then(Commands.literal("monster").then(Commands.argument("kind", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Kind k = Kind.byId(StringArgumentType.getString(c, "kind"));
                    if (k == null) return say(c.getSource(), "No such monster");
                    var m = Ents.MON.get(k).get().create(p.serverLevel());
                    m.moveTo(p.getX() + 3, p.getY(), p.getZ(), 0, 0);
                    p.serverLevel().addFreshEntity(m);
                    return say(c.getSource(), "Spawned " + k.id());
                })))
                .then(Commands.literal("coins").then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 999)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Shop.give(p, "saintfrontier:gold_coin", com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n"));
                    return 1;
                })))
                .then(Commands.literal("forms").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    for (String f : new String[]{"form_oni_fury", "form_sea_beast", "form_dragon_born", "got_gauntlet"}) dev.saint.story.Journal.setFlag(p, f);
                    return say(c.getSource(), "All three transformations unlocked. Press C.");
                })));
    }
}
