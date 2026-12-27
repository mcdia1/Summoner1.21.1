package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.entity.tier4.EntityGuardian;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class EntityElderGuardian extends EntityGuardian {
    public EntityElderGuardian(EntityType<? extends EntityElderGuardian> type, Level level) {
        super(type, level);
        getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(10);
        xpReward = 50;
        setPersistenceRequired();
    }

    @Override protected boolean elder() { return true; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        boolean pulse = (tickCount + getId()) % 200 == 0;
        if (!pulse && tickCount % 20 != 0) return;
        for (Player player : level().players()) {
            if (!player.isAlive() || player.isSpectator() || distanceToSqr(player) >= 2500) continue;
            boolean ally = isAlliedTo(player);
            if (pulse && random.nextInt(20) == 0)
                affect(player, ally ? MobEffects.MOVEMENT_SPEED : MobEffects.MOVEMENT_SLOWDOWN, 1, 200);
            if (tickCount % 20 == 0) affect(player, ally ? MobEffects.DIG_SPEED : MobEffects.DIG_SLOWDOWN, 2, 100);
        }
    }

    private void affect(Player player, Holder<MobEffect> effect, int rank, int nausea) {
        MobEffectInstance old = player.getEffect(effect);
        if (old != null && old.getAmplifier() >= rank && old.getDuration() >= 1200 && tickCount != 40) return;
        player.addEffect(new MobEffectInstance(effect, 6000, rank, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, nausea, 0, true, false));
    }
}
