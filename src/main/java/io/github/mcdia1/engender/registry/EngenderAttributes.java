package io.github.mcdia1.engender.registry;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.registries.DeferredRegister;

import static io.github.mcdia1.engender.EngenderMod.MOD_ID;

public final class EngenderAttributes {
    static final DeferredRegister<Attribute> REGISTRY = DeferredRegister.create(Registries.ATTRIBUTE, MOD_ID);

    public static final Holder<Attribute> VIGOR = stat("vigor");
    public static final Holder<Attribute> STRENGTH = stat("strength");
    public static final Holder<Attribute> STAMINA = stat("stamina");
    public static final Holder<Attribute> INTELLIGENCE = stat("intelligence");
    public static final Holder<Attribute> DEXTERITY = stat("dexterity");
    public static final Holder<Attribute> AGILITY = stat("agility");
    // The original attribute name and translation key use two t's.
    public static final Holder<Attribute> FITTNESS = ranged("fittness", 1.0, 0.01, Double.MAX_VALUE);

    private EngenderAttributes() {}

    private static Holder<Attribute> stat(String path) {
        return ranged(path, 9.0, 1.0, 100.0);
    }

    private static Holder<Attribute> ranged(String path, double initial, double minimum, double maximum) {
        return REGISTRY.register(path, () ->
                new RangedAttribute("engender." + path, initial, minimum, maximum).setSyncable(true));
    }

    /** Extend a mob's own builder once, after attribute registration. */
    public static AttributeSupplier.Builder addFriendlyStats(AttributeSupplier.Builder builder) {
        return builder.add(VIGOR).add(STRENGTH).add(STAMINA).add(INTELLIGENCE)
                .add(DEXTERITY).add(AGILITY).add(FITTNESS);
    }
}
