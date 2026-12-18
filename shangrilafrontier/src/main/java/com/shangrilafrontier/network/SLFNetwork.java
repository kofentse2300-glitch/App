package com.shangrilafrontier.network;

import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.client.SLFClientState;
import com.shangrilafrontier.client.SLFCutsceneEngine;
import com.shangrilafrontier.client.SLFVysacheForgeScreen;
import com.shangrilafrontier.core.SLFItems;
import com.shangrilafrontier.item.SLFWeaponItem;
import com.shangrilafrontier.world.SLFPlayerData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.shangrilafrontier.core.SLFEffects;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public final class SLFNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(ShangriLaFrontierMod.MOD_ID, "main"),
        () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, SyncPlayerDataS2C.class, SyncPlayerDataS2C::encode, SyncPlayerDataS2C::decode, SyncPlayerDataS2C::handle);
        CHANNEL.registerMessage(id++, TriggerCutsceneS2C.class, TriggerCutsceneS2C::encode, TriggerCutsceneS2C::decode, TriggerCutsceneS2C::handle);
        CHANNEL.registerMessage(id++, SlashVfxS2C.class, SlashVfxS2C::encode, SlashVfxS2C::decode, SlashVfxS2C::handle);
        CHANNEL.registerMessage(id++, OpenDialogueS2C.class, OpenDialogueS2C::encode, OpenDialogueS2C::decode, OpenDialogueS2C::handle);
        CHANNEL.registerMessage(id++, OpenForgeS2C.class, OpenForgeS2C::encode, OpenForgeS2C::decode, OpenForgeS2C::handle);
        CHANNEL.registerMessage(id++, UnlockSkillC2S.class, UnlockSkillC2S::encode, UnlockSkillC2S::decode, UnlockSkillC2S::handle);
        CHANNEL.registerMessage(id++, UseAbilityC2S.class, UseAbilityC2S::encode, UseAbilityC2S::decode, UseAbilityC2S::handle);
        CHANNEL.registerMessage(id++, DialogueChoiceC2S.class, DialogueChoiceC2S::encode, DialogueChoiceC2S::decode, DialogueChoiceC2S::handle);
        CHANNEL.registerMessage(id++, ForgeCraftC2S.class, ForgeCraftC2S::encode, ForgeCraftC2S::decode, ForgeCraftC2S::handle);
    }

    public static void syncPlayer(ServerPlayer sp) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new SyncPlayerDataS2C(SLFPlayerData.get(sp).copy()));
    }

    public static void sendCutscene(ServerPlayer sp, String sceneId) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new TriggerCutsceneS2C(sceneId));
    }

    public static void sendSlashVfx(ServerPlayer sp, Vec3 pos, int color, float scale) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> sp), new SlashVfxS2C(pos.x, pos.y, pos.z, color, scale));
    }

    public static void sendOpenDialogue(ServerPlayer sp, String dialogueId) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new OpenDialogueS2C(dialogueId));
    }

    public static void sendOpenForge(ServerPlayer sp) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new OpenForgeS2C());
    }

    public record SyncPlayerDataS2C(CompoundTag tag) {
        static void encode(SyncPlayerDataS2C m, FriendlyByteBuf b) { b.writeNbt(m.tag); }
        static SyncPlayerDataS2C decode(FriendlyByteBuf b) { CompoundTag t = b.readNbt(); return new SyncPlayerDataS2C(t == null ? new CompoundTag() : t); }
        static void handle(SyncPlayerDataS2C m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SLFClientState.applyServerSync(m.tag)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record TriggerCutsceneS2C(String id) {
        static void encode(TriggerCutsceneS2C m, FriendlyByteBuf b) { b.writeUtf(m.id); }
        static TriggerCutsceneS2C decode(FriendlyByteBuf b) { return new TriggerCutsceneS2C(b.readUtf()); }
        static void handle(TriggerCutsceneS2C m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SLFCutsceneEngine.startCutscene(m.id)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record SlashVfxS2C(double x, double y, double z, int color, float scale) {
        static void encode(SlashVfxS2C m, FriendlyByteBuf b) { b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z); b.writeInt(m.color); b.writeFloat(m.scale); }
        static SlashVfxS2C decode(FriendlyByteBuf b) { return new SlashVfxS2C(b.readDouble(), b.readDouble(), b.readDouble(), b.readInt(), b.readFloat()); }
        static void handle(SlashVfxS2C m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SLFClientState.spawnSlashRibbon(m.x, m.y, m.z, m.color, m.scale)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record OpenDialogueS2C(String id) {
        static void encode(OpenDialogueS2C m, FriendlyByteBuf b) { b.writeUtf(m.id); }
        static OpenDialogueS2C decode(FriendlyByteBuf b) { return new OpenDialogueS2C(b.readUtf()); }
        static void handle(OpenDialogueS2C m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SLFCutsceneEngine.openDialogue(m.id)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record OpenForgeS2C() {
        static void encode(OpenForgeS2C m, FriendlyByteBuf b) {}
        static OpenForgeS2C decode(FriendlyByteBuf b) { return new OpenForgeS2C(); }
        static void handle(OpenForgeS2C m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> SLFVysacheForgeScreen::open));
            ctx.get().setPacketHandled(true);
        }
    }

    public record UnlockSkillC2S(String skillId) {
        static void encode(UnlockSkillC2S m, FriendlyByteBuf b) { b.writeUtf(m.skillId); }
        static UnlockSkillC2S decode(FriendlyByteBuf b) { return new UnlockSkillC2S(b.readUtf()); }
        static void handle(UnlockSkillC2S m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp != null) {
                    SLFPlayerData.unlockSkill(sp, m.skillId);
                    syncPlayer(sp);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record UseAbilityC2S(int kind) {
        static void encode(UseAbilityC2S m, FriendlyByteBuf b) { b.writeInt(m.kind); }
        static UseAbilityC2S decode(FriendlyByteBuf b) { return new UseAbilityC2S(b.readInt()); }
        static void handle(UseAbilityC2S m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp == null) return;
                Vec3 look = sp.getLookAngle().normalize();
                ItemStack held = sp.getMainHandItem();
                switch (m.kind) {
                    case 1 -> {
                        // R: Vorpal Step / Shadow Dash
                        double boost = SLFPlayerData.hasSkill(sp, "shadow_dash") ? 1.95 : 1.5;
                        sp.setDeltaMovement(look.x * boost, 0.28, look.z * boost);
                        sp.hurtMarked = true;
                        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.5f);
                        sendSlashVfx(sp, sp.position().add(0, 1.0, 0), 0xFF7EFFB2, 1.6f);
                        for (LivingEntity e : sp.level().getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(4.2, 2.0, 4.2), en -> en != sp && en.isAlive())) {
                            e.hurt(sp.damageSources().playerAttack(sp), 7.5f);
                            SLFPlayerData.incrementCombo(sp);
                        }
                        syncPlayer(sp);
                    }
                    case 2 -> {
                        // G: Twin Moon / Crescent Vorpal Ultimate
                        boolean fullFusion = SLFPlayerData.getFusionGauge(sp) >= 100.0f;
                        float dmg = fullFusion ? 28.0f : 16.0f;
                        double range = fullFusion ? 10.0 : 6.8;
                        if (fullFusion) {
                            SLFPlayerData.setFusionGauge(sp, 0.0f);
                            sp.sendSystemMessage(Component.literal("\u00a7b[Twin Moon] Crescent Vorpal unleashed!"));
                        } else {
                            SLFPlayerData.addFusionGauge(sp, 18.0f);
                            sp.sendSystemMessage(Component.literal("\u00a7b[Crescent Vorpal] Dual-arc slash!"));
                        }
                        sp.addEffect(new MobEffectInstance(SLFEffects.VORPAL_OVERDRIVE.get(), 120, fullFusion ? 1 : 0));
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.85f, fullFusion ? 1.5f : 1.15f);
                        sendSlashVfx(sp, sp.position().add(look.scale(2.8)).add(0, 1.2, 0), fullFusion ? 0xFFEAFFFF : 0xFF5CE1FF, fullFusion ? 2.9f : 2.1f);
                        AABB box = sp.getBoundingBox().inflate(range, 2.8, range);
                        for (LivingEntity e : sp.level().getEntitiesOfClass(LivingEntity.class, box, en -> en != sp && en.isAlive())) {
                            e.hurt(sp.damageSources().playerAttack(sp), dmg);
                            Vec3 push = e.position().subtract(sp.position()).normalize();
                            e.push(push.x * 0.7, 0.25, push.z * 0.7);
                            SLFPlayerData.incrementCombo(sp);
                        }
                        SLFPlayerData.addVorpalSoul(sp, 14.0f);
                        syncPlayer(sp);
                    }
                    case 3 -> {
                        // Z: Sky Parry / Counter Stance
                        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 2));
                        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 80, 1));
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.1f, 1.35f);
                        sendSlashVfx(sp, sp.position().add(0, 1.1, 0), 0xFFFFD85C, 1.9f);
                        for (LivingEntity e : sp.level().getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(5.2, 2.4, 5.2), en -> en != sp && en.isAlive())) {
                            e.hurt(sp.damageSources().playerAttack(sp), 9.0f);
                            Vec3 push = e.position().subtract(sp.position()).normalize();
                            e.push(push.x * 1.1, 0.35, push.z * 1.1);
                        }
                        sp.sendSystemMessage(Component.literal("\u00a7e[Sky Parry] Counter barrier active!"));
                        syncPlayer(sp);
                    }
                    case 4 -> {
                        // C: Vorpal Tempest (360° spinning slash storm)
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3f, 0.95f);
                        sendSlashVfx(sp, sp.position().add(0, 1.0, 0), 0xFFC080FF, 2.5f);
                        sendSlashVfx(sp, sp.position().add(0, 1.4, 0), 0xFF5CE1FF, 2.0f);
                        AABB box = sp.getBoundingBox().inflate(6.4, 2.5, 6.4);
                        int hits = 0;
                        for (LivingEntity e : sp.level().getEntitiesOfClass(LivingEntity.class, box, en -> en != sp && en.isAlive())) {
                            e.hurt(sp.damageSources().playerAttack(sp), 13.5f);
                            SLFPlayerData.incrementCombo(sp);
                            hits++;
                        }
                        SLFPlayerData.addFusionGauge(sp, Math.min(35.0f, 10.0f + hits * 8.0f));
                        SLFPlayerData.addVorpalSoul(sp, 10.0f);
                        sp.sendSystemMessage(Component.literal("\u00a7d[Vorpal Tempest] Spinning blade storm!"));
                        syncPlayer(sp);
                    }
                    default -> {
                        if (held.getItem() instanceof SLFWeaponItem w) {
                            w.triggerWeaponSkill(sp, held);
                        }
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record DialogueChoiceC2S(String dialogueId, int choice) {
        static void encode(DialogueChoiceC2S m, FriendlyByteBuf b) { b.writeUtf(m.dialogueId); b.writeInt(m.choice); }
        static DialogueChoiceC2S decode(FriendlyByteBuf b) { return new DialogueChoiceC2S(b.readUtf(), b.readInt()); }
        static void handle(DialogueChoiceC2S m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp == null) return;
                if (m.dialogueId.equals("emul_intro") && SLFPlayerData.getStoryStage(sp) < 1) {
                    SLFPlayerData.setStoryStage(sp, 1);
                    SLFPlayerData.addSkillPoints(sp, 1);
                    sp.getInventory().add(new ItemStack(SLFItems.ERISTELLA_HOLY_WATER.get()));
                    sp.sendSystemMessage(Component.literal("\u00a7b[Emul] Quest Accepted: Banishing the Dark! (+1 SP & Holy Water)"));
                } else if (m.dialogueId.equals("emul_rabituza") && SLFPlayerData.getStoryStage(sp) < 2) {
                    SLFPlayerData.setStoryStage(sp, 2);
                }
                syncPlayer(sp);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record ForgeCraftC2S(String recipeId) {
        static void encode(ForgeCraftC2S m, FriendlyByteBuf b) { b.writeUtf(m.recipeId); }
        static ForgeCraftC2S decode(FriendlyByteBuf b) { return new ForgeCraftC2S(b.readUtf()); }
        static void handle(ForgeCraftC2S m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp == null) return;
                Item mat = SLFItems.VORPAL_SHARD.get();
                int cost = 2;
                Item out = null;
                switch (m.recipeId) {
                    case "togetsu" -> { out = SLFItems.TOGETSU_BLADES.get(); cost = 3; }
                    case "aradval" -> { out = SLFItems.ARADVAL_BLADE.get(); cost = 4; }
                    case "kogetsu" -> { out = SLFItems.KOGETSU_KATANA.get(); cost = 2; }
                    case "lycagon_fang" -> { mat = SLFItems.NIGHTSLAYER_FANG.get(); out = SLFItems.LYCAGON_FANG_BLADE.get(); cost = 1; }
                    case "wezaemon_odachi" -> { mat = SLFItems.CLEARSKY_CORE.get(); out = SLFItems.WEZAEMON_ODACHI.get(); cost = 1; }
                    case "ctarnidd_staff" -> { mat = SLFItems.ABYSSAL_PEARL.get(); out = SLFItems.CTARNIDD_ABYSS_STAFF.get(); cost = 1; }
                    case "holy_water" -> { out = SLFItems.ERISTELLA_HOLY_WATER.get(); cost = 1; }
                }
                final Item reqMat = mat;
                if (out != null && sp.getInventory().countItem(reqMat) >= cost) {
                    sp.getInventory().clearOrCountMatchingItems(s -> s.is(reqMat), cost, sp.inventoryMenu.getCraftSlots());
                    sp.getInventory().add(new ItemStack(out));
                    sp.sendSystemMessage(Component.literal("\u00a7e[Vysache] Forged " + out.getDescription().getString() + "!"));
                } else {
                    sp.sendSystemMessage(Component.literal("\u00a7c[Vysache] Missing required shards for forging."));
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    private SLFNetwork() {}
}
