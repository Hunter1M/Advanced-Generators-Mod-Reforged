package net.bdew.generators.integration.ic2c

import net.bdew.generators.integration.ic2c.euOutput.{BlockEuOutput, BlockItemEuOutput, TileEuOutput, TileEuOutputIc2Factory}
import net.bdew.generators.integration.indrec.IndustrialRecraftedIntegration
import net.bdew.generators.integration.modernindustrialization.ModernIndustrializationIntegration
import net.bdew.generators.registries.Machines
import net.bdew.lib.BdLib
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.fml.ModList
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import org.apache.logging.log4j.{LogManager, Logger}

object IC2CIntegration {
  val log: Logger = LogManager.getLogger

  lazy val isIc2Loaded: Boolean = {
    if (ModList.get().isLoaded("ic2")) {
      try {
        Class.forName("ic2.api.energy.EnergyNet")
        Class.forName("ic2.api.energy.tile.IEnergySource")
        Class.forName("ic2.api.energy.tile.IEnergyAcceptor")
        log.info("IC2: Nostalgia loaded, activating EU EnergyNet integration")
        true
      } catch {
        case err: Throwable =>
          log.warn("IC2 loaded, but failed to access API", err)
          false
      }
    } else {
      false
    }
  }

  /** EU outputs activate whenever IC2: Nostalgia, Modern Industrialization, or Industrial Recrafted is present. */
  lazy val isAvailable: Boolean =
    isIc2Loaded || ModernIndustrializationIntegration.isAvailable || IndustrialRecraftedIntegration.isAvailable

  private def createEuTile(teType: BlockEntityType[_], pos: BlockPos, state: BlockState, tier: IC2Tier): TileEuOutput = {
    if (isIc2Loaded) TileEuOutputIc2Factory.create(teType, pos, state, tier)
    else new TileEuOutput(teType, pos, state, tier)
  }

  def registerMachines(): Unit = {
    val tiers = List(
      "eu_output_lv" -> IC2Tier.LV,
      "eu_output_mv" -> IC2Tier.MV,
      "eu_output_hv" -> IC2Tier.HV,
      "eu_output_ev" -> IC2Tier.EV,
      "eu_output_iv" -> IC2Tier.IV
    )

    val registered = tiers.map { case (name, tier) =>
      Machines.registerModule(name, () => new BlockEuOutput(tier), createEuTile(_, _, _, tier), new BlockItemEuOutput(_))
    }

    if (ModernIndustrializationIntegration.isAvailable || IndustrialRecraftedIntegration.isAvailable) {
      BdLib.modBus.addListener((event: RegisterCapabilitiesEvent) => {
        val types = registered.map(_.teType.get())
        if (ModernIndustrializationIntegration.isAvailable) {
          ModernIndustrializationIntegration.registerCapabilities(event, types)
        }
        if (IndustrialRecraftedIntegration.isAvailable) {
          IndustrialRecraftedIntegration.registerCapabilities(event, types)
        }
      })
    }
  }
}
