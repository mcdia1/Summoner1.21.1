package io.github.mcdia1.engender.client.renderer;

import io.github.mcdia1.engender.entity.tier1.EntitySheep;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;

// Vanilla SheepModel is bounded to vanilla Sheep. Reuse its baked parts for both layers.
final class FriendlySheepModel extends QuadrupedModel<EntitySheep> {
    private float headAngle;

    FriendlySheepModel(ModelPart root) {
        super(root, false, 8, 4, 2, 2, 24);
    }

    @Override
    public void prepareMobModel(EntitySheep sheep, float swing, float amount, float partial) {
        super.prepareMobModel(sheep, swing, amount, partial);
        int ticks = sheep.grazingTicks();
        float down = ticks <= 0 ? 0 : ticks < 4 ? (ticks - partial) / 4
                : ticks <= 36 ? 1 : (40 - ticks + partial) / 4;
        head.y = 6 + 9 * down;
        headAngle = ticks > 4 && ticks <= 36
                ? Mth.PI / 5 + 0.2199115F * Mth.sin((ticks - 4 - partial) / 32 * 28.7F)
                : ticks > 0 ? Mth.PI / 5 : sheep.getXRot() * Mth.DEG_TO_RAD;
    }

    @Override
    public void setupAnim(EntitySheep sheep, float swing, float amount, float age, float yaw, float pitch) {
        super.setupAnim(sheep, swing, amount, age, yaw, pitch);
        head.xRot = headAngle;
    }

    static int woolColor(EntitySheep sheep, float partial) {
        if (!sheep.rainbow()) return Sheep.getColor(sheep.color());
        int index = sheep.tickCount / 25 + sheep.getId();
        return FastColor.ARGB32.lerp((sheep.tickCount % 25 + partial) / 25,
                Sheep.getColor(DyeColor.byId(index & 15)), Sheep.getColor(DyeColor.byId((index + 1) & 15)));
    }
}
