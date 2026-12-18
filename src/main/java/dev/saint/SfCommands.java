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

    private static int bossCmd(net.minecraft.commands.CommandSourceStack src, String id, int stage) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        Kind k = Kind.byId(id);
        if (k == null || !k.isBoss()) return say(src, "kraken glacierfang heartwood_wraith old_oni_warlord eldritch_watcher void_herald");
        var look = p.getLookAngle();
        double d = 16;
        double x = p.getX() + look.x * d, z = p.getZ() + look.z * d;
        double y = k.flying ? p.getY() + 4 : p.getY();
        dev.saint.boss.Bosses.spawn(p.serverLevel(), k, new net.minecraft.world.phys.Vec3(x, y, z), stage, stage == 2 ? 0.66 : stage == 3 ? 0.55 : 1.0);
        return say(src, "Spawned " + k.id());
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
                .then(Commands.literal("boss").then(Commands.argument("kind", StringArgumentType.word()).then(Commands.argument("stage", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 3)).executes(c -> bossCmd(c.getSource(), StringArgumentType.getString(c, "kind"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "stage"))))
                        .executes(c -> bossCmd(c.getSource(), StringArgumentType.getString(c, "kind"), 1))))
                .then(Commands.literal("cut").then(Commands.argument("name", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String n = StringArgumentType.getString(c, "name");
                    switch (n) {
                        case "intro" -> dev.saint.cut.Cuts.intro(p);
                        case "saint" -> dev.saint.cut.Cuts.saint(p);
                        case "kingdom" -> dev.saint.cut.Cuts.kingdom(p, dev.saint.world.Sites.nearestRegion(p.getX(), p.getZ()));
                        case "city" -> dev.saint.cut.Cuts.cityArrive(p);
                        case "gauntlet" -> dev.saint.cut.Cuts.gauntlet(p);
                        case "ending" -> dev.saint.cut.Cuts.ending(p);
                        case "victory" -> dev.saint.cut.Cuts.victory(p, "The Test Beast");
                        case "title" -> dev.saint.cut.Cuts.title(p, "The Salty Docks", "Where fishmen and merfolk feed the realm");
                        default -> {
                            return say(c.getSource(), "intro saint kingdom city gauntlet ending victory title");
                        }
                    }
                    return 1;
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
