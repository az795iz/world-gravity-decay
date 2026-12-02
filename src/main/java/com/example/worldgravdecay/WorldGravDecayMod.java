package com.example.worldgravdecay;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;

public class WorldGravDecayMod implements ModInitializer {
    public static final String MOD_ID = "worldgravdecay";

    // تبدأ الجاذبية بالتناقص تلقائياً بعد 1200 تيك (دقيقة واحدة من بدء العالم)
    private static final long DECAY_START_TICK = 1200L;

    // المدة الزمنية التي يستغرقها التناقص الكامل (12000 تيك = 10 دقائق)
    private static final long FULL_DECAY_DURATION = 12000L;

    // أقل نسبة للجاذبية تصل إليها (0.25 = ربع الجاذبية الطبيعية)
    private static final double MIN_GRAVITY_FACTOR = 0.25;

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);
    }

    private void onServerTick(MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }

        double gravityFactor = calculateGravityFactor(overworld.getTime());
        if (gravityFactor >= 0.999) {
            return;
        }

        int jumpAmplifier = calculateJumpAmplifier(gravityFactor);

        for (ServerWorld world : server.getWorlds()) {
            for (LivingEntity entity : world.iterateEntities()) {
                if (!entity.isAlive() || entity.hasNoGravity()) {
                    continue;
                }

                if (!entity.isOnGround() && entity.getVelocity().y < 0) {
                    double currentVy = entity.getVelocity().y;
                    double adjustedVy = currentVy * gravityFactor;
                    entity.setVelocity(entity.getVelocity().x, adjustedVy, entity.getVelocity().z);
                    entity.velocityModified = true;
                }

                if (jumpAmplifier >= 0) {
                    entity.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.JUMP_BOOST,
                        10,
                        jumpAmplifier,
                        true,
                        false
                    ));
                }
            }
        }
    }

    private double calculateGravityFactor(long worldTime) {
        if (worldTime <= DECAY_START_TICK) {
            return 1.0;
        }

        long elapsedSinceStart = worldTime - DECAY_START_TICK;
        double progress = Math.min(1.0, (double) elapsedSinceStart / FULL_DECAY_DURATION);
        return 1.0 - (progress * (1.0 - MIN_GRAVITY_FACTOR));
    }

    private int calculateJumpAmplifier(double gravityFactor) {
        if (gravityFactor > 0.75) {
            return 0;
        } else if (gravityFactor > 0.50) {
            return 1;
        } else if (gravityFactor > 0.35) {
            return 2;
        } else {
            return 3;
        }
    }
}
