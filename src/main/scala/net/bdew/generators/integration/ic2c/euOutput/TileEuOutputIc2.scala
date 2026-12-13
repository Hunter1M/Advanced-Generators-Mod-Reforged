package net.bdew.generators.integration.ic2c.euOutput

import ic2.api.energy.EnergyNet
import ic2.api.energy.tile.{IEnergyAcceptor, IEnergySource}
import net.bdew.generators.integration.ic2c.IC2Tier
import net.bdew.lib.multiblock.tile.TileController
import net.minecraft.core.{BlockPos, Direction}
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState

/**
 * IC2: Nostalgia subclass implementing IEnergySource. Only instantiated when IC2 is loaded.
 */
class TileEuOutputIc2(teType: BlockEntityType[_], pos: BlockPos, state: BlockState, tier: IC2Tier)
  extends TileEuOutput(teType, pos, state, tier) with IEnergySource {

  private var addedToNetwork = false

  private def addToNetwork(): Unit = {
    if (!addedToNetwork && getLevel != null && !getLevel.isClientSide) {
      EnergyNet.instance.addBlockEntityTile(this)
      addedToNetwork = true
    }
  }

  private def removeFromNetwork(): Unit = {
    if (addedToNetwork) {
      EnergyNet.instance.removeTile(this)
      addedToNetwork = false
    }
  }

  private def refreshNetwork(): Unit = {
    if (addedToNetwork && getLevel != null && !getLevel.isClientSide) {
      EnergyNet.instance.removeTile(this)
      EnergyNet.instance.addBlockEntityTile(this)
    }
  }

  override def onLoad(): Unit = {
    super.onLoad()
    addToNetwork()
  }

  override def setRemoved(): Unit = {
    removeFromNetwork()
    super.setRemoved()
  }

  override def onChunkUnloaded(): Unit = {
    removeFromNetwork()
    super.onChunkUnloaded()
  }

  override def getSourceTier: Int = tier.number

  override def getOfferedEnergy: Double = availableEu.toDouble

  override def connect(target: TileController): Unit = {
    super.connect(target)
    refreshNetwork()
  }

  override def coreRemoved(): Unit = {
    super.coreRemoved()
    refreshNetwork()
  }

  override def drawEnergy(amount: Double): Unit = {
    if (ratio > 0D)
      getCore.foreach(c => c.power.extract(amount / ratio, false))
    outputTracker.track(facing, amount.toFloat)
  }

  override def emitsEnergyTo(acceptor: IEnergyAcceptor, direction: Direction): Boolean =
    // Do not depend on getCore here: if this module's chunk loads before the controller's,
    // IC2 caches the emitting face while the core is absent and never refreshes it.
    // getOfferedEnergy() already returns 0 while disconnected or when redstone disables output.
    facing == direction

  override def facingChanged(): Unit = {
    super.facingChanged()
    refreshNetwork()
  }
}

object TileEuOutputIc2Factory {
  def create(teType: BlockEntityType[_], pos: BlockPos, state: BlockState, tier: IC2Tier): TileEuOutput =
    new TileEuOutputIc2(teType, pos, state, tier)
}
