package io.github.mcdia1.engender.entity.ai;

import io.github.mcdia1.engender.EngenderMod;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Do not permanently inject goals into another mod's mob. Only server ticks touch this table. */
@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class IllusionFear {
    private static final Map<PathfinderMob, Integer> ACTIVE = new WeakHashMap<>();

    private IllusionFear() {}

    public static void start(PathfinderMob mob) {
        ACTIVE.put(mob, 400);
    }

    @SubscribeEvent
    public static void flee(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof PathfinderMob mob) || mob.level().isClientSide() || ACTIVE.isEmpty()) return;
        Integer ticks = ACTIVE.get(mob);
        if (ticks == null) return;
        if (ticks <= 1 || !mob.isAlive()) ACTIVE.remove(mob);
        else ACTIVE.put(mob, ticks - 1);
        if (mob.isNoAi() || !mob.isAlive()) return;
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        if (ticks % 10 == 0 || mob.getNavigation().isDone()) {
            Vec3 pos = DefaultRandomPos.getPos(mob, 5, 4);
            if (pos != null) mob.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.5);
        }
    }
}
