package io.github.mcdia1.engender.compat.cataclysm;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import static org.junit.jupiter.api.Assertions.*;

/** Inspect the release bytecode without loading Cataclysm or starting a game. */
class LeviathanInjectionTest {
    @Test
    @EnabledIfEnvironmentVariable(named = "CATACLYSM_JAR", matches = ".+")
    void eachConfiguredHookMatchesTheRelease() throws IOException {
        try (JarFile jar = new JarFile(System.getenv("CATACLYSM_JAR"));
             InputStream config = getClass().getResourceAsStream("/ageofminecraft.leviathan.mixins.json")) {
            var json = JsonParser.parseReader(new InputStreamReader(config)).getAsJsonObject();
            for (var name : json.getAsJsonArray("mixins")) {
                String path = json.get("package").getAsString().replace('.', '/') + "/" + name.getAsString() + ".class";
                ClassNode mixin = read(getClass().getResourceAsStream("/" + path));
                var annotation = mixin.invisibleAnnotations.stream().filter(a -> a.desc.endsWith("/Mixin;")).findFirst().orElseThrow();
                assertTrue(mixin.invisibleAnnotations.stream().anyMatch(a -> a.desc.endsWith("/Pseudo;")));
                for (String type : value(annotation, "targets", List.<String>of())) {
                    var entry = jar.getJarEntry(type.replace('.', '/') + ".class");
                    assertNotNull(entry, type);
                    ClassNode target = read(jar.getInputStream(entry));
                    if (name.getAsString().equals("LeviathanBodyMixin")) {
                        for (var accessor : LeviathanHooks.class.getDeclaredMethods()) {
                            String desc = org.objectweb.asm.Type.getMethodDescriptor(accessor);
                            assertTrue(target.methods.stream().anyMatch(m -> m.name.equals(accessor.getName())
                                    && m.desc.equals(desc) && java.lang.reflect.Modifier.isPublic(m.access)), accessor.getName());
                        }
                    }
                    for (var field : mixin.fields) {
                        if (field.visibleAnnotations != null && field.visibleAnnotations.stream().anyMatch(a -> a.desc.endsWith("/Shadow;"))) {
                            assertTrue(target.fields.stream().anyMatch(f -> f.name.equals(field.name) && f.desc.equals(field.desc)), field.name);
                        }
                    }
                    for (var hook : mixin.methods) {
                        if (hook.visibleAnnotations == null) continue;
                        for (var injection : hook.visibleAnnotations) {
                            if (!injection.desc.contains("/injection/")) continue;
                            Object raw = value(injection, "at", (Object) null);
                            AnnotationNode at = (AnnotationNode) (raw instanceof List<?> list ? list.getFirst() : raw);
                            String invoke = value(at, "target", "");
                            int matches = 0;
                            for (String selector : value(injection, "method", List.<String>of())) {
                                var method = target.methods.stream().filter(m -> m.name.equals(selector)
                                        || (m.name + m.desc).equals(selector)).findFirst()
                                        .orElseThrow(() -> new AssertionError(type + "." + selector));
                                if (invoke.isEmpty()) {
                                    matches++;
                                    continue;
                                }
                                int calls = 0;
                                for (var insn : method.instructions) {
                                    if (insn instanceof MethodInsnNode call
                                            && invoke.equals("L" + call.owner + ";" + call.name + call.desc)) calls++;
                                }
                                int ordinal = value(at, "ordinal", -1);
                                matches += ordinal < 0 ? calls : calls > ordinal ? 1 : 0;
                            }
                            assertTrue(matches >= value(injection, "require", 1), type + "." + hook.name + " " + invoke);
                        }
                    }
                }
            }
        }
    }

    private static ClassNode read(InputStream stream) throws IOException {
        try (stream) {
            ClassNode type = new ClassNode();
            new ClassReader(stream).accept(type, ClassReader.SKIP_DEBUG);
            return type;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T value(AnnotationNode annotation, String name, T fallback) {
        for (int i = 0; i < annotation.values.size(); i += 2) {
            if (annotation.values.get(i).equals(name)) return (T) annotation.values.get(i + 1);
        }
        return fallback;
    }
}
