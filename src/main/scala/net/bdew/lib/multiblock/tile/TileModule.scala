package net.bdew.lib.multiblock.tile

import net.bdew.lib.PimpVanilla._
import net.bdew.lib.data.base.{TileDataSlots, UpdateKind}
import net.bdew.lib.multiblock.data.DataSlotPos
import net.bdew.lib.multiblock.{ModuleType, Tools}
import net.minecraft.core.BlockPos

import scala.reflect.ClassTag

trait TileModule extends TileDataSlots {
  val kind: ModuleType
  val connected: DataSlotPos = DataSlotPos("connected", this).setUpdate(UpdateKind.WORLD, UpdateKind.SAVE, UpdateKind.RENDER, UpdateKind.MODEL_DATA)

  def getCoreAs[T <: TileController : ClassTag]: Option[T] =
    if (getLevel == null) None
    else connected flatMap (p => if (getLevel.isLoaded(p)) getLevel.getTileSafe[T](p) else None)

  def getCore: Option[TileController] = getCoreAs[TileController]

  def connect(target: TileController): Unit = {
    if (target.moduleConnected(this)) {
      connected.set(target.getBlockPos)
      getLevel.updateNeighborsAt(getBlockPos, getBlockState.getBlock)
      sendUpdateToClients()
    }
  }

  def coreRemoved(): Unit = {
    connected.unset()
    getLevel.updateNeighborsAt(getBlockPos, getBlockState.getBlock)
    sendUpdateToClients()
  }

  def onBreak(): Unit = {
    getCore foreach (_.moduleRemoved(this))
  }

  def canConnectToCore(br: BlockPos) = true

  /** Re-register with the current core, or look for a new one. Used on chunk load and interaction. */
  def ensureConnected(): Unit = {
    getCore match {
      case Some(core) => core.moduleConnected(this)
      case None => tryConnect()
    }
  }

  override def onLoad(): Unit = {
    // BlockEntity.onLoad is empty; calling super here would force a Scala super
    // accessor into every concrete TileOutput/module subclass.
    if (getLevel != null && !getLevel.isClientSide)
      ensureConnected()
  }

  def tryConnect(): Unit = {
    // If we already point at a controller in an unloaded chunk, do not look for another
    // core. The original controller may still exist; re-attaching to a neighbour would
    // steal this module from the wrong multiblock when the chunk reloads.
    if (connected.value.exists(p => getLevel == null || !getLevel.isLoaded(p))) return
    if (getCore.isEmpty) {
      for {
        conn <- Tools.findConnections(getLevel, getBlockPos, kind).headOption if canConnectToCore(conn)
        core <- getLevel.getTileSafe[TileController](conn)
      } {
        connect(core)
      }
    }
  }
}
