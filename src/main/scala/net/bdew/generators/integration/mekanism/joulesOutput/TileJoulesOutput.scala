package net.bdew.generators.integration.mekanism.joulesOutput

import mekanism.api.Action
import mekanism.api.energy.IStrictEnergyHandler
import mekanism.common.capabilities.Capabilities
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

class TileJoulesOutput(teType: BlockEntityType[_], pos: BlockPos, state: BlockState)
  extends TileOutput[OutputConfigPower](teType, pos, state) with RSControllableOutput with TileForcedOutput {

  val kind: ModuleType = Modules.powerOutput

  override def getCore: Option[CIPowerOutput with CIPowerAccess] = getCoreAs[CIPowerOutput with CIPowerAccess]

  override val outputConfigType: Class[OutputConfigPower] = classOf[OutputConfigPower]
  override def makeCfgObject(face: Direction) = new OutputConfigPower("j")

  val outputTracker: TileOutputTracker[OutputConfigPower] = new TileOutputTracker(this, _.updateAvg(_))

  def getTargetJoulesHandler(d: Direction): Option[IStrictEnergyHandler] = {
    val target = getBlockPos.offset(d.getNormal)
    // Query the touched face first to respect Mekanism SideConfig, falling back
    // to the unsided handler only when no side-specific handler is exposed.
    List(
      Option(getLevel.getCapability(Capabilities.STRICT_ENERGY.block(), target, d.getOpposite)),
      Option(getLevel.getCapability(Capabilities.STRICT_ENERGY.block(), target, null))
    ).flatten.headOption
  }

  override def canConnectToFace(d: Direction): Boolean =
    forcedSides(d) || getTargetJoulesHandler(d).isDefined

  override def doOutput(face: Direction, cfg: OutputConfigPower): Unit = {
    for {
      core <- getCore if checkCanOutput(cfg)
      target <- getTargetJoulesHandler(face)
    } {
      val fePerJoule = Config.Integration.Mekanism.fePerJoule()
      if (fePerJoule > 0) {
        val maxJoules = Math.floor(core.power.stored / fePerJoule).toLong
        if (maxJoules > 0) {
          // IStrictEnergyHandler.insertEnergy returns the uninserted remainder.
          val simRemainder = target.insertEnergy(maxJoules, Action.SIMULATE)
          val canInsert = Math.max(0L, maxJoules - Math.max(0L, simRemainder))
          if (canInsert > 0) {
            val remainder = target.insertEnergy(canInsert, Action.EXECUTE)
            val inserted = Math.max(0L, canInsert - Math.max(0L, remainder))
            if (inserted > 0) {
              core.power.extract(inserted * fePerJoule, false)
              outputTracker.track(face, inserted.toFloat)
            }
          }
        }
      }
    }
  }
}
