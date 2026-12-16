package dev.saint;

import dev.saint.entity.Barks;
import dev.saint.entity.Ents;
import dev.saint.entity.Kind;
import dev.saint.entity.Race;
import dev.saint.entity.SfMonster;
import dev.saint.entity.SfNpc;
import dev.saint.story.Journal;
import dev.saint.story.Named;
import dev.saint.story.Puzzles;
import dev.saint.story.Story;
import dev.saint.world.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Random;

/** Keeps the world alive: residents, named people, the Saint's schedule, travellers and monsters. */
public final class Director {
    private Director() {
    }

    private static final String[] NAMES_HUMAN = {"Tobin", "Lysa", "Corwin", "Edda", "Pell", "Maris", "Joss", "Wren"};
    private static final String[] NAMES_FISH = {"Glub", "Marrin", "Skerry", "Brine", "Dorsal", "Finnick", "Kelp", "Tamsin"};
    private static final String[] NAMES_MERFOLK = {"Nerea", "Coral", "Lirien", "Pearla", "Marisol", "Thessaly"};
    private static final String[] NAMES_DRAGON = {"Ignar", "Kazra", "Drovik", "Thessa", "Garruk", "Vael", "Ashka"};
    private static final String[] NAMES_ONI = {"Gorou", "Akane", "Raiden", "Sumi", "Tsuru", "Banko", "Hanae"};
    private static final String[] NAMES_ELF = {"Aelin", "Thalor", "Sylwen", "Erevan", "Lúthien", "Faelar", "Mirael"};
    private static final String[] NAMES_DARK = {"Vesh", "Draven", "Nethil", "Xaria", "Morwen", "Zhael"};

    private static String nameFor(Race r, net.minecraft.util.RandomSource rnd) {
        String[] a = switch (r) {
            case HUMAN, SAINT -> NAMES_HUMAN;
            case FISHMAN -> NAMES_FISH;
            case MERFOLK -> NAMES_MERFOLK;
            case DRAGONKIN -> NAMES_DRAGON;
            case ONI -> NAMES_ONI;
            case ELF -> NAMES_ELF;
            case DARK_ELF -> NAMES_DARK;
        };
        return a[rnd.nextInt(a.length)];
    }

