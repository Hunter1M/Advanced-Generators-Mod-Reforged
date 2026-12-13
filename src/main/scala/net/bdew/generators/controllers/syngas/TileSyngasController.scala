package net.bdew.generators.controllers.syngas

import net.bdew.generators.GeneratorsResourceProvider
import net.bdew.generators.config.{CarbonValueRegistry, Config}
import net.bdew.generators.control.{CIControl, ControlActions}
import net.bdew.generators.registries.{Fluids, Modules}
import net.bdew.generators.sensor.Sensors
import net.bdew.lib.capabilities.handlers.InventoryItemHandler
import net.bdew.lib.capabilities.helpers.fluid.{ConvertingFluidHandler, FluidMultiHandler, RestrictedFluidHandler}
import net.bdew.lib.data._
import net.bdew.lib.data.base.UpdateKind
import net.bdew.lib.multiblock.ResourceProvider
import net.bdew.lib.multiblock.interact.{CIFluidInput, CIFluidOutputSelect, CIItemInput, CIOutputFaces}
import net.bdew.lib.multiblock.tile.TileControllerGui
import net.bdew.lib.sensors.multiblock.CIRedstoneSensors
import net.bdew.lib.sensors.{GenericSensorType, SensorSystem}
import net.bdew.lib.tile.{TankEmulator, TileExtended}
import net.bdew.lib.{Misc, Text}
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.FluidTags
import net.minecraft.world.entity.player.{Inventory, Player}
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.{BlockEntity, BlockEntityType}
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.material.{Fluids => VanillaFluids}
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction
import net.neoforged.neoforge.items.IItemHandler

