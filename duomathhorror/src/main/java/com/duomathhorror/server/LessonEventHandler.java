package com.duomathhorror.server;

import com.duomathhorror.entity.DuolingoBirdEntity;
import com.duomathhorror.network.ModNetworking;
import com.duomathhorror.network.packet.HorrorStateS2CPacket;
import com.duomathhorror.network.packet.JumpscareS2CPacket;
import com.duomathhorror.network.packet.MathPromptS2CPacket;
import com.duomathhorror.registry.ModEntities;
import com.duomathhorror.registry.ModItems;
import com.duomathhorror.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.Random;

public class LessonEventHandler {
    private static final String TAG_ROOT = "DuoMathData";
    private static final int QUIZ_INTERVAL_TICKS = 1200; // 1 minute
    private static final int HIDE_TICKS = 600; // 30 seconds
    private static final int HUNT_TICKS = 2400; // 2 minutes
    private static final Random RNG = new Random();

    private static final String[] STREAK_PHRASES = {
            "Five in a row! Keep feeding me numbers, little scholar.",
            "Spanish or vanish? Today you chose math. Good.",
            "Your streak glows emerald. Do not let it rot.",
            "Hoot hoot! Five flawless answers!"
    };

    public static CompoundTag getData(ServerPlayer player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(TAG_ROOT)) {
            CompoundTag data = new CompoundTag();
            data.putInt("NextQuizTicks", QUIZ_INTERVAL_TICKS);
            data.putInt("CorrectStreak", 0);
            data.putInt("WrongStreak", 0);
            data.putInt("Anger", 0);
            data.putInt("HideTicks", 0);
            data.putInt("HuntTicks", 0);
            data.putBoolean("QuizPending", false);
            persistent.put(TAG_ROOT, data);
        }
        return persistent.getCompound(TAG_ROOT);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        CompoundTag data = getData(player);

        int hideTicks = data.getInt("HideTicks");
        int huntTicks = data.getInt("HuntTicks");

        if (hideTicks > 0) {
            hideTicks--;
            data.putInt("HideTicks", hideTicks);
            if (hideTicks == 0) {
                data.putInt("HuntTicks", HUNT_TICKS);
                spawnOrUpdateBird(player, DuolingoBirdEntity.PHASE_HUNT, 10);
                player.displayClientMessage(Component.literal("§4[DUO] §cIT IS HERE. SURVIVE 2 MINUTES!"), true);
            }
            if (hideTicks % 20 == 0) syncHud(player, data);
            return;
        }

