package io.github.mcdia1.engender.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.registry.EngenderRegistries;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

/** One instance per trigger. Vanilla owns listener lifetime and already completed criteria. */
public final class FriendlyTrigger extends SimpleCriterionTrigger<FriendlyTrigger.Instance> {
    private static Supplier<FriendlyTrigger> conversion, summon;

    public static void register() {
        conversion = EngenderRegistries.TRIGGERS.register("convert_mob", FriendlyTrigger::new);
        summon = EngenderRegistries.TRIGGERS.register("spawn_mob", FriendlyTrigger::new);
    }

    public record Instance(Optional<ContextAwarePredicate> player, Optional<EntityPredicate> entity)
            implements SimpleCriterionTrigger.SimpleInstance {
        private static final Codec<Instance> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                EntityPredicate.CODEC.optionalFieldOf("entity").forGetter(Instance::entity)
        ).apply(builder, Instance::new));
    }

    @Override public Codec<Instance> codec() { return Instance.CODEC; }

    public static void converted(ServerPlayer player, EntityFriendlyCreature mob) {
        conversion.get().fire(player, mob);
    }

    public static void summoned(ServerPlayer player, EntityFriendlyCreature mob) {
        summon.get().fire(player, mob);
    }

    private void fire(ServerPlayer player, EntityFriendlyCreature mob) {
        if (player.level() == mob.level() && mob.isAlive() && mob.isOwner(player)) {
            trigger(player, entry -> entry.entity().isEmpty() || entry.entity().get().matches(player, mob));
        }
    }
}
