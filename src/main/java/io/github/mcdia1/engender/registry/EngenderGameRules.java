package io.github.mcdia1.engender.registry;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;
import net.minecraft.world.level.GameRules.Type;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

public enum EngenderGameRules {
    FRIENDLY_FIRE("friendlyFire", Category.MOBS),
    DISABLE_EXP_ITEM_DROPS("disableExpItemDrops", Category.DROPS),
    DISABLE_CORPSES("disableCorpses", Category.MOBS);

    private final String id;
    private final Category category;
    private Key<BooleanValue> key;

    EngenderGameRules(String id, Category category) {
        this.id = id;
        this.category = category;
    }

    public Key<BooleanValue> key() {
        return Objects.requireNonNull(key, "Game rule requested before common setup: " + id);
    }

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(EngenderGameRules::register);
    }

    private static void register() {
        // The legacy names are global. Reuse an existing boolean rule without changing its default.
        Map<String, Key<BooleanValue>> existing = new HashMap<>();
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public void visitBoolean(Key<BooleanValue> key, Type<BooleanValue> type) {
                existing.put(key.getId(), key);
            }
        });
        for (EngenderGameRules rule : values()) {
            rule.key = existing.computeIfAbsent(rule.id,
                    name -> GameRules.register(name, rule.category, BooleanValue.create(false)));
        }
    }
}
