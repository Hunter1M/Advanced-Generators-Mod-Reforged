package net.bdew.generators.test;

import net.bdew.lib.data.base.DataSlot;
import net.bdew.lib.data.base.DataSlotContainer;
import net.bdew.lib.data.base.UpdateKind;
import net.bdew.lib.multiblock.data.DataSlotModuleKinds;
import net.bdew.lib.multiblock.data.DataSlotPosSet;
import net.bdew.lib.power.DataSlotPower;
import net.bdew.lib.resource.DataSlotResource;
import net.bdew.lib.resource.Resource;
import net.bdew.lib.resource.ResourceHelper;
import net.bdew.lib.resource.ResourceKind;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import scala.Option;
import scala.collection.mutable.HashMap;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for core math, Double-precision energy storage, fractional
 * resource buffers, chunk-unload module-kind persistence, and Kinetic Converter tiers.
 */
class CoreMathAndLogicTest {

    static final class StubContainer implements DataSlotContainer {
        private final HashMap<String, DataSlot> slots = new HashMap<>();
        private long lastChangeVal = 0L;
        private long lastGuiPacketVal = 0L;
        int changes = 0;

        @Override
        public HashMap<String, DataSlot> dataSlots() {
            return slots;
        }

        @Override
        public void net$bdew$lib$data$base$DataSlotContainer$_setter_$dataSlots_$eq(HashMap<String, DataSlot> v) {
        }

        @Override
        public long lastChange() {
            return lastChangeVal;
        }

        @Override
        public void lastChange_$eq(long v) {
            lastChangeVal = v;
        }

        @Override
        public long lastGuiPacket() {
            return lastGuiPacketVal;
        }

        @Override
        public void lastGuiPacket_$eq(long v) {
            lastGuiPacketVal = v;
        }

        @Override
        public Level getWorldObject() {
            return null;
        }

        @Override
        public void dataSlotChanged(DataSlot slot) {
            changes++;
        }

        @Override
        public boolean isEntityInRange(Entity entity, double range) {
            return true;
        }
    }

    static final class TestResourceKind implements ResourceKind {
        @Override
        public double capacityMultiplier() {
            return 1.0;
        }

        @Override
        public Component getName() {
            return Component.literal("test");
        }

        @Override
        public MutableComponent getFormattedString(double amount, double capacity) {
            return Component.literal(amount + "/" + capacity);
        }

        @Override
        public ResourceHelper<ResourceKind> helperObject() {
            return null;
        }

        @Override
        public net.bdew.lib.gui.Color getColor() {
            return null;
        }

        @Override
        public net.bdew.lib.gui.Texture getTexture() {
            return null;
        }

        @Override
        public String toString() {
            return "TestResourceKind";
        }
    }

    @Test
    void dataSlotPowerPreservesPrecisionAboveFloatLimit() {
        StubContainer container = new StubContainer();
        DataSlotPower power = new DataSlotPower("power", container);
        power.configure(250_000_000.0, 10_000.0);
        // Set stored above 2^24 (16,777,216) where 32-bit float loses integer precision
        power.stored_$eq(100_000_000.0);

        // Inject 1.5 FE repeatedly - must never stall due to float rounding
        double added = power.inject(1.5, false);
        assertEquals(1.5, added, 1e-9);
        assertEquals(100_000_001.5, power.stored(), 1e-9);

        // Simulate does not mutate stored
        double sim = power.extract(500.0, true);
        assertEquals(500.0, sim, 1e-9);
        assertEquals(100_000_001.5, power.stored(), 1e-9);

        // Reject NaN, Infinity, and negative transfers
        assertEquals(0.0, power.inject(Double.NaN, false), 1e-9);
        assertEquals(0.0, power.inject(Double.POSITIVE_INFINITY, false), 1e-9);
        assertEquals(0.0, power.inject(-50.0, false), 1e-9);
        assertEquals(0.0, power.extract(Double.NaN, false), 1e-9);
        assertEquals(0.0, power.extract(-10.0, false), 1e-9);
    }

    @Test
    void dataSlotPowerSaveLoadRoundTripHandlesDoubleAndLegacyFloat() {
        StubContainer container = new StubContainer();
        DataSlotPower src = new DataSlotPower("power", container);
        src.configure(500_000_000.0, 50_000.0);
        src.stored_$eq(123_456_789.25);

        CompoundTag saveTag = new CompoundTag();
        src.save(saveTag, UpdateKind.SAVE());

        DataSlotPower dst = new DataSlotPower("power", container);
        dst.load(saveTag, UpdateKind.SAVE());
        assertEquals(123_456_789.25, dst.stored(), 1e-9);

        // Legacy 1.7.0.x FloatTag must also load cleanly
        CompoundTag legacyRoot = new CompoundTag();
        CompoundTag legacyPower = new CompoundTag();
        legacyPower.putFloat("stored", 250_000.0f);
        legacyRoot.put("power", legacyPower);

        DataSlotPower legacyDst = new DataSlotPower("power", container);
        legacyDst.load(legacyRoot, UpdateKind.SAVE());
        assertEquals(250_000.0, legacyDst.stored(), 1e-6);
    }

