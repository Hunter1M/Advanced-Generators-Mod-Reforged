package net.bdew.lib.multiblock.tile

import net.bdew.lib.BdLib
import net.bdew.lib.PimpVanilla._
import net.bdew.lib.data.base.{TileDataSlotsTicking, UpdateKind}
import net.bdew.lib.multiblock.block.BlockModule
import net.bdew.lib.multiblock.data.DataSlotPosSet
import net.bdew.lib.multiblock.{ModuleType, MultiblockMachineConfig, ResourceProvider, Tools}
import net.minecraft.core.{BlockPos, Direction}
import net.minecraft.world.entity.player.Player

import scala.reflect.ClassTag

trait TileController extends TileDataSlotsTicking {
  val modules: DataSlotPosSet = new DataSlotPosSet("modules", this).setUpdate(UpdateKind.WORLD, UpdateKind.SAVE)

  def resources: ResourceProvider
  def cfg: MultiblockMachineConfig

  var acceptNewModules = true
  var revalidateOnNextTick = true
  var modulesChanged = true

  def getNumOfModules(kind: ModuleType): Int = getModuleTiles[TileModule].count(_.kind == kind)

  def getModuleTiles[T: ClassTag]: Set[T] = modules.flatMap(pos => getLevel.getTileSafe[T](pos)).toSet

  def getModuleBlocks[T: ClassTag]: Map[BlockPos, T] = modules.flatMap(pos => getLevel.getBlockSafe[T](pos) map (pos -> _)).toMap

  def getModulePositions(block: BlockModule[_]): Set[BlockPos] = modules.filter(pos => getLevel.getBlockState(pos).getBlock == block).toSet

  def onModulesChanged(): Unit
  def onClick(player: Player): Unit

  def moduleConnected(module: TileModule): Boolean = {
    if (acceptNewModules) {
      modules.add(module.getBlockPos)
      sendUpdateToClients()
      modulesChanged = true
      true
    } else false
  }

  def moduleRemoved(module: TileModule): Unit = {
    modules.remove(module.getBlockPos)
    sendUpdateToClients()
    revalidateOnNextTick = true
    modulesChanged = true
  }

  def onBreak(): Unit = {
    acceptNewModules = false
    getModuleTiles[TileModule].foreach(_.coreRemoved())
    modules.clear()
  }

  def validateModules(): Unit = {
    if (getLevel == null) return
    val hasUnloadedModule = modules.exists(x => !getLevel.isLoaded(x))
    modules.filter(x => {
      getLevel.isLoaded(x) && (getLevel.getTileSafe[TileModule](x).isEmpty || getLevel.getBlockSafe[BlockModule[TileModule]](x).isEmpty)
    }).foreach(x => {
      BdLib.logWarn("Block at %s is not a valid module, removing from machine %s at %s", x, this.getClass.getSimpleName, getBlockPos)
      modules.remove(x)
    })
    // A module can load before the controller's chunk (or be placed while the
    // controller chunk is unloaded). Give adjacent modules a chance to attach
    // before pruning the module set.
    if (acceptNewModules) {
      Direction.values().foreach { dir =>
        val neighborPos = getBlockPos.offset(dir.getNormal)
        if (getLevel.isLoaded(neighborPos))
          getLevel.getTileSafe[TileModule](neighborPos).foreach(_.tryConnect())
      }
    }
    val reachable = Tools.findReachableModules(getLevel, getBlockPos)
    // A controller can be replaced without its modules being broken; re-adopt
    // modules that still point at this controller position.
    if (acceptNewModules)
      modules ++= reachable
    // Do not prune modules when part of the multiblock spans an unloaded chunk.
    if (!hasUnloadedModule) {
      val toRemove = modules
        .filter(pos => getLevel.isLoaded(pos) && !reachable.contains(pos))
        .flatMap(pos => getLevel.getTileSafe[TileModule](pos))
      acceptNewModules = false
      toRemove.foreach(moduleRemoved)
      toRemove.foreach(_.coreRemoved())
      acceptNewModules = true
    }
    modulesChanged = true
    for {
      mpos <- modules if getLevel.isLoaded(mpos)
      a <- getLevel.getBlockSafe[BlockModule[TileModule]](mpos)
      b <- getLevel.getTileSafe[TileModule](mpos)
      if a.kind != b.kind
    } {
      sys.error("Type mismatch between Block/Tile Block=%s(%s) Tile=%s(%s)".format(a.kind, a, b.kind, b))
    }
  }

  serverTick.listen(() => {
    if (revalidateOnNextTick) {
      revalidateOnNextTick = false
      validateModules()
    }
    if (modulesChanged) {
      modulesChanged = false
      onModulesChanged()
      lastChange = getLevel.getGameTime
      sendUpdateToClients()
    }
  })
}
