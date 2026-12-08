package com.enka.visuals.combat;

import com.enka.visuals.Sounds;
import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.world.WorldFx;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Util;

/**
 * Бой: запоминает, кого ударил игрок, проигрывает звук крита и убийства.
 * Только чтение состояния клиента — ни одного пакета на сервер, удар не меняется.
 */
public final class CombatFx {
    private CombatFx() { }

    private static LivingEntity target;
    private static long targetTime;
    private static boolean killPlayed;

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null && player == mc.player) onAttack(mc.player, entity);
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> tick());
    }

    private static void onAttack(PlayerEntity player, Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive()) return;
        boolean crit = isCrit(player);
        target = living;
        targetTime = Util.getMeasuringTimeMs();
        killPlayed = false;
        EnkaConfig c = EnkaConfig.get();
        if (crit && c.critSound) playCrit();
        WorldFx.onHit(living, crit);
    }

    /** Ванильные условия крита (проверка на клиенте, как у вида частиц крита). */
    public static boolean isCrit(PlayerEntity p) {
        return p.getAttackCooldownProgress(0.5f) > 0.9f
                && p.fallDistance > 0.0
                && !p.isOnGround()
                && !p.isClimbing()
                && !p.isTouchingWater()
                && !p.hasStatusEffect(StatusEffects.BLINDNESS)
                && !p.hasVehicle()
                && !p.isSprinting();
    }

    private static void tick() {
        if (target == null) return;
        long age = Util.getMeasuringTimeMs() - targetTime;
        if (!killPlayed && isDead(target) && age < 3000) {
            killPlayed = true;
            if (EnkaConfig.get().killSound) playKill();
            WorldFx.onKill(target);
        }
        if (age > 5000) target = null;
    }

    private static boolean isDead(LivingEntity e) {
        return e.isDead() || e.getHealth() <= 0f
                || (e.isRemoved() && e.getRemovalReason() == Entity.RemovalReason.KILLED);
    }

    /** Текущая цель для маркера и TargetHUD (последние 4 секунды после удара). */
    public static LivingEntity currentTarget() {
        if (target == null) return null;
        if (Util.getMeasuringTimeMs() - targetTime > 4000) return null;
        if (target.isRemoved()) return null;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.world.getEntityById(target.getId()) != target) return null;
        return target;
    }

    public static void playKill() {
        EnkaConfig c = EnkaConfig.get();
        Sounds.play(Sounds.of(c.killSoundType.id), c.killVolume, 1f);
    }

    public static void playCrit() {
        EnkaConfig c = EnkaConfig.get();
        Sounds.play(Sounds.of(c.critSoundType.id), c.critVolume, 0.95f + (float) Math.random() * 0.1f);
    }
}