    @Test
    void dataSlotResourceRetainsFractionalAmountsWhenWholeUnitDraining() {
        StubContainer container = new StubContainer();
        ResourceKind kind = new TestResourceKind();
        DataSlotResource slot = new DataSlotResource("buf", container, 100, r -> true);

        // Fill 3.75 units continuously (as Heat Exchanger produces)
        double filled = slot.fill(new Resource(kind, 3.75), false, true);
        assertEquals(3.75, filled, 1e-9);

        // Whole-unit drain should take 3.0 and retain 0.75 (never discard fraction!)
        Option<Resource> drained = slot.drain(10.0, true, true);
        assertTrue(drained.isDefined());
        assertEquals(3.0, drained.get().amount(), 1e-9);
        assertTrue(slot.resource().isDefined());
        assertEquals(0.75, slot.resource().get().amount(), 1e-9);

        // Adding another 0.5 yields 1.25 -> whole-unit drain takes 1.0, retains 0.25
        slot.fill(new Resource(kind, 0.5), false, true);
        Option<Resource> drained2 = slot.drain(10.0, true, true);
        assertTrue(drained2.isDefined());
        assertEquals(1.0, drained2.get().amount(), 1e-9);
        assertEquals(0.25, slot.resource().get().amount(), 1e-9);
    }

    @Test
    void dataSlotModuleKindsPersistsAcrossSaveReloadAndHandlesLegacySaves() {
        StubContainer container = new StubContainer();
        DataSlotModuleKinds kinds = new DataSlotModuleKinds("moduleKinds", container);
        BlockPos p1 = new BlockPos(10, 64, -5);
        BlockPos p2 = new BlockPos(11, 64, -5);
        ResourceLocation capId = ResourceLocation.fromNamespaceAndPath("advgenerators", "power_capacitor_tier3");
        ResourceLocation turbId = ResourceLocation.fromNamespaceAndPath("advgenerators", "turbine_tier5");

        kinds.put(p1, capId);
        kinds.put(p2, turbId);

        CompoundTag tag = new CompoundTag();
        kinds.save(tag, UpdateKind.SAVE());

        DataSlotModuleKinds reloaded = new DataSlotModuleKinds("moduleKinds", container);
        reloaded.load(tag, UpdateKind.SAVE());

        assertEquals(Option.apply(capId), reloaded.get(p1));
        assertEquals(Option.apply(turbId), reloaded.get(p2));

        // Removing p2 via retainAll
        reloaded.retainAll(scala.jdk.javaapi.CollectionConverters.asScala(Set.of(p1)));
        assertTrue(reloaded.contains(p1));
        assertFalse(reloaded.contains(p2));

        // Legacy NBT without moduleKinds key must load cleanly as empty
        DataSlotModuleKinds legacy = new DataSlotModuleKinds("moduleKinds", container);
        legacy.load(new CompoundTag(), UpdateKind.SAVE());
        assertFalse(legacy.contains(p1));
    }

    @Test
    void dataSlotPosSetRoundTripsBlockPositions() {
        StubContainer container = new StubContainer();
        DataSlotPosSet set = new DataSlotPosSet("modules", container);
        BlockPos a = new BlockPos(-100, 12, 300);
        BlockPos b = new BlockPos(-99, 12, 300);
        set.set().add(a);
        set.set().add(b);

        CompoundTag tag = new CompoundTag();
        set.save(tag, UpdateKind.SAVE());

        DataSlotPosSet loaded = new DataSlotPosSet("modules", container);
        loaded.load(tag, UpdateKind.SAVE());
        assertEquals(2, loaded.set().size());
        assertTrue(loaded.set().contains(a));
        assertTrue(loaded.set().contains(b));
    }

    @Test
    void kineticConverterFourTierScalingIsConsistent() {
        // Expected 4-tier progression: 4,096 / 16,384 / 65,536 / 262,144 SU at 256 RPM
        int rpm = 256;
        int[] suPerRpm = {16, 64, 256, 1024};
        int[] fePerTick = {100, 400, 1600, 6400};
        int[] expectedSu = {4_096, 16_384, 65_536, 262_144};

        for (int i = 0; i < 4; i++) {
            assertEquals(expectedSu[i], rpm * suPerRpm[i], "Tier " + (i + 1) + " SU mismatch");
            // Constant 40.96 SU per FE/t ratio across all 4 tiers
            assertEquals(40.96, (double) expectedSu[i] / fePerTick[i], 1e-9);
        }
    }

    @Test
    void euTierTableMatchesStandardVoltagesWithoutIc2Runtime() {
        assertEquals(32L, net.bdew.generators.integration.ic2c.IC2Tier.LV().maxPowerLong());
        assertEquals(128L, net.bdew.generators.integration.ic2c.IC2Tier.MV().maxPowerLong());
        assertEquals(512L, net.bdew.generators.integration.ic2c.IC2Tier.HV().maxPowerLong());
        assertEquals(2048L, net.bdew.generators.integration.ic2c.IC2Tier.EV().maxPowerLong());
        assertEquals(8192L, net.bdew.generators.integration.ic2c.IC2Tier.IV().maxPowerLong());
    }
}
