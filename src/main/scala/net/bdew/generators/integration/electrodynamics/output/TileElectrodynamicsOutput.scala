package net.bdew.generators.integration.electrodynamics.output

import electrodynamics.common.tile.electricitygrid.GenericTileWire
import electrodynamics.prefab.utilities.ElectricityUtils
import net.bdew.generators.config.Config
import net.bdew.generators.controllers.CIPowerAccess
import net.bdew.generators.registries.Modules
import net.bdew.lib.multiblock.ModuleType
import net.bdew.lib.multiblock.data.OutputConfigPower
import net.bdew.lib.multiblock.interact.CIPowerOutput
import net.bdew.lib.multiblock.misc.TileForcedOutput
import net.bdew.lib.multiblock.tile.{RSControllableOutput, TileOutput, TileOutputTracker}
import net.minecraft.core.{BlockPos, Direction}
import net.minecraft.world.level.block.entity.{BlockEntity, BlockEntityType}
import net.minecraft.world.level.block.state.BlockState
import voltaic.api.electricity.ICapabilityElectrodynamic
import voltaic.prefab.utilities.`object`.TransferPack
import voltaic.registers.VoltaicCapabilities

class TileElectrodynamicsOutput(teType: BlockEntityType[_], pos: BlockPos, state: BlockState)
  extends TileOutput[OutputConfigPower](teType, pos, state) with RSControllableOutput with TileForcedOutput {

  val kind: ModuleType = Modules.powerOutput

  override def getCore: Option[CIPowerOutput with CIPowerAccess] = getCoreAs[CIPowerOutput with CIPowerAccess]

  override val outputConfigType: Class[OutputConfigPower] = classOf[OutputConfigPower]
  override def makeCfgObject(face: Direction) = new OutputConfigPower("j")

  val outputTracker: TileOutputTracker[OutputConfigPower] = new TileOutputTracker(this, _.updateAvg(_))

  /**
   * Electrodynamics' BlockWire.getConnection only recognises a neighbour as connectable when
   * it exposes CAPABILITY_ELECTRODYNAMIC_BLOCK (or an FE storage). This producer-only marker
   * makes the visual/electrical connection possible without letting the wire pull power from
   * us; normal energy transfer still goes through doOutput/receivePower.
   */
  private val electrodynamicMarker: ICapabilityElectrodynamic = new ICapabilityElectrodynamic {
    private def joulesPerFe: Double = Config.Integration.Electrodynamics.joulesPerFe()

    override def getJoulesStored(): Double =
      getCore.map(c => Math.floor(c.power.stored * joulesPerFe)).getOrElse(0D)

    override def getMaxJoulesStored(): Double =
      getCore.map(c => Math.floor(c.power.capacity * joulesPerFe)).getOrElse(0D)

    override def setJoulesStored(energy: Double): Unit = {}

    override def isEnergyReceiver(): Boolean = false
    override def isEnergyProducer(): Boolean = true
    override def onChange(): Unit = {}

    override def extractPower(pack: TransferPack, simulate: Boolean): TransferPack = TransferPack.EMPTY
    override def receivePower(pack: TransferPack, simulate: Boolean): TransferPack = TransferPack.EMPTY
    override def getConnectedLoad(profile: ICapabilityElectrodynamic.LoadProfile, side: Direction): TransferPack = TransferPack.EMPTY
  }

  /** Only expose the marker on faces that are actually registered as outputs. */
  def electrodynamicHandler(side: Direction): ICapabilityElectrodynamic =
    if (side == null || getCfg(side).isDefined) electrodynamicMarker else null

  def getTarget(d: Direction): Option[BlockEntity] = {
    val target: BlockPos = getBlockPos.offset(d.getStepX, d.getStepY, d.getStepZ)
    if (getLevel == null || !getLevel.isLoaded(target)) return None
    val be = getLevel.getBlockEntity(target)
    // A wire does not query our capability until its own connection check runs, and our
    // capability is deliberately gated on the face already being an output. Recognise
    // wires directly so the initial face registration can break that cycle.
    if (be != null && (be.isInstanceOf[GenericTileWire] ||
      ElectricityUtils.isElectricReceiver(be, d.getOpposite))) Some(be) else None
  }

  override def canConnectToFace(d: Direction): Boolean =
    forcedSides(d) || getTarget(d).isDefined

  override def doOutput(face: Direction, cfg: OutputConfigPower): Unit = {
    for {
      core <- getCore if checkCanOutput(cfg)
      target <- getTarget(face)
    } {
      val joulesPerFe = Config.Integration.Electrodynamics.joulesPerFe()
      if (joulesPerFe > 0) {
        val maxJoules = Math.floor(core.power.stored * joulesPerFe)
        if (maxJoules > 0) {
          val side = face.getOpposite
          val preferred = Config.Integration.Electrodynamics.voltage()
          val electrodynamic = getLevel.getCapability(VoltaicCapabilities.CAPABILITY_ELECTRODYNAMIC_BLOCK,
            target.getBlockPos, side)
          val voltage =
            if (electrodynamic != null && electrodynamic.getMinimumVoltage > 0) {
              val minV = electrodynamic.getMinimumVoltage
              val maxV = electrodynamic.getMaximumVoltage
              if (maxV >= minV)
                Math.max(minV, Math.min(preferred, maxV))
              else
                minV // initial network voltage is 0; using 120 V permanently under-volts the wire
            } else
              Math.min(preferred, 120.0D) // Electrodynamics' FE bridge is safe up to 120 V

          val offered = TransferPack.joulesVoltage(maxJoules, voltage)
          val simulated = ElectricityUtils.receivePower(target, side, offered, true)
          if (simulated.getJoules > 0) {
            val accepted = ElectricityUtils.receivePower(target, side, offered, false)
            val joules = accepted.getJoules
            if (joules > 0) {
              core.power.extract(joules / joulesPerFe, false)
              outputTracker.track(face, joules.toFloat)
            }
          }
        }
      }
    }
  }
}
