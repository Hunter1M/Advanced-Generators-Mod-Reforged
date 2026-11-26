package net.bdew.generators.integration.tooltip

import net.bdew.generators.controllers.exchanger.TileExchangerController
import net.bdew.generators.controllers.steam.TileSteamTurbineController
import net.bdew.generators.controllers.syngas.TileSyngasController
import net.bdew.generators.controllers.turbine.TileFuelTurbineController
import net.bdew.generators.{GeneratorsResourceProvider}
import net.bdew.lib.Text
import net.bdew.lib.multiblock.tile.{TileController, TileModule}
import net.minecraft.network.chat.Component
import net.minecraft.world.level.block.entity.BlockEntity
import net.neoforged.neoforge.energy.IEnergyStorage

/** Shared, side-safe tooltip text used by Jade and The One Probe. */
object MachineTooltip {
  def lines(be: BlockEntity): List[Component] = be match {
    case te: TileFuelTurbineController => fuelTurbine(te)
    case te: TileSteamTurbineController => steamTurbine(te)
    case te: TileSyngasController => syngas(te)
    case te: TileExchangerController => exchanger(te)
    case module: TileModule => moduleLines(module)
    case controller: TileController => List(modulesLine(controller))
    case _ => converterLines(be)
  }

  private def append(key: String, value: Component): Component =
    Text.translate(key).append(Text.string(": ")).append(value)

  private def modulesLine(controller: TileController): Component =
    Text.translate("advgenerators.tooltip.modules", Text.string(controller.modules.set.size.toString))

  private def fuelTurbine(te: TileFuelTurbineController): List[Component] = List(
    append("advgenerators.label.turbine.prod", Text.energyPerTick(te.outputAverage.average.toFloat)),
    append("advgenerators.label.turbine.fuelaverage", Text.fluidPerTick(te.fuelPerTickAverage.average)),
    append("advgenerators.label.turbine.turbines", Text.string(te.numTurbines.value.toString)),
    Text.translate("advgenerators.tooltip.fuel", Text.fluidCap(te.fuel.getFluidAmount, te.fuel.getCapacity)),
    Text.translate("advgenerators.tooltip.energy", Text.energyCap(te.power.stored, te.power.capacity)),
    modulesLine(te)
  )

  private def steamTurbine(te: TileSteamTurbineController): List[Component] = List(
    Text.translate("advgenerators.tooltip.speed", Text.string(f"${te.speed.value}%.0f RPM")),
    append("advgenerators.label.turbine.prod", Text.energyPerTick(te.outputAverage.average.toFloat)),
    append("advgenerators.label.turbine.steamaverage", Text.fluidPerTick(te.steamAverage.average)),
    append("advgenerators.label.turbine.turbines", Text.string(te.numTurbines.value.toString)),
    Text.translate("advgenerators.tooltip.steam", Text.fluidCap(te.steam.getFluidAmount, te.steam.getCapacity)),
    Text.translate("advgenerators.tooltip.energy", Text.energyCap(te.power.stored, te.power.capacity)),
    modulesLine(te)
  )

  private def syngas(te: TileSyngasController): List[Component] = List(
    append("advgenerators.label.syngas.produced", Text.fluidPerTick(te.avgSyngasProduced.average)),
    append("advgenerators.label.syngas.consumed", Text.perTick(te.avgCarbonUsed.average, "carbon_short")),
    Text.translate("advgenerators.tooltip.heat", Text.amount(te.heat.value, "hu")),
    Text.translate("advgenerators.tooltip.water", Text.fluidCap(te.waterTank.getFluidAmount, te.waterTank.getCapacity)),
    Text.translate("advgenerators.tooltip.syngas", Text.fluidCap(te.syngasTank.getFluidAmount, te.syngasTank.getCapacity)),
    modulesLine(te)
  )

  private def exchanger(te: TileExchangerController): List[Component] = List(
    Text.translate("advgenerators.tooltip.heat", Text.amount(te.heat.value, "hu")),
    append("advgenerators.label.exchanger.maxtransfer", Text.perTick(te.maxHeatTransfer.value, "hu")),
    Text.translate("advgenerators.tooltip.input", Text.perTick(te.inputRate.average)),
    Text.translate("advgenerators.tooltip.output", Text.perTick(te.outputRate.average)),
    modulesLine(te)
  )

  private def moduleLines(module: TileModule): List[Component] = {
    val name = GeneratorsResourceProvider.getModuleName(module.kind.id)
    val status =
      if (module.getCore.isDefined) Text.translate("advgenerators.tooltip.connected")
      else Text.translate("advgenerators.tooltip.not_connected")
    List(name, status)
  }

  /**
   * The Create converter is optional, so this is deliberately reflective: this
   * class must be loadable when Create is absent.
   */
  private def converterLines(be: BlockEntity): List[Component] = {
    if (be.getClass.getName != "net.bdew.generators.integration.create.TileKineticConverter")
      return Nil
    try {
      val speed = be.getClass.getMethod("getGeneratedSpeed").invoke(be).asInstanceOf[java.lang.Float].floatValue()
      val stressPerRpm = be.getClass.getMethod("calculateAddedStressCapacity").invoke(be).asInstanceOf[java.lang.Float].floatValue()
      val stress = stressPerRpm * Math.abs(speed)
      val energy = be.getClass.getMethod("energyHandler").invoke(be).asInstanceOf[IEnergyStorage]
      List(
        Text.translate("advgenerators.tooltip.speed", Text.string(f"$speed%.0f RPM")),
        Text.translate("advgenerators.tooltip.stress", Text.string(f"$stress%.0f SU")),
        Text.translate("advgenerators.tooltip.energy", Text.energyCap(energy.getEnergyStored, energy.getMaxEnergyStored))
      )
    } catch {
      case _: Throwable => Nil
    }
  }
}
