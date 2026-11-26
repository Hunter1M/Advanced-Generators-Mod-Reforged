package net.bdew.generators.integration.create

import net.bdew.generators.config.Config
import net.bdew.generators.registries.Blocks
import net.bdew.lib.registries.RegistryObject
import net.minecraft.world.level.block.entity.BlockEntityType
import net.neoforged.fml.ModList
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import net.neoforged.neoforge.energy.IEnergyStorage
import org.apache.logging.log4j.{LogManager, Logger}

object CreateIntegration {
  val log: Logger = LogManager.getLogger

  private var converterTEs: List[RegistryObject[BlockEntityType[TileKineticConverter]]] = Nil

  lazy val isAvailable: Boolean = {
    if (ModList.get().isLoaded("create")) {
      try {
        Class.forName("com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity")
        Class.forName("com.simibubi.create.content.kinetics.base.KineticBlock")
        Class.forName("com.simibubi.create.content.kinetics.base.KineticBlockEntity")
        Class.forName("com.simibubi.create.content.equipment.wrench.IWrenchable")
        log.info("Create loaded, activating SU integration")
        true
      } catch {
        case err: Throwable =>
          log.warn("Create loaded, but failed to access its kinetic API", err)
          false
      }
    } else {
      log.info("Create not loaded, skipping SU integration")
      false
    }
  }

  private def registerTier(id: String, cfg: ConfigKineticConverter): RegistryObject[BlockEntityType[TileKineticConverter]] = {
    val defn = Blocks.define(id, () => new BlockKineticConverter(cfg))
      .withTE((teType, pos, state) => new TileKineticConverter(teType, pos, state, cfg))
      .withItem(new BlockItemKineticConverter(_))
      .register
    defn.teType
  }

  def registerBlocks(): Unit = {
    // Keep "kinetic_converter" as Tier 1 (Basic) so existing worlds stay compatible.
    converterTEs = List(
      registerTier("kinetic_converter", Config.Integration.Create.tier1),
      registerTier("kinetic_converter_tier2", Config.Integration.Create.tier2),
      registerTier("kinetic_converter_tier3", Config.Integration.Create.tier3),
      registerTier("kinetic_converter_tier4", Config.Integration.Create.tier4)
    )
  }

  def registerCapabilities(event: RegisterCapabilitiesEvent): Unit = {
    converterTEs.foreach { te =>
      event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, te.get,
        (be: TileKineticConverter, side: net.minecraft.core.Direction) => be.energyHandler.asInstanceOf[IEnergyStorage])
    }
  }
}
