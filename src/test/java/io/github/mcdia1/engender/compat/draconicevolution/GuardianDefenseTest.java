package io.github.mcdia1.engender.compat.draconicevolution;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import static org.junit.jupiter.api.Assertions.*;

/** Check the actual optional mod without initializing its registries or launching Minecraft. */
class GuardianDefenseTest {
    private static final String PATH = "com/brandon3055/draconicevolution/entity/guardian/";

    private static ClassNode read(InputStream input) throws IOException {
        try (input) {
            ClassNode node = new ClassNode();
            new ClassReader(input).accept(node, ClassReader.SKIP_DEBUG);
            return node;
        }
    }

    private static ClassNode nativeClass(String name) throws IOException {
        try (var jar = new JarFile(System.getProperty("engender.draconicJar"))) {
            return read(jar.getInputStream(jar.getJarEntry(PATH + name + ".class")));
        }
    }

    private static MethodNode method(ClassNode owner, String name) {
        return owner.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }

    private static Stream<MethodInsnNode> calls(MethodNode method) {
        return Arrays.stream(method.instructions.toArray())
                .filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast);
    }

    @Test void nativeAttackReadsCompanionCrystalCountAndCallsHealthOverride() throws IOException {
        var guardian = nativeClass("DraconicGuardianEntity");
        var manager = nativeClass("GuardianFightManager");
        var proxy = read(getClass().getResourceAsStream("DraconicGuardianBody.class"));
        var attack = method(guardian, "attackEntityPartFrom");
        assertEquals(1, calls(method(proxy, "defend")).filter(c -> c.owner.equals(guardian.name)
                && c.getOpcode() == Opcodes.INVOKESPECIAL && c.name.equals(attack.name) && c.desc.equals(attack.desc)).count());
        assertTrue(calls(attack).anyMatch(c -> c.owner.equals(manager.name) && c.name.equals("onGuardianAttacked")));
        assertTrue(calls(method(manager, "onGuardianAttacked")).anyMatch(c ->
                c.getOpcode() == Opcodes.INVOKEVIRTUAL && c.name.equals("getNumAliveCrystals")));
        var callback = method(proxy, "attackDragonFrom");
        assertTrue(calls(attack).anyMatch(c -> c.getOpcode() == Opcodes.INVOKEVIRTUAL
                && c.name.equals(callback.name) && c.desc.equals(callback.desc)));
    }

    @Test void cooldownAndSoundHooksMatchInstalledGuardian() throws IOException {
        var guardian = nativeClass("DraconicGuardianEntity");
        assertTrue(guardian.fields.stream().anyMatch(f -> f.name.equals("hitCoolDown") && f.desc.equals("I")));
        assertEquals("()V", method(guardian, "aiStep").desc);
        var mixin = read(getClass().getResourceAsStream("mixin/DraconicBodyMixin.class"));
        var sound = method(mixin, "engender$islandSound");
        assertEquals(1, calls(method(guardian, "attackEntityPartFrom")).filter(c ->
                c.owner.equals("com/brandon3055/brandonscore/network/BCoreNetwork")
                && c.name.equals("sendSound") && c.getOpcode() == Opcodes.INVOKESTATIC
                && c.desc.equals(sound.desc.replace(")Z", ")V"))).count());
    }
}
