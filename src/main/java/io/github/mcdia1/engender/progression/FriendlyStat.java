package io.github.mcdia1.engender.progression;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.Locale;

/** Vanilla saves the bases. Each short key holds one additive modifier, never the effective value. */
public enum FriendlyStat {
    VIGOR("VGR", EngenderAttributes.VIGOR),
    STRENGTH("STR", EngenderAttributes.STRENGTH),
    STAMINA("STA", EngenderAttributes.STAMINA),
    INTELLIGENCE("INT", EngenderAttributes.INTELLIGENCE),
    DEXTERITY("DEX", EngenderAttributes.DEXTERITY),
    AGILITY("AGI", EngenderAttributes.AGILITY),
    FITTNESS("FIT", EngenderAttributes.FITTNESS);

    private final String key;
    private final Holder<Attribute> attribute;
    private final ResourceLocation modifierId;

    FriendlyStat(String key, Holder<Attribute> attribute) {
        this.key = key;
        this.attribute = attribute;
        modifierId = ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "growth/" + name().toLowerCase(Locale.ROOT));
    }

    public static void initialize(LivingEntity mob) {
        for (FriendlyStat stat : values()) {
            if (stat == VIGOR) continue;
            double base = switch (stat) {
                case FITTNESS -> 0.9 + mob.getRandom().nextFloat() * 0.2;
                case STAMINA -> mob.getType().is(EntityTypeTags.UNDEAD) ? 100 : stat.roll(mob);
                default -> stat.roll(mob);
            };
            mob.getAttribute(stat.attribute).setBaseValue(base);
        }
    }

    private double roll(LivingEntity mob) {
        return 4 + mob.getRandom().nextDouble() * 8;
    }

    public void increase(LivingEntity mob, double delta) {
        AttributeModifier current = mob.getAttribute(attribute).getModifier(modifierId);
        setBonus(mob, delta + (current == null ? 0 : current.amount()));
    }

    public void setBonus(LivingEntity mob, double amount) {
        if (mob.level().isClientSide() || !Double.isFinite(amount)) return;
        replace(mob.getAttribute(attribute), amount);
        if (this == VIGOR) {
            replace(mob.getAttribute(FITTNESS.attribute), amount * 0.3);
        }
    }

    private void replace(AttributeInstance instance, double amount) {
        instance.removeModifier(modifierId);
        if (amount != 0) {
            instance.addTransientModifier(new AttributeModifier(modifierId, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static void load(LivingEntity mob, CompoundTag tag) {
        for (FriendlyStat stat : values()) {
            double amount = tag.contains(stat.key, Tag.TAG_ANY_NUMERIC) ? tag.getDouble(stat.key) : 0;
            stat.setBonus(mob, Double.isFinite(amount) ? amount : 0);
        }
    }

    public static void save(LivingEntity mob, CompoundTag tag) {
        for (FriendlyStat stat : values()) {
            AttributeModifier modifier = mob.getAttribute(stat.attribute).getModifier(stat.modifierId);
            tag.putDouble(stat.key, modifier == null ? 0 : modifier.amount());
        }
    }
}
