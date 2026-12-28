package io.github.mcdia1.engender.compat.draconicevolution;

import io.github.mcdia1.engender.entity.tier6.GuardianPhase;
import net.minecraft.util.RandomSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.net.URL;
import java.net.URLClassLoader;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DraconicCompatTest {
    @Test void normalAttackPoolAgreesWithTheInstalledReleaseWhenPresent() {
        boolean installed = getClass().getResource("/com/brandon3055/draconicevolution/entity/guardian/control/PhaseType.class") != null;
        var expected = RandomSource.create(554);
        var actual = RandomSource.create(554);
        for (int i = 0; i < 2000; i++) {
            GuardianPhase phase = installed ? DraconicIntegration.normalAttack(actual) : DraconicCompat.normalAttack(actual);
            assertEquals(GuardianPhase.fallback(expected.nextInt(480)), phase);
        }
    }


    @Test void commonEntryPointsLinkWithoutTheThreeMods() throws Exception {
        URL classes = DraconicCompat.class.getProtectionDomain().getCodeSource().getLocation();
        try (var isolated = new URLClassLoader(new URL[]{classes}, getClass().getClassLoader()) {
            @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith("com.brandon3055.") || name.startsWith("codechicken."))
                    throw new ClassNotFoundException(name);
                if (!name.startsWith("io.github.mcdia1.engender.")) return super.loadClass(name, resolve);
                Class<?> type = findLoadedClass(name);
                if (type == null) type = findClass(name);
                if (resolve) resolveClass(type);
                return type;
            }
        }) {
            assertThrows(ClassNotFoundException.class, () -> isolated.loadClass("com.brandon3055.draconicevolution.DraconicEvolution"));
            String root = "io.github.mcdia1.engender.";
            for (String name : new String[]{"EngenderMod", "block.FusionBlockEntity", "entity.base.EntityFriendlyCreature",
                    "entity.tier3.EntityZombie", "entity.tier3.EntitySkeleton", "entity.tier5.EntityWither",
                    "entity.tier5.EntityEnderDragon", "entity.tier6.EntityCommandBlockWither", "entity.effect.EffectRay",
                    "entity.base.DragonCompanion", "entity.tier6.EntityChaosGuardian", "entity.projectile.ChaosBolt",
                    "entity.tier6.GuardianBody", "entity.tier6.GuardianShieldCrystal", "entity.tier6.GuardianLaser",
                    "client.renderer.FriendlyRenderers", "combat.FriendlyDamage", "entity.tier6.GuardianWither", "entity.tier6.GuardianFlight", "entity.tier6.GuardianSalvo",
                    "item.SummonItem", "block.FusionRecipes", "client.renderer.FriendlyDragonRenderer", "client.renderer.ChaosBoltRenderer"}) {
                Class<?> type = Class.forName(root + name, false, isolated);
                type.getDeclaredMethods();
                type.getDeclaredFields();
            }
            Class<?> bridge = Class.forName(DraconicCompat.class.getName(), true, isolated);
            assertFalse((Boolean) bridge.getMethod("loaded").invoke(null));
        }
    }
}
