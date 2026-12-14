package net.bdew.generators.modules.forgeOutput

import net.bdew.generators.registries.Modules
import net.bdew.lib.block.BlockFace
import net.bdew.lib.capabilities.helpers.EnergyHelper
import net.bdew.lib.capabilities.helpers.energy.{EnergyDrainMonitor, EnergyHandlerOptional}
import net.bdew.lib.capabilities.SidedCapHandler
import net.bdew.lib.multiblock.ModuleType
import net.bdew.lib.multiblock.data.OutputConfigPower
import net.bdew.lib.multiblock.interact.CIPowerOutput
import net.bdew.lib.multiblock.misc.TileForcedOutput
import net.bdew.lib.multiblock.tile.{RSControllableOutput, TileOutput, TileOutputTracker}
import net.minecraft.core.{BlockPos, Direction}
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.energy.IEnergyStorage

class TileForgeOutput(teType: BlockEntityType[_], pos: BlockPos, state: BlockState) extends TileOutput[OutputConfigPower](teType, pos, state) with RSControllableOutput with TileForcedOutput {
  val kind: ModuleType = Modules.powerOutput

  override def getCore: Option[CIPowerOutput] = getCoreAs[CIPowerOutput]

  override val outputConfigType: Class[OutputConfigPower] = classOf[OutputConfigPower]
  override def makeCfgObject(face: Direction) = new OutputConfigPower("fe")

  val outputTracker: TileOutputTracker[OutputConfigPower] = new TileOutputTracker(this, _.updateAvg(_))

  def powerSourceForSide(side: Direction): Option[IEnergyStorage] =
    getCore.flatMap { core =>
      // Register a face lazily when a neighbour probes the capability, but only on the
      // server and only while the machine still has output slots left. Unlike the old
      // fallback this creates a real cfg, so redstone and output tracking are respected.
      if (getLevel != null && !getLevel.isClientSide &&
        core.outputFaces.get(BlockFace(getBlockPos, side)).isEmpty &&
        core.outputFaces.size < core.maxOutputs)
        core.newOutput(getBlockPos, side, makeCfgObject(side))

      getCfg(side) match {
        case Some(cfg) if checkCanOutput(cfg) => Some(core.powerOutput)
        case _ => None
      }
    }

  val powerHandlers = new SidedCapHandler[IEnergyStorage](side => new EnergyDrainMonitor(
    new EnergyHandlerOptional(() => powerSourceForSide(side)),
    x => outputTracker.track(side, x.toFloat)
  ), allowNull = false)

  override def energyHandler(side: Direction): IEnergyStorage = powerHandlers.get(side)

  def getTargetPowerHandler(d: Direction): Option[IEnergyStorage] = {
    val target: BlockPos = getBlockPos.offset(d.getStepX, d.getStepY, d.getStepZ)
    if (getLevel == null || !getLevel.isLoaded(target)) return None
    // Most NeoForge energy blocks are side-aware, but several cable/machine
    // implementations only expose an unsided handler. Try the touched face
    // first, then fall back to the unsided capability.
    List(
      Option(getLevel.getCapability(Capabilities.EnergyStorage.BLOCK, target, d.getOpposite)),
      Option(getLevel.getCapability(Capabilities.EnergyStorage.BLOCK, target, null))
    ).flatten.headOption.filter(_.canReceive)
  }

  override def canConnectToFace(d: Direction): Boolean =
    forcedSides(d) || getTargetPowerHandler(d).isDefined

  override def doOutput(face: Direction, cfg: OutputConfigPower): Unit = {
    for {
      core <- getCore if checkCanOutput(cfg)
      target <- getTargetPowerHandler(face)
    } {
      val moved = EnergyHelper.pushEnergy(core.powerOutput, target, false)
      outputTracker.track(face, moved.toFloat)
    }
  }
}
