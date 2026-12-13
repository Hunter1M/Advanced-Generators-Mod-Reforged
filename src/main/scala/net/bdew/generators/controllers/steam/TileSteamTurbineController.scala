package net.bdew.generators.controllers.steam

import net.bdew.generators.GeneratorsResourceProvider
import net.bdew.generators.config.Config
import net.bdew.generators.control.{CIControl, ControlActions}
import net.bdew.generators.controllers.{CIPowerAccess, GeneratorSoundHook}
import net.bdew.generators.modules.powerCapacitor.BlockCapacitor
import net.bdew.generators.modules.turbine.BlockTurbine
import net.bdew.generators.registries.{Fluids, Modules}
import net.bdew.generators.sensor.Sensors
import net.bdew.lib.capabilities.handlers.PowerEnergyHandler
import net.bdew.lib.capabilities.helpers.fluid.{ConvertingFluidHandler, RestrictedFluidHandler}
import net.bdew.lib.data._
import net.bdew.lib.data.base.UpdateKind
import net.bdew.lib.multiblock.ResourceProvider
import net.bdew.lib.multiblock.interact.{CIFluidInput, CIOutputFaces, CIPowerOutput}
import net.bdew.lib.multiblock.tile.TileControllerGui
import net.bdew.lib.power.DataSlotPower
import net.bdew.lib.sensors.multiblock.CIRedstoneSensors
import net.bdew.lib.sensors.{GenericSensorType, SensorSystem}
import net.bdew.lib.tile.{TileExtended, TileTickingClient}
import net.bdew.lib.{Misc, Text}
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.{Inventory, Player}
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.level.block.entity.{BlockEntity, BlockEntityType}
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.energy.IEnergyStorage
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction

