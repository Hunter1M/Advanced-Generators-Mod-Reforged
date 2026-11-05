package net.bdew.generators.integration.top

import mcjty.theoneprobe.api.{IProbeHitData, IProbeInfo, IProbeInfoProvider, ITheOneProbe, ProbeMode}
import net.bdew.generators.Generators
import net.bdew.generators.integration.tooltip.MachineTooltip
import net.bdew.lib.BdLib
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.fml.InterModComms

import java.util.function.{Function, Supplier}

object TOPIntegration {
  private object Provider extends IProbeInfoProvider {
    override def getID: ResourceLocation = Generators.rl("top")
    override def addProbeInfo(mode: ProbeMode, info: IProbeInfo, player: Player, level: Level,
                              state: BlockState, data: IProbeHitData): Unit = {
      Option(level.getBlockEntity(data.getPos)).foreach { be =>
        MachineTooltip.lines(be).foreach(line => info.text(line))
      }
    }
  }

  def init(): Unit = {
    val supplier = new Supplier[Function[ITheOneProbe, Void]] {
      override def get(): Function[ITheOneProbe, Void] = new Function[ITheOneProbe, Void] {
        override def apply(probe: ITheOneProbe): Void = {
          probe.registerProvider(Provider)
          BdLib.logInfo("The One Probe loaded, activating tooltip integration")
          null
        }
      }
    }
    val sent = InterModComms.sendTo("theoneprobe", "getTheOneProbe", supplier)
    BdLib.logInfo("The One Probe integration message sent: %s", java.lang.Boolean.valueOf(sent))
  }
}
