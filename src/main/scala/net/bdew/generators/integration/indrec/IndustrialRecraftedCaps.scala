package net.bdew.generators.integration.indrec

import com.portingdeadmods.indrec.IRCapabilities
import com.portingdeadmods.indrec.api.energy.{EnergyHandler, EnergyTier, TieredEnergy}
import com.portingdeadmods.indrec.registries.{IRNetworks, IREnergyTiers}
import net.bdew.generators.integration.ic2c.IC2Tier
import net.bdew.generators.integration.ic2c.euOutput.TileEuOutput
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntityType
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent

import java.util.function.Supplier

/**
 * Isolated Industrial Recrafted capability & energy-push implementation.
 * Only loaded when IndustrialRecraftedIntegration.isAvailable is true.
 */
object IndustrialRecraftedCaps {
  private def resolveTier(tier: IC2Tier): EnergyTier = {
    val sup: Supplier[_ <: EnergyTier] = tier match {
      case IC2Tier.LV => IREnergyTiers.LOW.asInstanceOf[Supplier[_ <: EnergyTier]]
      case IC2Tier.MV => IREnergyTiers.MEDIUM.asInstanceOf[Supplier[_ <: EnergyTier]]
      case IC2Tier.HV => IREnergyTiers.HIGH.asInstanceOf[Supplier[_ <: EnergyTier]]
      case IC2Tier.EV => IREnergyTiers.EXTREME.asInstanceOf[Supplier[_ <: EnergyTier]]
      case _ => IREnergyTiers.INSANE.asInstanceOf[Supplier[_ <: EnergyTier]]
    }
    sup.get()
  }

  def registerCapabilities(event: RegisterCapabilitiesEvent, types: Iterable[BlockEntityType[_ <: TileEuOutput]]): Unit = {
    types.foreach { teType =>
      event.registerBlockEntity(
        IRCapabilities.ENERGY_BLOCK,
        teType.asInstanceOf[BlockEntityType[TileEuOutput]],
        (te: TileEuOutput, side: Direction) => {
          // Industrial Recrafted queries using the direction pointing from the asker into this block.
          // It also queries with a null side for cable connection checks and network transport.
          val handler: EnergyHandler =
            if (side != null && side.getOpposite != te.facing) null
            else new ModuleEnergy(te, resolveTier(te.tier))
          handler
        }
      )
    }
  }

  def push(te: TileEuOutput): Unit = {
    val level = te.getLevel
    if (level == null || level.isClientSide || !te.isOutputEnabledForFacing) return
    val facing = te.facing
    val tier = resolveTier(te.tier)
    val energy = new ModuleEnergy(te, tier)

    // GeneratorBlockEntity.transportEnergy passes an empty Direction[] which IR treats as
    // "all six sides". Supply only the configured output face instead.
    val offered = Math.min(tier.maxOutput(), energy.getEnergyStored)
    if (offered > 0) {
      val remainder = IRNetworks.ENERGY.get().transport(
        level.asInstanceOf[ServerLevel],
        te.getBlockPos,
        new TieredEnergy(offered, tier),
        facing
      )
      val moved = offered - remainder.energy()
      if (moved > 0) energy.drainEnergy(moved, false)
    }

    pushToNeighbour(level, te, facing, energy)
  }

  private def pushToNeighbour(level: Level, te: TileEuOutput, side: Direction, energy: ModuleEnergy): Unit = {
    val target = level.getCapability(IRCapabilities.ENERGY_BLOCK, te.getBlockPos.relative(side), side)
    if (target == null || !target.canFillEnergy) return
    // Never push higher-tier EU into a lower-tier IR machine (would burn it out).
    if (target.getEnergyTier.order() < energy.getEnergyTier.order()) return
    val room = Math.max(0, energy.getEnergyTier.maxOutput() - energy.drained)
    val offered = Math.min(room, energy.getEnergyStored)
    if (offered <= 0) return
    val canAccept = target.fillEnergy(offered, true)
    if (canAccept <= 0) return
    val drained = energy.drainEnergy(canAccept, false)
    if (drained > 0) target.fillEnergy(drained, false)
  }

  private final class ModuleEnergy(te: TileEuOutput, tier: EnergyTier) extends EnergyHandler {
    var drained: Int = 0

    override def getEnergyStored: Int =
      Math.min(Int.MaxValue.toLong, te.availableEu).toInt

    override def getEnergyCapacity: Int =
      Math.min(Int.MaxValue.toLong, te.totalCapacityEu).toInt

    override def getEnergyTier: EnergyTier = tier

    override def canDrainEnergy: Boolean = true

    override def canFillEnergy: Boolean = false

    override def setEnergyStored(energy: Int): Unit = {}

    override def setEnergyCapacity(capacity: Int): Unit = {}

    override def drainEnergy(amount: Int, simulate: Boolean): Int = {
      if (amount <= 0) return 0
      val taken = te.extractEu(amount.toLong, simulate).toInt
      if (!simulate && taken > 0) drained += taken
      taken
    }
  }
}
