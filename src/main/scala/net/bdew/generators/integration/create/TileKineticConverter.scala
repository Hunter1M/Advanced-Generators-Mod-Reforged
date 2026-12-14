package net.bdew.generators.integration.create

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour
import net.bdew.generators.controllers.CIPowerAccess
import net.bdew.lib.multiblock.tile.{TileController, TileModule, TileOutput}
import net.minecraft.core.{BlockPos, Direction, HolderLookup}
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.energy.{EnergyStorage, IEnergyStorage}

import java.util.{List => JList}

class TileKineticConverter(teType: BlockEntityType[_], pos: BlockPos, state: BlockState, val cfg: ConfigKineticConverter)
  extends GeneratingKineticBlockEntity(teType, pos, state) {

  private val buffer = new EnergyStorage(cfg.buffer(), Math.min(cfg.buffer().toLong, cfg.fePerTick().toLong * 4L).toInt, cfg.buffer(), 0)
  private val inputOnly = new IEnergyStorage {
    override def receiveEnergy(maxReceive: Int, simulate: Boolean): Int = {
      val received = buffer.receiveEnergy(maxReceive, simulate)
      if (!simulate && received > 0) setChanged()
      received
    }
    override def extractEnergy(maxExtract: Int, simulate: Boolean): Int = 0
    override def getEnergyStored: Int = buffer.getEnergyStored
    override def getMaxEnergyStored: Int = buffer.getMaxEnergyStored
    override def canExtract: Boolean = false
    override def canReceive: Boolean = true
  }
  private var powered = false
  private val directions = Direction.values()

  def energyHandler: IEnergyStorage = inputOnly

  override def addBehaviours(behaviours: JList[BlockEntityBehaviour]): Unit = {}

  override def getGeneratedSpeed: Float =
    if (powered) cfg.speed().toFloat else 0.0F

  // Create multiplies calculateAddedStressCapacity by abs(speed) to compute total SU,
  // so divide the configured total StressCapacity by SpeedRPM to match config docs.
  override def calculateAddedStressCapacity: Float = {
    val cap = if (powered) cfg.stressCapacity().toFloat / Math.max(1, cfg.speed()).toFloat else 0.0F
    // Create subtracts lastCapacityProvided from unloadedCapacity when this BE rejoins a network,
    // then adds calculateAddedStressCapacity again. If this field is not kept in sync, every
    // chunk reload permanently doubles the generated SU.
    this.lastCapacityProvided = cap
    cap
  }

  override def initialize(): Unit = {
    super.initialize()
    if (level != null && !level.isClientSide) {
      val cost = cfg.fePerTick()
      val startThreshold = Math.min(buffer.getMaxEnergyStored, Math.min(cost.toLong * 2L, Int.MaxValue.toLong).toInt)
      powered = buffer.getEnergyStored >= startThreshold && buffer.extractEnergy(cost, true) >= cost
      updateGeneratedRotation()
    }
  }

  override protected def write(tag: CompoundTag, registries: HolderLookup.Provider, clientPacket: Boolean): Unit = {
    super.write(tag, registries, clientPacket)
    tag.putBoolean("ag_powered", powered)
    if (!clientPacket)
      tag.putInt("ag_buffer", buffer.getEnergyStored)
  }

  override protected def read(tag: CompoundTag, registries: HolderLookup.Provider, clientPacket: Boolean): Unit = {
    super.read(tag, registries, clientPacket)
    powered = tag.getBoolean("ag_powered")
    if (!clientPacket && tag.contains("ag_buffer")) {
      // Clear any existing energy first so repeated read() calls do not add on top.
      while (buffer.getEnergyStored > 0) {
        val drained = buffer.extractEnergy(buffer.getEnergyStored, false)
        if (drained <= 0) return
      }
      // EnergyStorage.receiveEnergy respects maxReceive, which is intentionally
      // smaller than the buffer, so restore the saved amount in chunks.
      var remaining = tag.getInt("ag_buffer")
      while (remaining > 0) {
        val moved = buffer.receiveEnergy(remaining, false)
        if (moved <= 0) remaining = 0
        else remaining -= moved
      }
    }
  }

  private def pullFromAdjacentMultiblock(): Unit = {
    val space = buffer.getMaxEnergyStored - buffer.getEnergyStored
    if (space <= 0 || level == null) return
    val maxPull = Math.min(space, Math.min(cfg.buffer().toLong, cfg.fePerTick().toLong * 4L).toInt)
    if (maxPull <= 0) return

    var remaining = maxPull
    var pulledAny = false
    for (dir <- directions if remaining > 0) {
      val neighborPos: BlockPos = worldPosition.offset(dir.getStepX, dir.getStepY, dir.getStepZ)
      if (level.isLoaded(neighborPos)) {
        val powerSource: Option[CIPowerAccess] = level.getBlockEntity(neighborPos) match {
          case ctrl: TileController with CIPowerAccess => Some(ctrl)
          // Skip output modules (like Flux Generator) so their face redstone config & tracking remain authoritative.
          case _: TileOutput[_] => None
          case mod: TileModule => mod.getCore.collect { case p: CIPowerAccess => p }
          case _ => None
        }
        powerSource.foreach { core =>
          val wholeAvailable = Math.min(remaining.toDouble, Math.max(0D, core.power.stored.floor))
          if (wholeAvailable >= 1D) {
            val acceptedSim = buffer.receiveEnergy(wholeAvailable.toInt, true)
            if (acceptedSim > 0) {
              val extracted = core.power.extract(acceptedSim.toDouble, false).floor.toInt
              if (extracted > 0) {
                buffer.receiveEnergy(extracted, false)
                remaining -= extracted
                pulledAny = true
              }
            }
          }
        }
      }
    }
    if (pulledAny) setChanged()
  }

  override def tick(): Unit = {
    super.tick()
    if (level != null && !level.isClientSide) {
      pullFromAdjacentMultiblock()
      val cost = cfg.fePerTick()
      // Hysteresis: start with up to a 2-tick reserve (capped to buffer capacity so valid small buffers can still start).
      val startThreshold = Math.min(buffer.getMaxEnergyStored, Math.min(cost.toLong * 2L, Int.MaxValue.toLong).toInt)
      val canRun =
        if (powered) buffer.extractEnergy(cost, true) >= cost
        else buffer.getEnergyStored >= startThreshold && buffer.extractEnergy(cost, true) >= cost
      if (canRun) {
        buffer.extractEnergy(cost, false)
        setChanged()
      }
      if (canRun != powered) {
        powered = canRun
        updateGeneratedRotation()
        setChanged()
      }
    }
  }
}