class TileSteamTurbineController(teType: BlockEntityType[_], pos: BlockPos, state: BlockState) extends TileExtended(teType, pos, state)
  with TileControllerGui with TileTickingClient with CIPowerOutput with CIFluidInput with CIOutputFaces with CIRedstoneSensors with CIControl with CIPowerAccess {

  val cfg: ConfigSteamTurbine = Config.SteamTurbine
  val resources: ResourceProvider = GeneratorsResourceProvider

  val steam: DataSlotTankRestricted = DataSlotTankRestricted("steam", this, cfg.internalSteamCapacity(), Fluids.steam.source.get())

  val power: DataSlotPower = DataSlotPower("power", this)
  val hasPower: DataSlotBoolean = DataSlotBoolean("hasPower", this).setUpdate(UpdateKind.WORLD)

  override def hasActivePower: Boolean = hasPower.value
  val speed: DataSlotDouble = DataSlotDouble("speed", this).setUpdate(UpdateKind.GUI, UpdateKind.SAVE)
  val numTurbines: DataSlotInt = DataSlotInt("turbines", this).setUpdate(UpdateKind.GUI)

  val inertiaMultiplier: DataSlotDouble = DataSlotDouble("inertiaMultiplier", this).setUpdate(UpdateKind.SAVE)
  val maxFEPerTick: DataSlotDouble = DataSlotDouble("maxFEPerTick", this).setUpdate(UpdateKind.SAVE, UpdateKind.GUI)

  val outputAverage: DataSlotMovingAverage = DataSlotMovingAverage("outputAverage", this, 20)
  val steamAverage: DataSlotMovingAverage = DataSlotMovingAverage("steamAverage", this, 20)

  def canGeneratePower: Boolean = getControlStateWithDefault(ControlActions.generateEnergy, power.stored < power.capacity)
  def canUseSteam: Boolean = getControlStateWithDefault(ControlActions.useSteam, true)

  lazy val maxOutputs = 6

  override val redstoneSensorsType: Seq[GenericSensorType[BlockEntity, Boolean]] = Sensors.steamTurbineSensors
  override val redstoneSensorSystem: SensorSystem[BlockEntity, Boolean] = Sensors

  serverTick.listen(() => {
    if (!inertiaMultiplier.value.isFinite || inertiaMultiplier.value < 0D)
      inertiaMultiplier := 0D
    if (!speed.value.isFinite || speed.value < 0D)
      speed := 0D

    if (maxFEPerTick > 0) {
      val maxRPM = cfg.maxRPM().toDouble
      val maxSpeedDelta = maxRPM * cfg.inertiaFunctionMultiplier() * Math.exp(cfg.inertiaFunctionExponent() * speed / maxRPM) * inertiaMultiplier

      if (canGeneratePower && speed > 1) {
        if (power.stored < power.capacity) {
          val injected = Math.min(Math.min(speed.value, maxRPM) / maxRPM * maxFEPerTick, power.capacity - power.stored)
          power.stored += injected
          outputAverage.update(injected)
        } else outputAverage.update(0)
        speed -= maxSpeedDelta * cfg.coilDragMultiplier()
      } else outputAverage.update(0)

      speed -= maxSpeedDelta * cfg.baseDragMultiplier()

      val maxSteamPerTick = maxFEPerTick / cfg.steamEnergyDensity()

      if (canUseSteam && steam.getFluidAmount > 0) {
        val useSteam = Math.min(steam.getFluidAmount.toDouble, maxSteamPerTick).ceil.toInt
        steam.drain(useSteam, FluidAction.EXECUTE)
        steamAverage.update(useSteam)
      } else steamAverage.update(0)

      if (steamAverage.average > 0) {
        val targetSpeed = Math.min((steamAverage.average / maxSteamPerTick) * maxRPM, maxRPM)
        speed := Math.min(
          maxRPM,
          Misc.clamp(
            targetSpeed,
            speed.value,
            speed.value + (maxSpeedDelta * cfg.spinUpMultiplier())
          )
        )
      }

      if (speed > maxRPM)
        speed := maxRPM
      if (speed < 1)
        speed := 0

    } else {
      speed := 0
      outputAverage.update(0)
      steamAverage.update(0)
    }

    hasPower := power.stored > 0D
  })

  clientTick.listen(() => GeneratorSoundHook.clientTick(getLevel, getBlockPos, hasPower.value))

  override def getDisplayName: Component = Text.translate("advgenerators.gui.turbine.steam.title")
  override def createMenu(id: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
    new ContainerSteamTurbine(this, playerInventory, id)

  override val powerOutput: IEnergyStorage = new PowerEnergyHandler(power, false, true)

  override val fluidInput: IFluidHandler =
    RestrictedFluidHandler.fillOnly(
      new ConvertingFluidHandler(steam,
        Fluids.steamTag,
        Fluids.steam.source.get()
      )
    )

  override def onModulesChanged(): Unit = {
    val knownPowerCap = getModuleBlocks[BlockCapacitor].values.map(_.cfg.capacity().toDouble).sum + cfg.internalEnergyCapacity().toDouble
    power.capacity =
      if (hasUnknownUnloadedModule) Math.max(knownPowerCap, power.stored)
      else knownPowerCap

    if (!hasUnknownUnloadedModule && power.stored > power.capacity)
      power.stored = power.capacity

    // If a legacy chunk has no recorded module kind we cannot know whether it still
    // contains turbines. Preserve the current RPM/max output instead of zeroing them.
    if (hasUnknownUnloadedModule) {
      numTurbines := Math.max(numTurbines.value, getNumOfModules(Modules.turbine))
    } else {
      val turbines = getModuleBlocks[BlockTurbine].values
      maxFEPerTick := turbines.map(_.cfg.maxFEPerTick().toDouble).sum
      inertiaMultiplier := (if (turbines.nonEmpty) turbines.map(_.cfg.inertia()).sum / turbines.size else 0D)
      numTurbines := turbines.size
    }

    super.onModulesChanged()
  }

  override def availableControlActions = List(ControlActions.disabled, ControlActions.useSteam, ControlActions.generateEnergy)
}
