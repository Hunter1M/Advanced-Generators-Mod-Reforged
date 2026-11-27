package net.bdew.generators.integration.modernindustrialization

import net.bdew.generators.integration.ic2c.euOutput.TileEuOutput
import net.minecraft.world.level.block.entity.BlockEntityType
import net.neoforged.fml.ModList
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import org.apache.logging.log4j.{LogManager, Logger}

/**
 * Facade with zero Modern Industrialization class references so standalone
 * startup never triggers NoClassDefFoundError.
 */
object ModernIndustrializationIntegration {
  val log: Logger = LogManager.getLogger

  lazy val isAvailable: Boolean = {
    if (ModList.get().isLoaded("modern_industrialization")) {
      try {
        Class.forName("aztech.modern_industrialization.api.energy.EnergyApi")
        Class.forName("aztech.modern_industrialization.api.energy.MIEnergyStorage")
        Class.forName("aztech.modern_industrialization.api.energy.CableTier")
        log.info("Modern Industrialization loaded, activating EU output integration")
        true
      } catch {
        case err: Throwable =>
          log.warn("Modern Industrialization loaded, but failed to access its energy API", err)
          false
      }
    } else {
      false
    }
  }

  def registerCapabilities(event: RegisterCapabilitiesEvent, types: Iterable[BlockEntityType[_ <: TileEuOutput]]): Unit = {
    if (isAvailable) ModernIndustrializationCaps.registerCapabilities(event, types)
  }
}
