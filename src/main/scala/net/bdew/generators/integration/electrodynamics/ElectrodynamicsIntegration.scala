package net.bdew.generators.integration.electrodynamics

import net.bdew.generators.integration.electrodynamics.output.{BlockElectrodynamicsOutput, BlockItemElectrodynamicsOutput, TileElectrodynamicsOutput}
import net.bdew.generators.registries.Machines
import net.bdew.lib.BdLib
import net.minecraft.core.Direction
import net.neoforged.fml.ModList
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import org.apache.logging.log4j.{LogManager, Logger}
import voltaic.registers.VoltaicCapabilities

object ElectrodynamicsIntegration {
  val log: Logger = LogManager.getLogger

  lazy val isAvailable: Boolean = {
    if (ModList.get().isLoaded("electrodynamics")) {
      try {
        Class.forName("electrodynamics.prefab.utilities.ElectricityUtils")
        Class.forName("voltaic.registers.VoltaicCapabilities")
        Class.forName("voltaic.prefab.utilities.object.TransferPack")
        log.info("Electrodynamics loaded, activating Joules integration")
        true
      } catch {
        case err: Throwable =>
          log.warn("Electrodynamics loaded, but failed to access its energy API", err)
          false
      }
    } else {
      log.info("Electrodynamics not loaded, skipping Joules integration")
      false
    }
  }

  def registerMachines(): Unit = {
    val definition = Machines.registerModule("electrodynamics_output",
      () => new BlockElectrodynamicsOutput,
      new TileElectrodynamicsOutput(_, _, _),
      new BlockItemElectrodynamicsOutput(_))

    BdLib.modBus.addListener((event: RegisterCapabilitiesEvent) => {
      event.registerBlockEntity(
        VoltaicCapabilities.CAPABILITY_ELECTRODYNAMIC_BLOCK,
        definition.teType.get(),
        (te: TileElectrodynamicsOutput, side: Direction) => te.electrodynamicHandler(side)
      )
    })
  }
}
