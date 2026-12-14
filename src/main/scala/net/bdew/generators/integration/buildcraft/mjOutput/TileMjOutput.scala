package net.bdew.generators.integration.buildcraft.mjOutput

import buildcraft.lib.internal.mj.{IMjConnector, IMjPassiveProvider, IMjReceiver, MjCapabilities}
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
    val target: BlockPos = getBlockPos.offset(d.getStepX, d.getStepY, d.getStepZ)
    if (getLevel == null || !getLevel.isLoaded(target)) return None
    Option(getLevel.getCapability(MjCapabilities.CAP_RECEIVER, target, d.getOpposite))
      .filter(_.canReceive)
  }

  override def canConnectToFace(d: Direction): Boolean =
    forcedSides(d) || getTargetMjReceiver(d).isDefined

  private final val MicroMjPerMj = 1_000_000.0D

  private val mjProvider: IMjPassiveProvider = new IMjPassiveProvider {
    override def canConnect(other: IMjConnector): Boolean = true

    override def extractPower(minPower: Long, maxPower: Long, simulate: Boolean): Long = {
      val mjPerFe = Config.Integration.BuildCraft.mjPerFe()
      if (maxPower <= 0L || mjPerFe <= 0D) return 0L
      getCore match {
        case Some(core) =>
          val availableMicroMj = Math.floor(core.power.stored * mjPerFe * MicroMjPerMj).toLong
          val taken = Math.max(0L, Math.min(maxPower, availableMicroMj))
          if (taken > 0L && !simulate)
            core.power.extract(taken / MicroMjPerMj / mjPerFe, false)
          taken
        case None => 0L
      }
    }
  }

  /** Connector presence enables the pipe to connect; it does not by itself transfer power. */
  def mjConnectorForSide(side: Direction): IMjConnector = mjProvider

  /** Expose the source only on configured output faces (accept both context conventions). */
  def mjCapabilityForSide(side: Direction): IMjPassiveProvider = {
    if (side == null) mjProvider
    else if (getCfg(side).exists(checkCanOutput) || getCfg(side.getOpposite).exists(checkCanOutput)) mjProvider
    else null
  }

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
