package io.github.mcdia1.engender.entity.tier6;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An optional, untracked DE body. Only the friendly parent may move in the world. */
public interface GuardianBody {
    void goal(Vec3 target, double speed, boolean aggressive, boolean agile);
    EntityChaosGuardian host();
    default List<Entity> enemies(List<Entity> nearby) {
        EntityChaosGuardian parent = host();
        if (!parent.combatReady() || !parent.isAddedToLevel() || parent.isCharging()) return List.of();
        return nearby.stream().filter(e -> e instanceof net.minecraft.world.entity.LivingEntity target
                && parent.validTarget(target)).toList();
    }

    void step();
    void barrage(BlockPos center);

    interface FriendlyPattern {
        boolean fire(Entity shot);
    }

    Vec3 point(int slot);
    AABB bounds(int slot);
}
