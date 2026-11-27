package net.bdew.generators.integration.modernindustrialization

import aztech.modern_industrialization.api.energy.{CableTier, EnergyApi, MIEnergyStorage}
import net.bdew.generators.integration.ic2c.euOutput.TileEuOutput
import net.minecraft.core.Direction
import net.minecraft.world.level.block.entity.BlockEntityType
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent

/**
 * Isolated Modern Industrialization capability registration.
 * Only loaded when ModernIndustrializationIntegration.isAvailable is true.
 */
object ModernIndustrializationCaps {
  def registerCapabilities(event: RegisterCapabilitiesEvent, types: Iterable[BlockEntityType[_ <: TileEuOutput]]): Unit = {
    types.foreach { teType =>
      event.registerBlockEntity(
        EnergyApi.SIDED,
        teType.asInstanceOf[BlockEntityType[TileEuOutput]],
        (te: TileEuOutput, side: Direction) => storageFor(te, side)
      )
    }
  }

  /**
   * Always expose the storage on the EU output's facing side (even before the module
   * links to its controller on chunk load) so MI cables never permanently drop connections.
   * Actual extraction is gated on live controller & redstone state.
   */
  private def storageFor(te: TileEuOutput, side: Direction): MIEnergyStorage = {
    if (side == null || side != te.facing) return null
    new MIEnergyStorage.NoInsert {
      override def canConnect(cableTier: CableTier): Boolean =
        te.tier.maxPowerLong <= cableTier.eu

      override def extract(maxAmount: Long, simulate: Boolean): Long =
        te.extractEu(maxAmount, simulate)

      override def getAmount: Long = te.totalStoredEu

      override def getCapacity: Long = te.totalCapacityEu

      override def canExtract: Boolean = true
    }
  }
}
