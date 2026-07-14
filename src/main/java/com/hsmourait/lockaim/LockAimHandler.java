package com.hsmourait.lockaim;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = LockAim.MODID, value = Dist.CLIENT)
public class LockAimHandler {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!LockAimKeyMapping.get().isDown()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }

        Config.Mode mode = Config.CONFIG.mode.get();
        Optional<LivingEntity> target;

        if (mode == Config.Mode.GRAB) {
            target = findGrabTarget(player);
        } else if (mode == Config.Mode.ASSIST) {
            target = findAssistTarget(player);
        } else {
            return;
        }

        target.ifPresent(t -> lookAt(player, t));
    }

    // ---- Grab Mode ----
    private static Optional<LivingEntity> findGrabTarget(LocalPlayer player) {
        double radius = Config.CONFIG.grabSearchRadius.get();
        List<LivingEntity> candidates = collectCandidates(player, radius, Config.CONFIG.grabObstacleCheck.get());

        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        Config.SearchMode searchMode = Config.CONFIG.grabSearchMode.get();
        if (searchMode == Config.SearchMode.CROSSHAIR) {
            Vec3 lookVec = player.getLookAngle();
            return candidates.stream().min(Comparator.comparingDouble(e -> {
                Vec3 toTarget = e.getEyePosition().subtract(player.getEyePosition()).normalize();
                return -lookVec.dot(toTarget);
            }));
        } else {
            // NEAREST
            return candidates.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        }
    }

    // ---- Assist Mode ----
    private static Optional<LivingEntity> findAssistTarget(LocalPlayer player) {
        double radius = Config.CONFIG.assistSearchRadius.get();
        double maxAngle = Config.CONFIG.assistSearchAngle.get();
        double maxAngleRad = Math.toRadians(maxAngle);
        boolean obstacleCheck = Config.CONFIG.assistObstacleCheck.get();

        Vec3 lookVec = player.getLookAngle();
        Vec3 eyePos = player.getEyePosition();

        AABB area = new AABB(
                eyePos.x - radius, eyePos.y - radius, eyePos.z - radius,
                eyePos.x + radius, eyePos.y + radius, eyePos.z + radius
        );

        List<LivingEntity> candidates = player.level().getEntitiesOfClass(LivingEntity.class, area, entity ->
                isValidTarget(entity, player)
        );

        return candidates.stream()
                .filter(entity -> {
                    // Angle check: is entity within the crosshair cone?
                    Vec3 toTarget = entity.getEyePosition().subtract(eyePos).normalize();
                    double dot = lookVec.dot(toTarget);
                    double angleRad = Math.acos(Mth.clamp(dot, -1.0, 1.0));
                    return angleRad <= maxAngleRad;
                })
                .filter(entity -> {
                    // Obstacle check
                    if (!obstacleCheck) return true;
                    Vec3 start = eyePos;
                    Vec3 end = entity.getEyePosition();
                    HitResult hitResult = player.level().clip(new ClipContext(
                            start, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player
                    ));
                    return hitResult.getType() != HitResult.Type.BLOCK;
                })
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
    }

    // ---- Shared helpers ----
    private static List<LivingEntity> collectCandidates(LocalPlayer player, double radius, boolean obstacleCheck) {
        Vec3 center = player.getEyePosition();
        AABB area = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );

        return player.level().getEntitiesOfClass(LivingEntity.class, area, entity ->
                isValidTarget(entity, player) && (!obstacleCheck || !hasObstacle(player, entity))
        );
    }

    private static boolean hasObstacle(LocalPlayer player, LivingEntity entity) {
        Vec3 start = player.getEyePosition();
        Vec3 end = entity.getEyePosition();
        HitResult hitResult = player.level().clip(new ClipContext(
                start, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player
        ));
        return hitResult.getType() == HitResult.Type.BLOCK;
    }

    private static boolean isValidTarget(LivingEntity entity, LocalPlayer player) {
        // Exclude self, dead entities, and spectators
        if (entity == player || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }

        // Entity list filter (shared between grab and assist)
        String entityTypeId = EntityType.getKey(entity.getType()).toString();
        List<? extends String> entityList = Config.CONFIG.entityList.get();
        boolean inList = entityList.contains(entityTypeId);

        Config.ListMode listMode = Config.CONFIG.listMode.get();
        if (listMode == Config.ListMode.BLACKLIST) {
            return !inList;
        } else {
            return inList;
        }
    }

    private static void lookAt(LocalPlayer player, LivingEntity target) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 targetPos = target.getEyePosition();
        Vec3 direction = targetPos.subtract(eyePos);

        double dx = direction.x;
        double dy = direction.y;
        double dz = direction.z;

        // Calculate yaw (horizontal rotation)
        double yawRad = Mth.atan2(dz, dx);
        float yaw = (float) Math.toDegrees(yawRad) - 90.0F;

        // Calculate pitch (vertical rotation)
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        float pitch = (float) -Math.toDegrees(Mth.atan2(dy, horizontalDistance));

        // Apply rotation
        player.setYRot(yaw);
        player.setXRot(Mth.clamp(pitch, -90.0F, 90.0F));

        // Update yRotO/xRotO to prevent snap-back
        player.yRotO = player.getYRot();
        player.xRotO = player.getXRot();
    }
}