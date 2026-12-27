package io.github.mcdia1.engender.entity.base;

import java.util.EnumMap;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;

/** One active spell, a locked recipient, and independent cooldowns counted from preparation. */
public abstract class FriendlySpellcaster extends FriendlySpecies {
    protected enum Spell {
        CONVERT(10, 20, 10), REINFORCE(20, 40, 0), CHANGE(20, 60, 2400), WOLOLO(40, 40, 40),
        SUMMON(20, 60, 400), METEOR(20, 40, 1200), LIGHTNING(20, 40, 240), BOLT(20, 40, 80),
        SPRAY(20, 40, 120), DISINTEGRATE(20, 40, 360), FROST(20, 40, 200),
        FIREBALL(20, 40, 160), MISSILE(20, 40, 160), FANGS(20, 40, 100),
        ILLUSION(20, 60, 200), DISGUISE(20, 40, 100), MIRROR(20, 20, 340),
        FEAR(20, 40, 500), BLIND(20, 20, 180), ALLY_MIRROR(20, 40, 100);

        final int warmup, duration, cooldown;
        Spell(int warmup, int duration, int cooldown) {
            this.warmup = warmup;
            this.duration = duration;
            this.cooldown = cooldown;
        }
    }

    private final EnumMap<Spell, Integer> delays = new EnumMap<>(Spell.class);
    private Spell spell;
    private LivingEntity recipient;
    private int warmup, remaining;

    protected FriendlySpellcaster(EntityType<? extends FriendlySpellcaster> type, Level level) {
        super(type, level);
        getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(5);
    }

    protected abstract void selectSpell(ServerLevel world, @Nullable LivingEntity enemy);
    protected abstract void release(ServerLevel world, Spell spell, LivingEntity target);

    protected final void delayMorph(int ticks) { delays.put(Spell.CHANGE, Math.max(0, ticks)); }

    protected final boolean ready(Spell choice) {
        return spell == null && remaining <= 0 && delays.getOrDefault(choice, 0) == 0;
    }

    protected final boolean prepare(Spell choice, LivingEntity target) {
        if (!ready(choice) || !eligible(choice, target)) return false;
        spell = choice;
        recipient = target;
        focus(target);
        action(choice.ordinal() + 1);
        warmup = choice.warmup;
        remaining = choice.duration;
        delays.put(choice, choice == Spell.LIGHTNING && isHero() && getSpecialAttackTimer() == 0 ? 1200 : choice.cooldown);
        stopUsingItem();
        freezeHorizontal();
        playSound(choice == Spell.SUMMON ? SoundEvents.EVOKER_PREPARE_SUMMON : SoundEvents.EVOKER_PREPARE_ATTACK, 1, 1);
        return true;
    }

    private boolean eligible(Spell choice, LivingEntity entity) {
        if (!combatReady() || entity == null || !entity.isAlive() || entity.isSpectator() || entity.level() != level()) return false;
        return switch (choice) {
            case DISGUISE -> !isWild() && enemy() == null;
            case WOLOLO -> enemy() == null && entity instanceof Sheep sheep
                    && sheep.getColor() == (isWild() ? DyeColor.BLUE : DyeColor.RED);
            case CONVERT -> getOwner() != null && entity instanceof EntityFriendlyCreature ally && ally.isWild()
                    && !ally.hasLimitedLife() && !ally.isHero() && !ally.getType().is(Tags.EntityTypes.BOSSES);
            case ILLUSION, REINFORCE, ALLY_MIRROR -> entity instanceof EntityFriendlyCreature ally
                    && !ally.isWild() && isAlliedTo(ally) && ally.combatReady()
                    && (choice != Spell.ILLUSION || enemy() == null && ally.illusionTicks() == 0)
                    && (choice != Spell.ALLY_MIRROR || enemy() != null && ally.mirrorTicks() == 0);
            default -> entity == enemy();
        };
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(-1, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override public boolean canUse() { return remaining > 0; }
            @Override public void tick() {
                getNavigation().stop();
                if (recipient != null) getLookControl().setLookAt(recipient, 30, 30);
            }
        });
    }

    private void interrupt() {
        spell = null;
        recipient = null;
        warmup = remaining = 0;
        focus(null);
        action(0);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world)) return;
        delays.replaceAll((key, ticks) -> Math.max(0, ticks - 1));
        if (!combatReady()) {
            if (spell != null) interrupt();
            else remaining = Math.max(0, remaining - 1);
            return;
        }
        if (remaining <= 0) {
            selectSpell(world, enemy());
            return;
        }
        if (spell != null && warmup > 0 && !eligible(spell, recipient)) {
            interrupt();
            return;
        }
        int elapsed = moraleTicks() > 0 ? 2 : 1;
        remaining -= elapsed;
        if (warmup > 0 && (warmup -= elapsed) <= 0) {
            playSound(SoundEvents.EVOKER_CAST_SPELL, 1, 1);
            release(world, spell, recipient);
        }
        if (remaining <= 0) interrupt();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!isAlive()) interrupt();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SpellTicks", remaining);
        CompoundTag timers = new CompoundTag();
        delays.forEach((choice, ticks) -> timers.putInt(choice.name(), ticks));
        tag.put("SpellCooldowns", timers);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // A runtime entity ID must never be rebound to a different recipient on reload.
        interrupt();
        remaining = Math.max(0, tag.getInt("SpellTicks"));
        CompoundTag timers = tag.getCompound("SpellCooldowns");
        for (Spell choice : Spell.values()) delays.put(choice, Math.max(0, timers.getInt(choice.name())));
    }
}
