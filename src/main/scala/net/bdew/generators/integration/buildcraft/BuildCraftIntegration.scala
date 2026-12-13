package net.bdew.generators.integration.buildcraft

import buildcraft.lib.internal.mj.{IMjConnector, MjCapabilities}
import net.bdew.generators.integration.buildcraft.mjOutput.{BlockItemMjOutput, BlockMjOutput, TileMjOutput}
import net.bdew.generators.registries.Machines
import net.bdew.lib.BdLib
import net.minecraft.core.Direction
import net.neoforged.fml.ModList
import net.neoforged.neoforge.capabilities.{ICapabilityProvider, RegisterCapabilitiesEvent}
import org.apache.logging.log4j.{LogManager, Logger}

object BuildCraftIntegration {
  val log: Logger = LogManager.getLogger

  lazy val isAvailable: Boolean = {
    if (ModList.get().isLoaded("buildcraftenergy")) {
      try {
        Class.forName("buildcraft.lib.internal.mj.MjCapabilities")
        Class.forName("buildcraft.lib.internal.mj.IMjReceiver")
        log.info("BuildCraft Energy loaded, activating MJ integration")
        true
      } catch {
        case err: Throwable =>
          log.warn("BuildCraft Energy loaded, but failed to access its MJ API", err)
          false
      }
    } else {
      log.info("BuildCraft Energy not loaded, skipping MJ integration")
      false
    }
  }

  def registerMachines(): Unit = {
    val definition = Machines.registerModule("mj_output",
      () => new BlockMjOutput,
      new TileMjOutput(_, _, _),
      new BlockItemMjOutput(_))

    BdLib.modBus.addListener((event: RegisterCapabilitiesEvent) => {
      event.registerBlockEntity(
        MjCapabilities.CAP_CONNECTOR,
        definition.teType.get(),
        new ICapabilityProvider[TileMjOutput, Direction, IMjConnector] {
          override def getCapability(te: TileMjOutput, side: Direction): IMjConnector =
            te.mjConnectorForSide(side)
        }
      )
      event.registerBlockEntity(
        MjCapabilities.CAP_PASSIVE_PROVIDER,
        definition.teType.get(),
        (te: TileMjOutput, side: Direction) => te.mjCapabilityForSide(side)
      )
    })
  }
}
