package com.apexsupercars.client;

import com.apexsupercars.ModConfig;
import com.apexsupercars.ModSounds;
import com.apexsupercars.entity.SupercarEntity;
import com.apexsupercars.entity.SupercarPhysics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

public final class SupercarSoundManager {
    private static EngineSoundInstance activeSound = null;

    private SupercarSoundManager() {}

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            stop();
            return;
        }
        if (mc.player.getVehicle() instanceof SupercarEntity car && !car.isWrecked()) {
            if (activeSound == null || activeSound.isStopped() || activeSound.car != car) {
                stop();
                activeSound = new EngineSoundInstance(car);
                mc.getSoundManager().play(activeSound);
            }
        } else {
            stop();
        }
    }

    public static void stop() {
        if (activeSound != null) {
            activeSound.stopNow();
            activeSound = null;
        }
    }

    private static final class EngineSoundInstance extends AbstractTickableSoundInstance {
        final SupercarEntity car;

        EngineSoundInstance(SupercarEntity car) {
            super(ModSounds.ENGINE_LOOP.get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.car = car;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.25f;
            this.pitch = 0.72f;
        }

        void stopNow() {
            this.stop();
        }

        @Override
        public void tick() {
            if (car.isRemoved() || car.isWrecked() || (!car.isInfiniteFuel() && car.getFuel() <= 0.01f)
                    || car.getControllingPassenger() == null) {
                this.stop();
                return;
            }
            this.x = (float) car.getX();
            this.y = (float) car.getY();
            this.z = (float) car.getZ();

            double absSpeed = Math.abs(car.getSpeed());
            double top = ModConfig.COMMON.baseTopSpeed.get() * car.getSpeedMult();
            int gear = Math.max(1, car.getGear());
            float rpm = SupercarPhysics.computeRpmNorm(absSpeed, top, gear);
            this.pitch = 0.65f + rpm * 1.15f + (gear - 1) * 0.06f;
            this.volume = (float) Math.min(0.85, 0.24 + absSpeed * 0.22);
        }
    }
}