    // ---- events ----

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (!Story.inWorld(p)) return;
        ServerLevel level = p.serverLevel();
        int t = p.tickCount;
        if (t % 20 == 0) Story.tick(p);
        if (t % 100 == 50) {
            named(level, p);
            residents(level, p);
        }
        if (t % 60 == 20) monsters(level, p);
        if (t % 1200 == 600 && level.random.nextFloat() < 0.5f) traveler(level, p);
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) Puzzles.tick(e.getServer());
    }

    @SubscribeEvent
    public static void kill(LivingDeathEvent e) {
        if (e.getEntity() instanceof SfMonster m && e.getSource().getEntity() instanceof ServerPlayer p) Story.onKill(p, m.kind().id());
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone e) {
        if (e.getEntity() instanceof ServerPlayer to && e.getOriginal() instanceof ServerPlayer from) Journal.copy(from, to);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Story.sync(p);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Story.sync(p);
    }

    @SubscribeEvent
    public static void dim(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Story.sync(p);
    }

    // ---- placing things ----

    /** a place to stand outdoors: solid ground that is not water, lava or a roof */
    public static BlockPos ground(ServerLevel l, int x, int z) {
        if (!l.hasChunk(x >> 4, z >> 4)) return null;
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        BlockState below = l.getBlockState(pos.below());
        if (!below.blocksMotion() || !below.getFluidState().isEmpty()) return null;
        var key = ForgeRegistries.BLOCKS.getKey(below.getBlock());
        if (key != null && (key.getPath().contains("roof") || key.getPath().contains("leaf") || key.getPath().contains("lava"))) return null;
        if (!l.getBlockState(pos).isAir() || !l.getBlockState(pos.above()).isAir()) return null;
        return pos;
    }

    /** solid floor with two air above, scanning up and down from a height (works underground too) */
    public static BlockPos floorNear(ServerLevel l, int x, int z, int py) {
        if (!l.hasChunk(x >> 4, z >> 4)) return null;
        for (int d = 0; d <= 10; d++) {
            for (int s : new int[]{1, -1}) {
                BlockPos c = new BlockPos(x, py + d * s, z);
                if (l.getBlockState(c).isAir() && l.getBlockState(c.above()).isAir() && l.getBlockState(c.below()).blocksMotion() && l.getBlockState(c.below()).getFluidState().isEmpty())
                    return c;
            }
        }
        return null;
    }

    public static SfNpc spawnNpc(ServerLevel l, Race r, int variant, SfNpc.Role role, String name, String talk, double x, double y, double z, boolean sit) {
        SfNpc n = Ents.NPC.get().create(l);
        if (n == null) return null;
        n.moveTo(x, y, z, l.random.nextFloat() * 360f, 0);
        n.setup(r, variant, role, name, talk);
        n.home = BlockPos.containing(x, y, z);
        n.setSitting(sit);
        n.setYHeadRot(n.getYRot());
        l.addFreshEntity(n);
        return n;
    }

    // ---- named people ----

    private static void named(ServerLevel l, ServerPlayer p) {
        for (Named.Who w : Named.ALL.values()) {
            if (Math.abs(p.getX() - w.x()) > 70 || Math.abs(p.getZ() - w.z()) > 70) continue;
            boolean saint = w.talk().equals("saint");
            int rad = saint ? 85 : 24;
            double cy = saint ? 70 : p.getY();
            List<SfNpc> found = l.getEntitiesOfClass(SfNpc.class, new AABB(w.x() - rad, cy - 200, w.z() - rad, w.x() + rad, cy + 200, w.z() + rad), n -> n.talk.equals(w.talk()));
            if (saint) {
                saint(l, p, w, found);
                continue;
            }
            if (!found.isEmpty()) continue;
            BlockPos at = placeNear(l, (int) Math.floor(w.x()), (int) Math.floor(w.z()), w.y(), 8);
            if (at == null) continue;
            spawnNpc(l, w.race(), w.variant(), w.role(), w.name(), w.talk(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, false);
        }
    }

    private static BlockPos placeNear(ServerLevel l, int x, int z, double y, int radius) {
        if (!l.hasChunk(x >> 4, z >> 4)) return null;
        for (int r = 0; r <= radius; r++) {
            for (int k = 0; k < (r == 0 ? 1 : 8); k++) {
                int dx = r == 0 ? 0 : (int) Math.round(Math.cos(k * Math.PI / 4) * r), dz = r == 0 ? 0 : (int) Math.round(Math.sin(k * Math.PI / 4) * r);
                BlockPos g = ground(l, x + dx, z + dz);
                if (g != null) return g;
            }
        }
        return null;
    }

    private static boolean saintOutside(long gameTime) {
        long bucket = gameTime / 6000;
        return new Random(bucket * 7919L + 13).nextInt(10) == 0;
    }

    private static void saint(ServerLevel l, ServerPlayer p, Named.Who w, List<SfNpc> found) {
        boolean outside = saintOutside(l.getGameTime());
        if (found.isEmpty()) {
            spawnNpc(l, w.race(), 0, SfNpc.Role.SAINT, w.name(), w.talk(), w.x(), w.y(), w.z(), true);
            return;
        }
        SfNpc s = found.get(0);
        for (int i = 1; i < found.size(); i++) found.get(i).discard();
        if (outside && s.isSitting()) {
            BlockPos at = placeNear(l, 6, 58, Named.AUTO, 12);
            if (at != null) {
                s.setSitting(false);
                s.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                s.home = at;
                s.setBark("Even a Saint needs fresh air.", 160);
                l.sendParticles(ParticleTypes.END_ROD, s.getX(), s.getY() + 1, s.getZ(), 20, 0.3, 0.8, 0.3, 0.02);
            }
        } else if (!outside && !s.isSitting()) {
            s.teleportTo(w.x(), w.y(), w.z());
            s.setSitting(true);
            s.home = BlockPos.containing(w.x(), w.y(), w.z());
        }
    }

    // ---- residents ----

    private static Race[] raceMix(Sites.Region r) {
        return switch (r) {
            case SAINT -> new Race[]{Race.HUMAN, Race.HUMAN, Race.HUMAN, Race.DRAGONKIN, Race.FISHMAN, Race.MERFOLK, Race.ONI, Race.ELF, Race.DARK_ELF};
            case DOCKS -> new Race[]{Race.FISHMAN, Race.FISHMAN, Race.MERFOLK};
            case PEAKS -> new Race[]{Race.DRAGONKIN};
            case FOREST -> new Race[]{Race.ELF, Race.ELF, Race.DARK_ELF};
            case HELL -> new Race[]{Race.ONI};
        };
    }

    private static int target(Sites.Region r) {
        return switch (r) {
            case SAINT -> 16;
            case DOCKS -> 9;
            case PEAKS -> 7;
            case FOREST -> 9;
            case HELL -> 8;
        };
    }

    private static void residents(ServerLevel l, ServerPlayer p) {
        for (Sites.Region r : Sites.Region.values()) {
            double cx = r.cx, cz = r.cz;
            if (Sites.dist(p.getX(), p.getZ(), cx, cz) > r.r + 40) continue;
            AABB box = new AABB(cx - r.r, -64, cz - r.r, cx + r.r, 320, cz + r.r);
            int have = l.getEntitiesOfClass(SfNpc.class, box, n -> n.role() == SfNpc.Role.RESIDENT).size();
            int need = Math.min(2, target(r) - have);
            Race[] mix = raceMix(r);
            for (int i = 0; i < need * 6 && need > 0; i++) {
                double a = l.random.nextDouble() * Math.PI * 2, d = 14 + l.random.nextDouble() * 34;
                int x = (int) (p.getX() + Math.cos(a) * d), z = (int) (p.getZ() + Math.sin(a) * d);
                if (Sites.dist(x, z, cx, cz) > r.r * 0.85) continue;
                BlockPos g = ground(l, x, z);
                if (g == null) continue;
                Race race = mix[l.random.nextInt(mix.length)];
                spawnNpc(l, race, l.random.nextInt(3), SfNpc.Role.RESIDENT, nameFor(race, l.random), "", g.getX() + 0.5, g.getY(), g.getZ() + 0.5, false);
                need--;
            }
        }
    }

    // ---- travellers ----

    private static void traveler(ServerLevel l, ServerPlayer p) {
        AABB near = new AABB(p.blockPosition()).inflate(130);
        if (l.getEntitiesOfClass(SfNpc.class, near, n -> n.role() == SfNpc.Role.TRAVELER).size() >= 2) return;
        Sites.Region[] all = Sites.Region.values();
        Sites.Region from = all[l.random.nextInt(all.length)], to;
        do {
            to = all[l.random.nextInt(all.length)];
        } while (to == from);
        Race race = switch (from) {
            case SAINT -> Race.of(l.random.nextInt(7));
            case DOCKS -> l.random.nextBoolean() ? Race.FISHMAN : Race.MERFOLK;
            case PEAKS -> Race.DRAGONKIN;
            case FOREST -> l.random.nextBoolean() ? Race.ELF : Race.DARK_ELF;
            case HELL -> Race.ONI;
        };
        double tx = to.r == 0 ? 0 : to == Sites.Region.PEAKS ? Sites.PEAK_CENTRE[0] : to.cx, tz = to.cz;
        Vec3 dir = new Vec3(tx - p.getX(), 0, tz - p.getZ());
        if (dir.lengthSqr() < 400) return;
        dir = dir.normalize();
        Vec3 perp = new Vec3(-dir.z, 0, dir.x);
        double off = (l.random.nextDouble() - 0.5) * 24;
        int x = (int) (p.getX() - dir.x * 55 + perp.x * off), z = (int) (p.getZ() - dir.z * 55 + perp.z * off);
        boolean fly = race == Race.DRAGONKIN, blink = race == Race.ELF || race == Race.DARK_ELF;
        BlockPos g = fly ? new BlockPos(x, (int) p.getY() + 24, z) : ground(l, x, z);
        if (g == null) return;
        if (fly && !l.hasChunk(x >> 4, z >> 4)) return;
        SfNpc n = spawnNpc(l, race, l.random.nextInt(3), SfNpc.Role.TRAVELER, nameFor(race, l.random) + " the " + (race == Race.DRAGONKIN ? "Courier" : race == Race.ONI ? "Hauler" : race == Race.FISHMAN || race == Race.MERFOLK ? "Fishmonger" : "Messenger"), "", g.getX() + 0.5, g.getY(), g.getZ() + 0.5, false);
        if (n == null) return;
        n.travelMode = fly ? 2 : blink ? 1 : 1;
        n.dest = new Vec3(tx, fly ? g.getY() : 0, tz);
        n.travelLine = Barks.travel(race, to, l.random);
        if (fly) {
            n.travelMode = 2;
            n.setNoGravity(true);
            n.dest = new Vec3(g.getX() + dir.x * 400, g.getY(), g.getZ() + dir.z * 400);
        }
        if (blink) {
            n.travelMode = 1;
            l.sendParticles(ParticleTypes.PORTAL, n.getX(), n.getY() + 1, n.getZ(), 40, 0.4, 0.8, 0.4, 0.3);
            n.setBark("Blink... there!", 80);
            n.travelMode = 3;
            n.dest = new Vec3(tx, 0, tz);
            n.travelMode = 3;
        }
    }

    // ---- monsters ----

    private static Kind pick(ServerLevel l, int x, int y, int z) {
        net.minecraft.util.RandomSource r = l.random;
        if (y < 45 && Sites.dist(x, z, Sites.KRAKEN_DOMAIN[0], Sites.KRAKEN_DOMAIN[1]) < 80) return Kind.DEEP_HUSK;
        if (y < 45 && Sites.dist(x, z, Sites.ANCIENT_CITY[0], Sites.ANCIENT_CITY[1]) < 100) return Kind.ELDRITCH_EYE;
        if (Sites.dist(x, z, Sites.OLD_HELL[0], Sites.OLD_HELL[1]) < 120) return Kind.HAUNT;
        if (Sites.dist(x, z, Sites.OBSERVATORY[0], Sites.OBSERVATORY[1]) < 110) return Kind.ELDRITCH_EYE;
        if (Sites.dist(x, z, Sites.ABYSS[0], Sites.ABYSS[1]) < 150) return Kind.VOID_CRAWLER;
        if (Sites.kingdomAt(x, z) != null) return null;
        Sites.Region reg = Sites.nearestRegion(x, z);
        return switch (reg) {
            case DOCKS -> Kind.DROWNED_FISHMAN;
            case PEAKS -> y > 135 ? null : (r.nextInt(5) == 0 ? Kind.STONE_GOLEM : r.nextBoolean() ? Kind.SNOW_WYRMLING : Kind.FROST_WOLF);
            case FOREST -> r.nextBoolean() ? Kind.THORN_SPRITE : Kind.ROTWOOD_STALKER;
            case HELL -> r.nextInt(4) == 0 ? Kind.BONE_ONI : Kind.EMBER_IMP;
            case SAINT -> null;
        };
    }

    private static void monsters(ServerLevel l, ServerPlayer p) {
        if (Dialogues_isTalking(p)) return;
        AABB box = new AABB(p.blockPosition()).inflate(48);
        int have = l.getEntitiesOfClass(SfMonster.class, box).size();
        if (have >= 5) return;
        for (int i = 0; i < 8; i++) {
            double a = l.random.nextDouble() * Math.PI * 2, d = 20 + l.random.nextDouble() * 18;
            int x = (int) (p.getX() + Math.cos(a) * d), z = (int) (p.getZ() + Math.sin(a) * d);
            BlockPos at = p.getY() < 50 || p.getY() > 140 ? floorNear(l, x, z, (int) p.getY()) : ground(l, x, z);
            if (at == null) at = floorNear(l, x, z, (int) p.getY());
            if (at == null) continue;
            Kind k = pick(l, at.getX(), at.getY(), at.getZ());
            if (k == null) continue;
            SfMonster m = Ents.MON.get(k).get().create(l);
            if (m == null) continue;
            m.moveTo(at.getX() + 0.5, at.getY() + (k.flying ? 1.5 : 0), at.getZ() + 0.5, l.random.nextFloat() * 360f, 0);
            m.finalizeSpawn(l, l.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
            l.addFreshEntity(m);
            return;
        }
    }

    private static boolean Dialogues_isTalking(ServerPlayer p) {
        return dev.saint.story.Dialogues.isOpen(p);
    }
}
