package io.github.mcdia1.engender.entity.tier3;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public final class EntityMagmaCube extends EntitySlime {
    public EntityMagmaCube(EntityType<? extends EntityMagmaCube> type, Level level) {
        super(type, level);
        xpReward = 1;
    }

    @Override protected int extraDamage() { return 2; }
    @Override protected int shell() { return 2; }
    @Override protected int jumpDelay() { return 4 * super.jumpDelay(); }
    @Override protected float getJumpPower() { return .42F + .1F * size(); }
    @Override public boolean fireImmune() { return true; }
}
