package net.bdew.generators.integration.mekanism.gasInput

import mekanism.api.Action
import mekanism.api.chemical.{ChemicalStack, IChemicalHandler}
import mekanism.common.capabilities.Capabilities
import net.bdew.generators.modules.BaseModule
import net.bdew.generators.registries.Modules
import net.bdew.lib.BdLib
import net.bdew.lib.multiblock.ModuleType
import net.bdew.lib.multiblock.interact.CIFluidInput
import net.bdew.lib.multiblock.tile.TileModule
import net.bdew.lib.tile.TileExtended
import net.minecraft.core.{BlockPos, Direction}
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction

class BlockGasInput extends BaseModule[TileGasInput](Modules.fluidInput)

class TileGasInput(teType: BlockEntityType[_], pos: BlockPos, state: BlockState)
  extends TileExtended(teType, pos, state) with TileModule {

  val kind: ModuleType = Modules.fluidInput

  override def getCore: Option[CIFluidInput] = getCoreAs[CIFluidInput]

  val chemicalHandler: IChemicalHandler = new IChemicalHandler {
    private def target: Option[IFluidHandler] = getCore.map(_.fluidInput)

    override def getChemicalTanks: Int = target.map(_.getTanks).getOrElse(0)

    override def getChemicalInTank(tank: Int): ChemicalStack = {
      target match {
        case Some(h) if tank >= 0 && tank < h.getTanks =>
          GasConversion.fluidToChemical(getLevel, h.getFluidInTank(tank))
        case _ => ChemicalStack.EMPTY
      }
    }

    override def setChemicalInTank(tank: Int, stack: ChemicalStack): Unit = {
      if (!stack.isEmpty) {
        insertChemical(tank, stack, Action.EXECUTE)
      }
    }

    override def getChemicalTankCapacity(tank: Int): Long = {
      target match {
        case Some(h) if tank >= 0 && tank < h.getTanks => h.getTankCapacity(tank).toLong
        case _ => 0L
      }
    }

    override def isValid(tank: Int, stack: ChemicalStack): Boolean = {
      if (stack.isEmpty) return false
      target match {
        case Some(h) if tank >= 0 && tank < h.getTanks =>
          val fluid = GasConversion.chemicalToFluid(getLevel, stack)
          !fluid.isEmpty && h.isFluidValid(tank, fluid)
        case _ => false
      }
    }

    override def insertChemical(tank: Int, stack: ChemicalStack, action: Action): ChemicalStack = {
      if (stack.isEmpty) return ChemicalStack.EMPTY
      target match {
        case Some(h) if tank >= 0 && tank < h.getTanks =>
          val fluid = GasConversion.chemicalToFluid(getLevel, stack)
          if (fluid.isEmpty || !h.isFluidValid(tank, fluid)) return stack
          val fluidAction = if (action.execute()) FluidAction.EXECUTE else FluidAction.SIMULATE
          val filled = h.fill(fluid, fluidAction)
          if (filled <= 0) stack
          else if (filled >= stack.getAmount) ChemicalStack.EMPTY
          else stack.copyWithAmount(stack.getAmount - filled)
        case _ => stack
      }
    }

    override def extractChemical(tank: Int, amount: Long, action: Action): ChemicalStack =
      ChemicalStack.EMPTY
  }
}

object MekanismGasInputCaps {
  def register(teTypeSupplier: () => BlockEntityType[TileGasInput]): Unit = {
    BdLib.modBus.addListener((event: RegisterCapabilitiesEvent) => {
      event.registerBlockEntity(Capabilities.CHEMICAL.block(), teTypeSupplier(),
        (te: TileGasInput, _: Direction) => te.chemicalHandler)
    })
  }
}