        if (huntTicks > 0) {
            huntTicks--;
            data.putInt("HuntTicks", huntTicks);
            if (huntTicks == 0) {
                // Survived 2 minutes -> Bird returns apologetic & grants bonus reward
                data.putInt("Anger", 0);
                data.putInt("WrongStreak", 0);
                data.putInt("NextQuizTicks", QUIZ_INTERVAL_TICKS);
                spawnOrUpdateBird(player, DuolingoBirdEntity.PHASE_APOLOGY, 0);
                player.level().playSound(null, player.blockPosition(), ModSounds.APOLOGY_BELL.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                player.sendSystemMessage(Component.literal("§a[Duo Owl] §fI apologize for my monstrous tantrum... Never skip your math lesson again! Take this bonus reward."));
                player.getInventory().add(new ItemStack(ModItems.PENITENT_OWL_CROWN.get()));
                player.getInventory().add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));
                syncHud(player, data);
            } else if (huntTicks % 20 == 0) {
                syncHud(player, data);
            }
            return;
        }

        if (!data.getBoolean("QuizPending")) {
            int nextQuiz = data.getInt("NextQuizTicks") - 1;
            if (nextQuiz <= 0) {
                triggerMathQuiz(player);
            } else {
                data.putInt("NextQuizTicks", nextQuiz);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CompoundTag data = getData(player);
            data.putInt("CorrectStreak", 0);
            data.putInt("WrongStreak", 0);
            data.putInt("Anger", 0);
            data.putInt("HideTicks", 0);
            data.putInt("HuntTicks", 0);
            data.putBoolean("QuizPending", false);
            data.putInt("NextQuizTicks", QUIZ_INTERVAL_TICKS);
            syncHud(player, data);
            player.sendSystemMessage(Component.literal("§c[Duo Owl] You died. Your answer streak has been reset."));
        }
    }

    public static void triggerMathQuiz(ServerPlayer player) {
        CompoundTag data = getData(player);
        int anger = data.getInt("Anger");
        int a = 2 + RNG.nextInt(10 + anger * 2);
        int b = 2 + RNG.nextInt(10 + anger);
        boolean mult = anger >= 4 && RNG.nextBoolean();
        String prompt = mult ? (a + " × " + b + " = ?") : (a + " + " + b + " = ?");
        int expected = mult ? (a * b) : (a + b);

        data.putBoolean("QuizPending", true);
        data.putInt("ExpectedAnswer", expected);
        data.putInt("NextQuizTicks", QUIZ_INTERVAL_TICKS);

        spawnOrUpdateBird(player, DuolingoBirdEntity.PHASE_PASSIVE, anger);
        player.level().playSound(null, player.blockPosition(), ModSounds.QUIZ_CHIME.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MathPromptS2CPacket(prompt, anger));
    }

    public static void handleAnswer(ServerPlayer player, int submitted) {
        CompoundTag data = getData(player);
        if (!data.getBoolean("QuizPending")) return;
        data.putBoolean("QuizPending", false);
        int expected = data.getInt("ExpectedAnswer");

        if (submitted == expected) {
            int streak = data.getInt("CorrectStreak") + 1;
            int anger = Math.max(0, data.getInt("Anger") - 2);
            data.putInt("CorrectStreak", streak);
            data.putInt("WrongStreak", 0);
            data.putInt("Anger", anger);

            spawnOrUpdateBird(player, DuolingoBirdEntity.PHASE_HAPPY, anger);
            player.level().playSound(null, player.blockPosition(), ModSounds.STREAK_REWARD.get(), SoundSource.NEUTRAL, 1.0F, 1.1F);

            if (streak % 5 == 0) {
                String phrase = STREAK_PHRASES[RNG.nextInt(STREAK_PHRASES.length)];
                player.sendSystemMessage(Component.literal("§a[Duo Owl] §f" + phrase));
                player.getInventory().add(new ItemStack(ModItems.STREAK_EMERALD_FEATHER.get()));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            } else {
                player.sendSystemMessage(Component.literal("§a[Duo Owl] Correct! Streak: " + streak));
            }
        } else {
            int wrong = data.getInt("WrongStreak") + 1;
            int anger = Math.min(10, data.getInt("Anger") + 2);
            data.putInt("CorrectStreak", 0);
            data.putInt("WrongStreak", wrong);
            data.putInt("Anger", anger);

            player.level().playSound(null, player.blockPosition(), ModSounds.ANGRY_CRACK.get(), SoundSource.HOSTILE, 1.1F, 0.85F);
            if (wrong >= 10) {
                data.putInt("HideTicks", HIDE_TICKS);
                despawnNearbyBirds(player);
                player.sendSystemMessage(Component.literal("§4[Duo Owl] 10 WRONG IN A ROW! YOU HAVE 30 SECONDS TO HIDE."));
            } else {
                spawnOrUpdateBird(player, DuolingoBirdEntity.PHASE_ANGRY, anger);
                player.hurt(player.damageSources().mobAttack(player), 4.0F);
                player.sendSystemMessage(Component.literal("§c[Duo Owl] WRONG! (" + wrong + "/10)"));
            }
        }
        syncHud(player, data);
    }

    public static void triggerPhaseFromBook(ServerPlayer player, int phaseId) {
        CompoundTag data = getData(player);
        switch (phaseId) {
            case 0 -> triggerMathQuiz(player);
            case 1 -> {
                data.putInt("CorrectStreak", 4);
                data.putBoolean("QuizPending", true);
                data.putInt("ExpectedAnswer", 10);
                handleAnswer(player, 10);
            }
            case 2 -> {
                data.putInt("Anger", 8);
                data.putBoolean("QuizPending", true);
                data.putInt("ExpectedAnswer", 99);
                handleAnswer(player, -1);
            }
            case 3 -> {
                data.putInt("WrongStreak", 9);
                data.putBoolean("QuizPending", true);
                data.putInt("ExpectedAnswer", 99);
                handleAnswer(player, -1);
            }
            case 4 -> {
                data.putInt("HideTicks", 0);
                data.putInt("HuntTicks", HUNT_TICKS);
                spawnOrUpdateBird(player, DuolingoBirdEntity.PHASE_HUNT, 10);
                syncHud(player, data);
            }
            case 5 -> {
                spawnOrUpdateBird(player, DuolingoBirdEntity.PHASE_JUMPSCARE, 10);
                player.level().playSound(null, player.blockPosition(), ModSounds.JUMPSCARE_SCREECH.get(), SoundSource.HOSTILE, 1.3F, 0.9F);
                ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new JumpscareS2CPacket(45));
            }
            case 6 -> {
                data.putInt("HideTicks", 0);
                data.putInt("HuntTicks", 1);
            }
        }
    }

    private static void spawnOrUpdateBird(ServerPlayer player, int phase, int anger) {
        ServerLevel level = player.serverLevel();
        List<DuolingoBirdEntity> birds = level.getEntitiesOfClass(DuolingoBirdEntity.class, player.getBoundingBox().inflate(36));
        DuolingoBirdEntity bird;
        if (birds.isEmpty()) {
            bird = ModEntities.DUOLINGO_BIRD.get().create(level);
            if (bird == null) return;
            bird.moveTo(player.getX() + 4.5, player.getY(), player.getZ() + 4.5, 0, 0);
            level.addFreshEntity(bird);
        } else {
            bird = birds.get(0);
        }
        bird.setPhase(phase);
        bird.setAnger(anger);
    }

    private static void despawnNearbyBirds(ServerPlayer player) {
        player.serverLevel().getEntitiesOfClass(DuolingoBirdEntity.class, player.getBoundingBox().inflate(48))
                .forEach(Entity::discard);
    }

    public static void syncHud(ServerPlayer player, CompoundTag data) {
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new HorrorStateS2CPacket(
                        data.getInt("CorrectStreak"),
                        data.getInt("WrongStreak"),
                        data.getInt("Anger"),
                        data.getInt("HideTicks"),
                        data.getInt("HuntTicks")
                ));
    }
}
