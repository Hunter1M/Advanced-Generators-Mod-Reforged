package net.bdew.generators.test;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scans compiled classfile constant pools to guarantee:
 * 1. Dedicated-server safety: no common/server class references net/minecraft/client/*.
 * 2. Optional-mod isolation: no core class directly references optional mod APIs
 *    outside isolated integration / wrench-hook packages.
 */
class DedicatedServerBytecodeTest {

    private static Path projectDir() {
        return Path.of(System.getProperty("advgenerators.projectDir", ".")).toAbsolutePath().normalize();
    }

    private static boolean isClientOnlyClass(String rel) {
        String norm = rel.replace('\\', '/');
        return norm.contains("/gui/")
                || norm.contains("/render/")
                || norm.contains("/widgets/")
                || norm.contains("/jei/")
                || norm.contains("/emi/")
                || norm.contains("/jade/")
                || norm.contains("ClientHandler")
                || norm.contains("Client$")
                || norm.endsWith("/Client.class")
                || norm.contains("Gui")
                || norm.contains("Widget")
                || norm.contains("Screen")
                || norm.contains("Texture")
                || norm.contains("Icon")
                || norm.contains("GeneratorSound")
                || norm.contains("BlockModel")
                || norm.contains("FluidRenderer")
                || norm.contains("OutputFaceProperty")
                || norm.contains("OutputBlockColor")
                || norm.contains("ColorHandler")
                || norm.contains("ModelData")
                || norm.contains("EnhancedModelLoader")
                // IClientFluidTypeExtensions anonymous subclasses (only instantiated inside initializeClient)
                || norm.contains("registries/Fluids$$anon$")
                // Classes containing @OnlyIn(Dist.CLIENT) GuiGraphics draw methods or Screen switcher hooks
                || norm.contains("/sensors/")
                || norm.contains("/sensor/")
                || norm.contains("/container/switchable/Switcher");
    }

    private static boolean isIsolatedOptionalModClass(String rel) {
        String norm = rel.replace('\\', '/');
        return norm.contains("/integration/")
                || norm.contains("/items/wrench/CreateWrenchHook")
                || norm.contains("/items/wrench/IC2WrenchHook");
    }

    private static List<String> readConstantPoolUtf8(Path classFile) throws IOException {
        byte[] bytes = Files.readAllBytes(classFile);
        List<String> strings = new ArrayList<>();
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            int magic = in.readInt();
            if (magic != 0xCAFEBABE) return strings;
            in.readUnsignedShort(); // minor
            in.readUnsignedShort(); // major
            int cpCount = in.readUnsignedShort();
            for (int i = 1; i < cpCount; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1 -> strings.add(in.readUTF()); // CONSTANT_Utf8
                    case 3, 4 -> in.readInt();           // Integer, Float
                    case 5, 6 -> {                       // Long, Double (takes 2 slots)
                        in.readLong();
                        i++;
                    }
                    case 7, 8, 16, 19, 20 -> in.readUnsignedShort(); // Class, String, MethodType, Module, Package
                    case 9, 10, 11, 12, 17, 18 -> {      // Fieldref, Methodref, InterfaceMethodref, NameAndType, Dynamic, InvokeDynamic
                        in.readUnsignedShort();
                        in.readUnsignedShort();
                    }
                    case 15 -> {                         // MethodHandle
                        in.readUnsignedByte();
                        in.readUnsignedShort();
                    }
                    default -> throw new IOException("Unknown constant pool tag " + tag + " in " + classFile);
                }
            }
        }
        return strings;
    }

    private static List<Path> collectMainClasses() throws IOException {
        List<Path> out = new ArrayList<>();
        for (String dir : List.of("build/classes/scala/main", "build/classes/java/main")) {
            Path root = projectDir().resolve(dir);
            if (!Files.exists(root)) continue;
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".class")).forEach(out::add);
            }
        }
        return out;
    }

    @Test
    void noCommonOrServerClassReferencesMinecraftClient() throws IOException {
        List<Path> classes = collectMainClasses();
        assertFalse(classes.isEmpty(), "Expected compiled main classes under build/classes");

        List<String> leaks = new ArrayList<>();
        for (Path cls : classes) {
            String rel = projectDir().relativize(cls).toString().replace('\\', '/');
            if (isClientOnlyClass(rel)) continue;
            for (String utf8 : readConstantPoolUtf8(cls)) {
                if (utf8.contains("net/minecraft/client/")) {
                    leaks.add(rel + " -> " + utf8);
                    break;
                }
            }
        }
        assertTrue(leaks.isEmpty(),
                "Dedicated-server unsafe client references found in common classes:\n" + String.join("\n", leaks));
    }

    @Test
    void noCoreClassLeaksOptionalModDependencies() throws IOException {
        List<Path> classes = collectMainClasses();
        assertFalse(classes.isEmpty(), "Expected compiled main classes under build/classes");

        List<String> optionalPrefixes = List.of(
                "com/simibubi/create/",
                "ic2/",
                "aztech/modern_industrialization/",
                "com/portingdeadmods/indrec/",
                "mekanism/",
                "buildcraft/",
                "electrodynamics/",
                "voltaic/",
                "mezz/jei/",
                "dev/emi/emi/",
                "snownee/jade/",
                "mcjty/theoneprobe/"
        );

        List<String> leaks = new ArrayList<>();
        for (Path cls : classes) {
            String rel = projectDir().relativize(cls).toString().replace('\\', '/');
            if (isIsolatedOptionalModClass(rel)) continue;
            for (String utf8 : readConstantPoolUtf8(cls)) {
                if (utf8.contains("net/bdew/")) continue;
                for (String prefix : optionalPrefixes) {
                    if (utf8.startsWith(prefix) || utf8.contains("L" + prefix)) {
                        leaks.add(rel + " -> " + utf8);
                        break;
                    }
                }
            }
        }
        assertTrue(leaks.isEmpty(),
                "Optional mod references leaked outside isolated integration classes:\n" + String.join("\n", leaks));
    }
}
