package net.bdew.generators.integration.indrec

import net.bdew.generators.integration.ic2c.euOutput.TileEuOutput
import net.minecraft.world.level.block.entity.BlockEntityType
import net.neoforged.fml.ModList
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import org.apache.logging.log4j.{LogManager, Logger}

/**
 * Facade with zero Industrial Recrafted class references so standalone
 * startup never triggers NoClassDefFoundError.
 */
object IndustrialRecraftedIntegration {
  val log: Logger = LogManager.getLogger

  lazy val isAvailable: Boolean = {
    if (ModList.get().isLoaded("indrec")) {
      try {
        Class.forName("com.portingdeadmods.indrec.IRCapabilities")
        Class.forName("com.portingdeadmods.indrec.api.blockentities.GeneratorBlockEntity")
        Class.forName("com.portingdeadmods.indrec.api.energy.EnergyHandler")
        Class.forName("com.portingdeadmods.indrec.registries.IREnergyTiers")
        log.info("Industrial Recrafted loaded, activating EU output integration")
        true
      } catch {
        case err: Throwable =>
          log.warn("Industrial Recrafted loaded, but failed to access its energy API", err)
          false
      }
    } else {
      false
    }
  }

  def registerCapabilities(event: RegisterCapabilitiesEvent, types: Iterable[BlockEntityType[_ <: TileEuOutput]]): Unit = {
    if (isAvailable) IndustrialRecraftedCaps.registerCapabilities(event, types)
  }

  def push(te: TileEuOutput): Unit = {
    if (isAvailable) IndustrialRecraftedCaps.push(te)
  }
}
