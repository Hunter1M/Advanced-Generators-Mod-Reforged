package net.bdew.generators.integration.ic2c.euOutput

import net.bdew.generators.config.Config
import net.bdew.generators.controllers.CIPowerAccess
import net.bdew.generators.integration.ic2c.IC2Tier
import net.bdew.generators.integration.indrec.IndustrialRecraftedIntegration
import net.bdew.generators.registries.Modules
import net.bdew.lib.multiblock.ModuleType
import net.bdew.lib.multiblock.data.OutputConfigPower
import net.bdew.lib.multiblock.interact.CIPowerOutput
import net.bdew.lib.multiblock.tile.{RSControllableOutput, TileOutput, TileOutputTracker}
import net.minecraft.core.{BlockPos, Direction}
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState

/**
 * Shared EU output module supporting IC2: Nostalgia (via TileEuOutputIc2),
 * Modern Industrialization (via EnergyApi.SIDED), and Industrial Recrafted
 * (via IRCapabilities.ENERGY_BLOCK) without requiring any single EU mod at runtime.
 */
class TileEuOutput(teType: BlockEntityType[_], pos: BlockPos, state: BlockState, val tier: IC2Tier)
  extends TileOutput[OutputConfigPower](teType, pos, state) with RSControllableOutput {

  val kind: ModuleType = Modules.powerOutput

  override def getCore: Option[CIPowerOutput with CIPowerAccess] = getCoreAs[CIPowerOutput with CIPowerAccess]

  override val outputConfigType: Class[OutputConfigPower] = classOf[OutputConfigPower]
  override def makeCfgObject(face: Direction) = new OutputConfigPower("eu")

  val outputTracker: TileOutputTracker[OutputConfigPower] = new TileOutputTracker(this, _.updateAvg(_))

  def ratio: Double = Config.Integration.IC2.ratio()

  def facing: Direction = {
    val st = if (getLevel != null) getLevel.getBlockState(getBlockPos) else getBlockState
    st.getBlock match {
      case b: BlockEuOutput => b.getFacing(st)
      case _ => getBlockState.getBlock.asInstanceOf[BlockEuOutput].getFacing(getBlockState)
    }
  }

  def isOutputEnabledForFacing: Boolean = {
    getCore.isDefined && getCfg(facing).exists(checkCanOutput)
  }

  def availableEu: Long = {
    if (ratio <= 0D) return 0L
    val out = for {
      core <- getCore
      cfg <- getCfg(facing) if checkCanOutput(cfg)
    } yield Math.floor(core.power.stored * ratio).toLong
    Math.min(Math.max(0L, out.getOrElse(0L)), tier.maxPowerLong)
  }

  def totalStoredEu: Long = {
    if (ratio <= 0D) 0L
    else getCore.map(c => Math.max(0L, Math.floor(c.power.stored * ratio).toLong)).getOrElse(0L)
  }

  def totalCapacityEu: Long = {
    if (ratio <= 0D) 0L
    else getCore.map(c => Math.max(0L, Math.floor(c.power.capacity * ratio).toLong)).getOrElse(0L)
  }

  private var budgetTick: Long = -1L
  private var extractedThisTick: Long = 0L

  private def remainingTickBudget: Long = {
    val now = if (getLevel != null) getLevel.getGameTime else 0L
    if (now != budgetTick) {
      budgetTick = now
      extractedThisTick = 0L
    }
    Math.max(0L, tier.maxPowerLong - extractedThisTick)
  }

  def extractEu(maxEu: Long, simulate: Boolean): Long = {
    if (maxEu <= 0L || ratio <= 0D) return 0L
    val toTake = Math.min(Math.min(maxEu, availableEu), remainingTickBudget)
    if (toTake <= 0L) return 0L
    if (!simulate) {
      getCore.foreach(c => c.power.extract(toTake.toDouble / ratio, false))
      extractedThisTick += toTake
      outputTracker.track(facing, toTake.toFloat)
    }
    toTake
  }

  override def canConnectToFace(d: Direction): Boolean =
    d == facing

  def facingChanged(): Unit = {
    doRescanFaces()
    if (getLevel != null && !getLevel.isClientSide) {
      getLevel.invalidateCapabilities(getBlockPos)
    }
  }

  override def doOutput(face: Direction, cfg: OutputConfigPower): Unit = {
    if (face == facing && checkCanOutput(cfg) && IndustrialRecraftedIntegration.isAvailable) {
      IndustrialRecraftedIntegration.push(this)
    }
  }
}
