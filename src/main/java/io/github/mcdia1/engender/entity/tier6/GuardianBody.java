package io.github.mcdia1.engender.entity.tier6;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An optional, untracked DE body. Only the friendly parent may move in the world. */
public interface GuardianBody {
    void step();
    Vec3 point(int slot);
    AABB bounds(int slot);
}
