package dev.saint.net;

import dev.saint.SaintFrontier;
import dev.saint.story.Dialogues;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;

public final class Net {
    public record Dialogue(int npc, String speaker, String subtitle, String text, List<String> choices) {
    }

    public record Close() {
    }

    public record Choose(int index) {
    }

    public record QLine(String id, String title, int chapter, int status, String objective, boolean target, double x, double z, boolean side) {
    }

    public record Quests(List<QLine> lines, String tracked) {
    }

    /** kind 0 = quest banner, 1 = place title, 2 = small notice */
    public record Toast(String title, String sub, int kind) {
    }

    /** client to server: one thing the player wants to do (see Combat.A_*) */
    public record Act(int kind) {
    }

    /** server to client: something happened to a player (see Combat.N_*) */
    public record Anim(int entity, int kind, int arg) {
    }

    public record HudSync(int[] cd, int form, int formLeft, int formCd, int chain, int unlocked, int combo, boolean blade) {
    }

    /** one camera waypoint: where the camera is, what it looks at, and how many ticks it takes to get here */
    public record Key(double x, double y, double z, double lx, double ly, double lz, float fov, int ticks) {
    }

    public record Cap(String text, int from, int dur) {
    }

    /** style 0 = full cutscene (camera, bars, frozen player); 1 = just a big place title */
    public record Cutscene(int style, java.util.List<Key> keys, java.util.List<Cap> caps, String title, String sub, int titleAt, int titleDur, int total) {
    }

    public record CutSkip() {
    }

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SaintFrontier.ID, "main"), () -> "4", "4"::equals, "4"::equals);

    public static void register() {
        CHANNEL.messageBuilder(Dialogue.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                    b.writeVarInt(m.npc());
                    b.writeUtf(m.speaker());
                    b.writeUtf(m.subtitle());
                    b.writeUtf(m.text(), 2048);
                    b.writeVarInt(m.choices().size());
                    for (String s : m.choices()) b.writeUtf(s);
                })
                .decoder(b -> {
                    int npc = b.readVarInt();
                    String sp = b.readUtf(), sub = b.readUtf(), text = b.readUtf(2048);
                    int n = b.readVarInt();
                    List<String> c = new ArrayList<>();
                    for (int i = 0; i < n; i++) c.add(b.readUtf());
                    return new Dialogue(npc, sp, sub, text, c);
                })
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.saint.client.ClientState.dialogue(m)))
                .add();
        CHANNEL.messageBuilder(Close.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                })
                .decoder(b -> new Close())
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.saint.client.ClientState.closeDialogue()))
                .add();
        CHANNEL.messageBuilder(Choose.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> b.writeVarInt(m.index() + 1))
                .decoder(b -> new Choose(b.readVarInt() - 1))
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null) Dialogues.choose(p, m.index());
                })
                .add();
        CHANNEL.messageBuilder(Quests.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                    b.writeUtf(m.tracked());
                    b.writeVarInt(m.lines().size());
                    for (QLine l : m.lines()) {
                        b.writeUtf(l.id());
                        b.writeUtf(l.title());
                        b.writeVarInt(l.chapter());
                        b.writeVarInt(l.status());
                        b.writeUtf(l.objective(), 1024);
                        b.writeBoolean(l.target());
                        b.writeDouble(l.x());
                        b.writeDouble(l.z());
                        b.writeBoolean(l.side());
                    }
                })
                .decoder(b -> {
                    String tr = b.readUtf();
                    int n = b.readVarInt();
                    List<QLine> l = new ArrayList<>();
                    for (int i = 0; i < n; i++)
                        l.add(new QLine(b.readUtf(), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readUtf(1024), b.readBoolean(), b.readDouble(), b.readDouble(), b.readBoolean()));
                    return new Quests(l, tr);
                })
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.saint.client.ClientState.quests(m)))
                .add();
        CHANNEL.messageBuilder(Toast.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                    b.writeUtf(m.title());
                    b.writeUtf(m.sub());
                    b.writeVarInt(m.kind());
                })
                .decoder(b -> new Toast(b.readUtf(), b.readUtf(), b.readVarInt()))
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.saint.client.ClientState.toast(m)))
                .add();
        CHANNEL.messageBuilder(Act.class, 5, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> b.writeVarInt(m.kind()))
                .decoder(b -> new Act(b.readVarInt()))
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null) dev.saint.combat.Combat.act(p, m.kind());
                })
                .add();
        CHANNEL.messageBuilder(Anim.class, 6, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                    b.writeVarInt(m.entity());
                    b.writeVarInt(m.kind());
                    b.writeVarInt(m.arg());
                })
                .decoder(b -> new Anim(b.readVarInt(), b.readVarInt(), b.readVarInt()))
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.saint.client.Anims.on(m)))
                .add();
        CHANNEL.messageBuilder(HudSync.class, 7, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                    for (int i = 0; i < 5; i++) b.writeVarInt(m.cd()[i]);
                    b.writeVarInt(m.form());
                    b.writeVarInt(m.formLeft());
                    b.writeVarInt(m.formCd());
                    b.writeVarInt(m.chain());
                    b.writeVarInt(m.unlocked());
                    b.writeVarInt(m.combo());
                    b.writeBoolean(m.blade());
                })
                .decoder(b -> {
                    int[] cd = new int[5];
                    for (int i = 0; i < 5; i++) cd[i] = b.readVarInt();
                    return new HudSync(cd, b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean());
                })
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.saint.client.ClientCombat.hudSync(m)))
                .add();
        CHANNEL.messageBuilder(Cutscene.class, 8, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                    b.writeVarInt(m.style());
                    b.writeVarInt(m.keys().size());
                    for (Key k : m.keys()) {
                        b.writeDouble(k.x());
                        b.writeDouble(k.y());
                        b.writeDouble(k.z());
                        b.writeDouble(k.lx());
                        b.writeDouble(k.ly());
                        b.writeDouble(k.lz());
                        b.writeFloat(k.fov());
                        b.writeVarInt(k.ticks());
                    }
                    b.writeVarInt(m.caps().size());
                    for (Cap c : m.caps()) {
                        b.writeUtf(c.text());
                        b.writeVarInt(c.from());
                        b.writeVarInt(c.dur());
                    }
                    b.writeUtf(m.title());
                    b.writeUtf(m.sub());
                    b.writeVarInt(m.titleAt());
                    b.writeVarInt(m.titleDur());
                    b.writeVarInt(m.total());
                })
                .decoder(b -> {
                    int style = b.readVarInt();
                    int n = b.readVarInt();
                    java.util.List<Key> keys = new java.util.ArrayList<>();
                    for (int i = 0; i < n; i++) keys.add(new Key(b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readVarInt()));
                    int c = b.readVarInt();
                    java.util.List<Cap> caps = new java.util.ArrayList<>();
                    for (int i = 0; i < c; i++) caps.add(new Cap(b.readUtf(), b.readVarInt(), b.readVarInt()));
                    return new Cutscene(style, keys, caps, b.readUtf(), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readVarInt());
                })
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.saint.client.CutClient.start(m)))
                .add();
        CHANNEL.messageBuilder(CutSkip.class, 9, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> {
                })
                .decoder(b -> new CutSkip())
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null) dev.saint.cut.Cuts.skip(p);
                })
                .add();
    }

    public static void send(ServerPlayer p, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), msg);
    }

    public static void toast(ServerPlayer p, String title, String sub, int kind) {
        send(p, new Toast(title, sub, kind));
    }

    private Net() {
    }
}
