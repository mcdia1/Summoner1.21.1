package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyGolem;
import io.github.mcdia1.engender.entity.tier2.EntityVillager;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class EntityIronGolem extends FriendlyGolem {
    public EntityIronGolem(EntityType<? extends EntityIronGolem> type, Level level) {
        super(type, level, 2.5, .6, 15, false);
        xpReward = 20;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.0, 48.0F, 8.0F));
        goalSelector.addGoal(3, new FriendlyMeleeGoal(this, 1.0));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.67, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!(level() instanceof ServerLevel world) || !(victim instanceof LivingEntity living) || !validTarget(living)) return false;
        if (living instanceof net.minecraft.world.entity.monster.ZombieVillager zombie) {
            var villager = EntityType.VILLAGER.create(world);
            if (villager == null) return false;
            villager.setVillagerData(zombie.getVillagerData());
            villager.setBaby(zombie.isBaby());
            villager.setCustomName(zombie.getCustomName());
            villager.moveTo(zombie.position(), zombie.getYRot(), zombie.getXRot());
            villager.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200));
            if (!world.addFreshEntity(villager)) return false;
            zombie.discard();
            return true;
        }
        if (living instanceof EntityZombie zombie && zombie.villagerProfession() >= 0) {
            EntityVillager villager = FriendlyEntities.VILLAGER.get().create(world);
            if (villager == null) return false;
            villager.setProfession(zombie.villagerProfession());
            villager.setBaby(zombie.isBaby());
            villager.setCustomName(zombie.getCustomName());
            villager.moveTo(zombie.position(), zombie.getYRot(), zombie.getXRot());
            villager.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200));
            if (!addAlly(world, villager)) return false;
            zombie.discard();
            return true;
        }
        if (living instanceof EntityVillager villager && getOwnerUUID() != null) {
            villager.setOwnerId(getOwnerUUID());
            setTarget(null);
            return true;
        }
        return super.doHurtTarget(victim);
    }

    public boolean offeringFlower() { return variant() > 0; }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world)) return;
        if (!combatReady() || isInvisible() || isVehicle() || isPassenger() || enemy() != null || hurtTime > 0) {
            if (offeringFlower()) variant(0);
        } else if (offeringFlower()) variant(variant() - 1);
        else if (random.nextInt(100) == 0) {
            Player near = world.getNearestPlayer(this, 8);
            if (near != null && isAlliedTo(near)) variant(100);
        }
    }
}
