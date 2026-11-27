package net.bdew.generators.test;

import net.bdew.lib.data.DataSlotFloat;
import net.bdew.lib.data.base.UpdateKind;
import net.bdew.lib.multiblock.data.DataSlotModuleKinds;
import net.bdew.lib.multiblock.data.DataSlotPosSet;
import net.bdew.lib.power.DataSlotPower;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import scala.Option;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies real SNBT save fixtures from 1.7.0.x (legacy Float power, no moduleKinds)
 * and 1.7.0.4+ (Double power + moduleKinds) deserialize losslessly without error.
 */
class SaveCompatibilityFixtureTest {

    private static CompoundTag loadFixture(String name) throws Exception {
        try (InputStream in = SaveCompatibilityFixtureTest.class.getResourceAsStream("/fixtures/" + name)) {
            assertNotNull(in, "Missing fixture: " + name);
            String snbt = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return TagParser.parseTag(snbt);
        }
    }

    @Test
    void legacy170FuelTurbineSaveLoadsLosslessly() throws Exception {
        CompoundTag tag = loadFixture("legacy_1_7_0_fuel_turbine.snbt");
        CoreMathAndLogicTest.StubContainer container = new CoreMathAndLogicTest.StubContainer();

        DataSlotPower power = new DataSlotPower("power", container);
        DataSlotFloat maxFe = new DataSlotFloat("maxFEPerTick", container, 0.0f);
        DataSlotFloat burnTime = new DataSlotFloat("burnTime", container, 0.0f);
        DataSlotFloat efficiency = new DataSlotFloat("fuelConsumptionMultiplier", container, 0.0f);
        DataSlotPosSet modules = new DataSlotPosSet("modules", container);
        DataSlotModuleKinds kinds = new DataSlotModuleKinds("moduleKinds", container);

        power.load(tag, UpdateKind.SAVE());
        maxFe.load(tag, UpdateKind.SAVE());
        burnTime.load(tag, UpdateKind.SAVE());
        efficiency.load(tag, UpdateKind.SAVE());
        modules.load(tag, UpdateKind.SAVE());
        kinds.load(tag, UpdateKind.SAVE());

        assertEquals(25_000_000.0, power.stored(), 1.0);
        assertEquals(1500.0f, ((Number) maxFe.value()).floatValue(), 1e-6f);
        assertEquals(4.5f, ((Number) burnTime.value()).floatValue(), 1e-6f);
        assertEquals(1.85f, ((Number) efficiency.value()).floatValue(), 1e-6f);
        assertEquals(3, modules.set().size());
        assertTrue(modules.set().contains(new BlockPos(10, 64, 20)));
        assertTrue(modules.set().contains(new BlockPos(11, 64, 20)));
        assertTrue(modules.set().contains(new BlockPos(12, 64, 20)));
        // Legacy save had no moduleKinds yet -> empty map without throwing
        assertFalse(kinds.contains(new BlockPos(10, 64, 20)));
    }

    @Test
    void modern1704MultiblockSavePreservesDoublePowerAndModuleKinds() throws Exception {
        CompoundTag tag = loadFixture("modern_1_7_0_4_multiblock.snbt");
        CoreMathAndLogicTest.StubContainer container = new CoreMathAndLogicTest.StubContainer();

        DataSlotPower power = new DataSlotPower("power", container);
        DataSlotPosSet modules = new DataSlotPosSet("modules", container);
        DataSlotModuleKinds kinds = new DataSlotModuleKinds("moduleKinds", container);

        power.load(tag, UpdateKind.SAVE());
        modules.load(tag, UpdateKind.SAVE());
        kinds.load(tag, UpdateKind.SAVE());

        assertEquals(75_000_000.5, power.stored(), 1e-9);
        assertEquals(2, modules.set().size());
        assertEquals(
                Option.apply(ResourceLocation.fromNamespaceAndPath("advgenerators", "power_capacitor_tier3")),
                kinds.get(new BlockPos(-4, 70, 12))
        );
        assertEquals(
                Option.apply(ResourceLocation.fromNamespaceAndPath("advgenerators", "turbine_tier5")),
                kinds.get(new BlockPos(-3, 70, 12))
        );
    }
}