class TileSyngasController(teType: BlockEntityType[_], pos: BlockPos, state: BlockState) extends TileExtended(teType, pos, state)
  with TileControllerGui with CIFluidInput with CIItemInput with CIOutputFaces with CIFluidOutputSelect with CIRedstoneSensors with CIControl {

  override val cfg: ConfigSyngas = Config.SyngasProducer
  override val resources: ResourceProvider = GeneratorsResourceProvider
  override lazy val maxOutputs = 6

  val inventory: DataSlotInventory = new DataSlotInventory("inv", this, 4) {
    override def canPlaceItem(slot: Int, stack: ItemStack): Boolean = CarbonValueRegistry.isValid(stack)
  }

  val carbonBuffer: DataSlotDouble = DataSlotDouble("carbon", this).setUpdate(UpdateKind.GUI, UpdateKind.SAVE)
  val steamBuffer: DataSlotDouble = DataSlotDouble("steam", this).setUpdate(UpdateKind.GUI, UpdateKind.SAVE)
  val heat: DataSlotDouble = DataSlotDouble("heat", this).setUpdate(UpdateKind.GUI, UpdateKind.SAVE)
  val waterTank: DataSlotTankRestricted = DataSlotTankRestricted("waterTank", this, cfg.internalTankCapacity(), VanillaFluids.WATER)
  val syngasTank: DataSlotTankRestricted = DataSlotTankRestricted("syngasTank", this, cfg.internalTankCapacity(), Fluids.syngas.source.get())

  val steamTank = new ConvertingFluidHandler(
    TankEmulator(Fluids.steam.source.get(), steamBuffer, cfg.internalTankCapacity()),
    Fluids.steamTag,
    Fluids.steam.source.get()
  )

  val heatingChambers: DataSlotInt = DataSlotInt("heatingChambers", this).setUpdate(UpdateKind.SAVE, UpdateKind.GUI)
  val mixingChambers: DataSlotInt = DataSlotInt("mixingChambers", this)

  val avgCarbonUsed: DataSlotMovingAverage = DataSlotMovingAverage("carbonUsed", this, 20)
  val avgSyngasProduced: DataSlotMovingAverage = DataSlotMovingAverage("syngasProduced", this, 20)
  val avgHeatDelta: DataSlotMovingAverage = DataSlotMovingAverage("heatDelta", this, 20)

  // Fractional work accumulators prevent per-tick rounding water loss and sub-1 mB/t stalls.
  private var waterWork = 0D
  private var syngasWork = 0D

  serverTick.listen(() => {
    var carbonUsed = 0D
    var syngasProduced = 0D
    var heatDelta = 0D

    // Apply heat loss before heating so the end-of-tick heat can actually reach maxHeat.
    // (When loss ran last, heat.syngas.high could never become true.)
    if (heat > 0) {
      val heatLoss = Misc.min(heat.value, heatingChambers * cfg.heatingChamberLoss())
      heat -= heatLoss
      heatDelta -= heatLoss
    }

    // Consume carbon to add heat
    if (heat < cfg.maxHeat() && carbonBuffer > 0 && heatingChambers > 0 && getControlStateWithDefault(ControlActions.heatWater, waterTank.getFluidAmount > 0)) {
      val addHeat = Misc.min(
        cfg.maxHeat() - heat,
        carbonBuffer / cfg.carbonPerHeat(),
        heatingChambers * cfg.heatingChamberHeating()
      )
      heat += addHeat
      carbonBuffer := Math.max(0D, carbonBuffer.value - addHeat * cfg.carbonPerHeat())
      carbonUsed += addHeat * cfg.carbonPerHeat()
      heatDelta += addHeat
    }

    // Consume water to make steam (exact integer water mB to avoid per-tick ceil voiding)
    if (heat > cfg.workHeat() && waterTank.getFluidAmount > 0 && steamBuffer < cfg.internalTankCapacity() && heatingChambers > 0) {
      val ratio = cfg.waterSteamRatio()
      val steamSpace = cfg.internalTankCapacity() - steamBuffer
      val tickWaterBudget = heatingChambers * cfg.heatingChamberThroughput() * (heat / cfg.maxHeat()) / ratio
      waterWork = Math.min(waterWork + tickWaterBudget, Math.max(tickWaterBudget, 1D))
      val waterToDrain = Misc.min(
        waterTank.getFluidAmount.toDouble,
        steamSpace / ratio,
        waterWork
      ).floor.toInt
      if (waterToDrain > 0) {
        val drained = waterTank.drain(waterToDrain, FluidAction.EXECUTE).getAmount
        if (drained > 0) {
          steamBuffer += drained * ratio
          waterWork = Math.max(0D, waterWork - drained)
        }
      }
    }

    // Consume steam and carbon to make syngas (supports sub-1 mB/t throughput configs)
    if (steamBuffer > 0 && carbonBuffer > 0 && mixingChambers > 0 && syngasTank.getFluidAmount < syngasTank.getCapacity && getControlStateWithDefault(ControlActions.mix, true)) {
      val tickThroughput = cfg.mixingChamberThroughput() * mixingChambers
      val maxByResources = Misc.min[Double](
        carbonBuffer / cfg.carbonPerMBSyngas(),
        steamBuffer / cfg.steamPerMBSyngas(),
        syngasTank.getCapacity - syngasTank.getFluidAmount
      )
      if (maxByResources >= 1D) {
        syngasWork = Math.min(syngasWork + tickThroughput, Math.max(tickThroughput, 1D))
        val addSyngas = Math.min(maxByResources, syngasWork).floor.toInt
        if (addSyngas > 0) {
          val filled = syngasTank.fill(new FluidStack(Fluids.syngas.source.get(), addSyngas), FluidAction.EXECUTE)
          if (filled > 0) {
            carbonBuffer := Math.max(0D, carbonBuffer.value - filled * cfg.carbonPerMBSyngas())
            steamBuffer := Math.max(0D, steamBuffer.value - filled * cfg.steamPerMBSyngas())
            syngasWork = Math.max(0D, syngasWork - filled)
            syngasProduced += filled
            carbonUsed += filled * cfg.carbonPerMBSyngas()
          }
        }
      }
    }

    // Consume fuel to add carbon
    for {
      slot <- 0 until inventory.size
      stack <- Option(inventory.getItem(slot))
      cValue <- CarbonValueRegistry.getValueOpt(stack)
      if cfg.internalTankCapacity() - carbonBuffer >= cValue
    } {
      inventory.removeItem(slot, 1)
      carbonBuffer += cValue
    }

    avgCarbonUsed.update(carbonUsed)
    avgSyngasProduced.update(syngasProduced)
    avgHeatDelta.update(heatDelta)
  })

  override def onModulesChanged(): Unit = {
    heatingChambers := getNumOfModules(Modules.heatingChamber)
    mixingChambers := getNumOfModules(Modules.mixingChamber)
    super.onModulesChanged()
  }

  override def getDisplayName: Component = Text.translate("advgenerators.gui.syngas.title")
  override def createMenu(id: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
    new ContainerSyngas(this, playerInventory, id)

  override val itemInput: IItemHandler = new InventoryItemHandler(inventory, _ => false, (_, _) => true)
  override val fluidInput: IFluidHandler = RestrictedFluidHandler.fillOnly(FluidMultiHandler.wrap(waterTank, steamTank))

  override val outputSlotsDef: OutputSlotsSyngas.type = OutputSlotsSyngas
  private val syngasOutputHandler: IFluidHandler = RestrictedFluidHandler.drainOnly(syngasTank)
  override def fluidOutputForSlot(slot: OutputSlotsSyngas.Slot): IFluidHandler = syngasOutputHandler

  override def redstoneSensorsType: Seq[GenericSensorType[BlockEntity, Boolean]] = Sensors.syngasSensors
  override def redstoneSensorSystem: SensorSystem[BlockEntity, Boolean] = Sensors

  override def availableControlActions = List(ControlActions.disabled, ControlActions.heatWater, ControlActions.mix)

  override def onBreak(): Unit = {
    super.onBreak()
    inventory.dropContent(level, getBlockPos)
  }
}
