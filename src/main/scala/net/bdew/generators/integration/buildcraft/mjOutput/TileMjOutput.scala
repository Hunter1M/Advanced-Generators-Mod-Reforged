package net.bdew.generators.integration.buildcraft.mjOutput

import buildcraft.lib.internal.mj.{IMjReceiver, MjCapabilities}
import net.bdew.generators.config.Config
import net.bdew.generators.controllers.CIPowerAccess
import net.bdew.generators.registries.Modules
import net.bdew.lib.multiblock.ModuleType
import net.bdew.lib.multiblock.data.OutputConfigPower
import net.bdew.lib.multiblock.interact.CIPowerOutput
import net.bdew.lib.multiblock.misc.TileForcedOutput
import net.bdew.lib.multiblock.tile.{RSControllableOutput, TileOutput, TileOutputTracker}
import net.minecraft.core.{BlockPos, Direction}
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction

class TileMjOutput(teType: BlockEntityType[_], pos: BlockPos, state: BlockState)
  extends TileOutput[OutputConfigPower](teType, pos, state) with RSControllableOutput with TileForcedOutput {

  val kind: ModuleType = Modules.powerOutput

  override def getCore: Option[CIPowerOutput with CIPowerAccess] = getCoreAs[CIPowerOutput with CIPowerAccess]

  override val outputConfigType: Class[OutputConfigPower] = classOf[OutputConfigPower]
  override def makeCfgObject(face: Direction) = new OutputConfigPower("mj")

  val outputTracker: TileOutputTracker[OutputConfigPower] = new TileOutputTracker(this, _.updateAvg(_))

  def getTargetMjReceiver(d: Direction): Option[IMjReceiver] = {
    val target = getBlockPos.offset(d.getNormal)
    List(
      Option(getLevel.getCapability(MjCapabilities.CAP_RECEIVER, target, d.getOpposite)),
      Option(getLevel.getCapability(MjCapabilities.CAP_RECEIVER, target, null))
    ).flatten.headOption
  }

  override def canConnectToFace(d: Direction): Boolean =
    forcedSides(d) || getTargetMjReceiver(d).isDefined

  private final val MicroMjPerMj = 1_000_000.0D

  override def doOutput(face: Direction, cfg: OutputConfigPower): Unit = {
    for {
      core <- getCore if checkCanOutput(cfg)
      target <- getTargetMjReceiver(face)
    } {
      val mjPerFe = Config.Integration.BuildCraft.mjPerFe()
      if (mjPerFe > 0) {
        val maxMicroMj = Math.floor(core.power.stored * mjPerFe * MicroMjPerMj).toLong
        if (maxMicroMj > 0) {
          // IMjReceiver.receivePower operates in microMJ and returns unaccepted excess power.
          val excess = target.receivePower(maxMicroMj, FluidAction.EXECUTE)
          val acceptedMicroMj = Math.max(0L, maxMicroMj - Math.max(0L, excess))
          if (acceptedMicroMj > 0) {
            val acceptedMj = acceptedMicroMj / MicroMjPerMj
            core.power.extract(acceptedMj / mjPerFe, false)
            outputTracker.track(face, acceptedMj.toFloat)
          }
        }
      }
    }
  }
}
