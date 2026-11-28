package io.github.mike3ex.districtfps;

import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class SeamCombat {
    private static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(DistrictFps.MOD_ID, "seam"));

    private SeamCombat() {}

    static SeamPackets.Feedback fire(ServerPlayer shooter, Predicate<ServerPlayer> eligible,
            Predicate<ServerPlayer> enemy) {
        ServerLevel arena = shooter.serverLevel();
        Vec3 origin = shooter.getEyePosition();
        Vec3 end = origin.add(shooter.getLookAngle().scale(SeamWeapon.RANGE));
        var terrain = arena.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
            shooter));
        boolean blocked = terrain.getType() != HitResult.Type.MISS;
        Vec3 impact = blocked ? terrain.getLocation() : end;
        double closest = blocked ? origin.distanceToSqr(impact) : Double.POSITIVE_INFINITY;
        ServerPlayer target = null;
        for (ServerPlayer candidate : arena.players()) {
            if (candidate == shooter || !eligible.test(candidate)) {
                continue;
            }
            var hitbox = candidate.getBoundingBox();
            Vec3 hit = hitbox.contains(origin) ? origin : hitbox.clip(origin, end).orElse(null);
            if (hit != null && origin.distanceToSqr(hit) < closest) {
                closest = origin.distanceToSqr(hit);
                target = candidate;
                impact = hit;
            }
        }

        arena.playSound(shooter, origin.x, origin.y, origin.z, SoundEvents.FIREWORK_ROCKET_BLAST,
            SoundSource.PLAYERS, 0.55F, 0.68F);
        Vec3 flash = origin.add(shooter.getLookAngle().scale(0.35));
        for (ServerPlayer viewer : arena.players()) {
            if (viewer != shooter) {
                arena.sendParticles(viewer, ParticleTypes.FLASH, false, flash.x, flash.y, flash.z, 1, 0, 0, 0, 0);
            }
        }
        if (blocked || target != null) {
            arena.sendParticles(ParticleTypes.END_ROD, impact.x, impact.y, impact.z, 3, 0.07, 0.07, 0.07, 0.02);
        }
        if (target == null || !enemy.test(target)) {
            return SeamPackets.Feedback.MISS;
        }

        var type = arena.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE);
        float health = target.getHealth();
        target.hurt(new DamageSource(type, shooter), SeamWeapon.DAMAGE);
        if (MatchRespawn.waiting(target)) {
            return SeamPackets.Feedback.DEFEAT;
        }
        return target.getHealth() < health ? SeamPackets.Feedback.HIT : SeamPackets.Feedback.MISS;
    }
}
