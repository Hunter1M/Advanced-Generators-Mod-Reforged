package net.bdew.generators.controllers.turbine

import net.bdew.generators.GeneratorsResourceProvider
import net.bdew.generators.config.{Config, TurbineFuelRegistry}
import net.bdew.generators.control.{CIControl, ControlActions}
import net.bdew.generators.controllers.{CIPowerAccess, GeneratorSoundHook}
import net.bdew.generators.modules.powerCapacitor.BlockCapacitor
import net.bdew.generators.modules.turbine.BlockTurbine
import net.bdew.generators.registries.Modules
import net.bdew.generators.sensor.Sensors
import net.bdew.lib.capabilities.handlers.PowerEnergyHandler
import net.bdew.lib.capabilities.helpers.fluid.RestrictedFluidHandler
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
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction

class TileFuelTurbineController(teType: BlockEntityType[_], pos: BlockPos, state: BlockState) extends TileExtended(teType, pos, state)
  with TileControllerGui with TileTickingClient with CIFluidInput with CIOutputFaces with CIPowerOutput with CIRedstoneSensors with CIControl with CIPowerAccess {

  val cfg: ConfigFuelTurbine = Config.FuelTurbine
  val resources: ResourceProvider = GeneratorsResourceProvider

  val fuel: DataSlotTank = new DataSlotTank("fuel", this, 0) {
    override def isFluidValid(stack: FluidStack): Boolean = TurbineFuelRegistry.isValidFuel(stack)
  }

  val power: DataSlotPower = DataSlotPower("power", this)
  val hasPower: DataSlotBoolean = DataSlotBoolean("hasPower", this).setUpdate(UpdateKind.WORLD)

  override def hasActivePower: Boolean = hasPower.value

  val maxFEPerTick: DataSlotFloat = DataSlotFloat("maxFEPerTick", this).setUpdate(UpdateKind.SAVE, UpdateKind.GUI, UpdateKind.WORLD)
  // Double is required: with a Float, tiny per-tick burns can round back to the same value
  // while power is still generated, producing infinite free energy. Legacy FloatTag data is
  // read through CompoundTag.getDouble, so old saves migrate transparently.
  val burnTime: DataSlotDouble = DataSlotDouble("burnTime", this).setUpdate(UpdateKind.SAVE)

  val numTurbines: DataSlotInt = DataSlotInt("turbines", this).setUpdate(UpdateKind.GUI)
  val fuelPerTick: DataSlotFloat = DataSlotFloat("fuelPerTick", this).setUpdate(UpdateKind.GUI)

  val fuelEfficiency: DataSlotFloat = DataSlotFloat("fuelConsumptionMultiplier", this).setUpdate(UpdateKind.SAVE, UpdateKind.GUI)

  val outputAverage: DataSlotMovingAverage = DataSlotMovingAverage("outputAverage", this, 20)
  val fuelPerTickAverage: DataSlotMovingAverage = DataSlotMovingAverage("fuelPerTickAverage", this, 20)

  override val redstoneSensorsType: Seq[GenericSensorType[BlockEntity, Boolean]] = Sensors.fuelTurbineSensors
  override val redstoneSensorSystem: SensorSystem[BlockEntity, Boolean] = Sensors

  lazy val maxOutputs = 6

  def doUpdate(): Unit = {
    if (!burnTime.value.isFinite || burnTime.value < 0D)
      burnTime := 0D

    val fuelValue = if (fuel.getFluidAmount > 0) TurbineFuelRegistry.getFuelValue(fuel.getFluid.getFluid) else 0F
    val fuelPerFE = if (fuelValue > 0F && fuelEfficiency.value > 0F) 1F / fuelValue / fuelEfficiency.value else 0F
    fuelPerTick := fuelPerFE * maxFEPerTick

    if (getControlStateWithDefault(ControlActions.useFuel, true)) {
      if (burnTime.value < 5D && fuelPerFE > 0 && maxFEPerTick > 0 && fuelPerTick > 0) {
        val needFuel = Misc.clamp(
          Math.ceil(10D * fuelPerTick.value.toDouble),
          0D,
          fuel.getFluidAmount.toDouble
        ).toInt
        if (needFuel > 0) {
          val drained = fuel.drain(needFuel, FluidAction.EXECUTE).getAmount
          if (drained > 0)
            burnTime += drained.toDouble / fuelPerTick.value.toDouble
          fuelPerTickAverage.update(drained.toFloat)
        } else {
          fuelPerTickAverage.update(0)
        }
      } else {
        fuelPerTickAverage.update(0)
      }

      val space = Math.max(0D, power.capacity - power.stored)
      if (burnTime.value > 0D && maxFEPerTick > 0F && space > 0D) {
        val tickFraction = Misc.min(1D, burnTime.value, space / maxFEPerTick.value.toDouble)
        val generated = tickFraction * maxFEPerTick.value.toDouble
        if (generated > 0D) {
          burnTime -= tickFraction
          if (burnTime.value < 1e-9D) burnTime := 0D
          power.stored += generated
          outputAverage.update(generated)
          lastChange = level.getGameTime
        } else {
          outputAverage.update(0)
        }
      } else {
        outputAverage.update(0)
      }
    } else {
      outputAverage.update(0)
      fuelPerTickAverage.update(0)
    }

    hasPower := power.stored > 0D
  }

  serverTick.listen(doUpdate)
  clientTick.listen(() => GeneratorSoundHook.clientTick(getLevel, getBlockPos, hasPower.value))

  override def getDisplayName: Component = Text.translate("advgenerators.gui.turbine.title")
  override def createMenu(id: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
    new ContainerFuelTurbine(this, playerInventory, id)

  override val fluidInput: IFluidHandler = RestrictedFluidHandler.fillOnly(fuel)
  override val powerOutput: IEnergyStorage = new PowerEnergyHandler(power, false, true)

  override def onModulesChanged(): Unit = {
    val knownFuelCap = Math.min(Int.MaxValue.toLong,
      getNumOfModules(Modules.fuelTank).toLong * Config.Modules.fuelTank.capacity().toLong +
        cfg.internalFuelCapacity().toLong).toInt
    val effectiveFuelCap =
      if (hasUnknownUnloadedModule) Math.max(knownFuelCap, fuel.getFluidAmount)
      else knownFuelCap
    fuel.setCapacity(effectiveFuelCap)

    if (!hasUnknownUnloadedModule && fuel.getFluid != null && fuel.getFluidAmount > fuel.getCapacity)
      fuel.getFluid.setAmount(fuel.getCapacity)

    val knownPowerCap = getModuleBlocks[BlockCapacitor].values.map(_.cfg.capacity().toDouble).sum + cfg.internalEnergyCapacity().toDouble
    power.capacity =
      if (hasUnknownUnloadedModule) Math.max(knownPowerCap, power.stored)
      else knownPowerCap

    if (!hasUnknownUnloadedModule && power.stored > power.capacity)
      power.stored = power.capacity

    // While a legacy chunk has no recorded module kind we cannot know how many turbines
    // are in it. Preserve the current values instead of wiping burnTime/maxFEPerTick.
    if (hasUnknownUnloadedModule) {
      numTurbines := Math.max(numTurbines.value, getNumOfModules(Modules.turbine))
    } else {
      val turbines = getModuleBlocks[BlockTurbine].values
      val oldMaxFEPerTick = maxFEPerTick.value
      val newMaxFEPerTick = turbines.map(_.cfg.maxFEPerTick().toDouble).sum.toFloat
      if (burnTime.value > 0D) {
        if (newMaxFEPerTick <= 0F)
          burnTime := 0D
        else if (oldMaxFEPerTick > 0F && oldMaxFEPerTick != newMaxFEPerTick)
          burnTime := burnTime.value * oldMaxFEPerTick.toDouble / newMaxFEPerTick.toDouble
      }
      maxFEPerTick := newMaxFEPerTick
      numTurbines := turbines.size
    }

    val hasT1Upgrade = getNumOfModules(Modules.efficiencyUpgradeTier1) > 0
    val hasT2Upgrade = getNumOfModules(Modules.efficiencyUpgradeTier2) > 0

    fuelEfficiency := ((hasT1Upgrade, hasT2Upgrade) match {
      case (true, true) => cfg.fuelEfficiencyTier2()
      case (true, false) => cfg.fuelEfficiencyTier1()
      case (false, _) => cfg.fuelEfficiencyBase()
    })

    super.onModulesChanged()
  }

  override def availableControlActions = List(ControlActions.disabled, ControlActions.useFuel)
}
