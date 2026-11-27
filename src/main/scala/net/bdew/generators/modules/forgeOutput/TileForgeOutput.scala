package net.bdew.generators.modules.forgeOutput

import net.bdew.generators.registries.Modules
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
    getCore.flatMap(core =>
      getCfg(side) match {
        case Some(cfg) if checkCanOutput(cfg) => Some(core.powerOutput)
        case Some(_) => None
        // Before the output face is registered, only allow capability discovery
        // when the controller still has room for a new output face; strictly
        // enforce the maxOutputs limit once all faces are allocated.
        case None if core.outputFaces.size < core.maxOutputs => Some(core.powerOutput)
        case None => None
      }
    )

  val powerHandlers = new SidedCapHandler[IEnergyStorage](side => new EnergyDrainMonitor(
    new EnergyHandlerOptional(() => powerSourceForSide(side)),
    x => outputTracker.track(side, x.toFloat)
  ), allowNull = false)

  override def energyHandler(side: Direction): IEnergyStorage = powerHandlers.get(side)

  def getTargetPowerHandler(d: Direction): Option[IEnergyStorage] = {
    val target = getBlockPos.offset(d.getNormal)
    // Most NeoForge energy blocks are side-aware, but several cable/machine
    // implementations only expose an unsided handler. Try the touched face
    // first, then fall back to the unsided capability.
    List(
      Option(getLevel.getCapability(Capabilities.EnergyStorage.BLOCK, target, d.getOpposite)),
      Option(getLevel.getCapability(Capabilities.EnergyStorage.BLOCK, target, null))
    ).flatten.headOption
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
