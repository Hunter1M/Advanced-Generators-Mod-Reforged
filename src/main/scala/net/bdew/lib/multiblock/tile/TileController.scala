package net.bdew.lib.multiblock.tile

import net.bdew.lib.BdLib
import net.bdew.lib.PimpVanilla._
import net.bdew.lib.data.base.{TileDataSlotsTicking, UpdateKind}
import net.bdew.lib.multiblock.block.BlockModule
import net.bdew.lib.multiblock.data.{DataSlotModuleKinds, DataSlotPosSet}
import net.bdew.lib.multiblock.{ModuleType, MultiblockMachineConfig, ResourceProvider, Tools}
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.{BlockPos, Direction}
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.block.Block

import scala.reflect.ClassTag

trait TileController extends TileDataSlotsTicking {
  val modules: DataSlotPosSet = new DataSlotPosSet("modules", this).setUpdate(UpdateKind.WORLD, UpdateKind.SAVE)
  val moduleKinds: DataSlotModuleKinds = new DataSlotModuleKinds("moduleKinds", this).setUpdate(UpdateKind.SAVE)

  def resources: ResourceProvider
  def cfg: MultiblockMachineConfig

  var acceptNewModules = true
  var revalidateOnNextTick = true
  var modulesChanged = true

  def hasUnloadedModule: Boolean =
    getLevel != null && modules.exists(pos => !getLevel.isLoaded(pos))

  def hasUnknownUnloadedModule: Boolean =
    getLevel != null && modules.exists(pos => !getLevel.isLoaded(pos) && !moduleKinds.contains(pos))

  def getBlockForModule(pos: BlockPos): Option[Block] = {
    if (getLevel != null && getLevel.isLoaded(pos)) {
      val block = getLevel.getBlockState(pos).getBlock
      val key = BuiltInRegistries.BLOCK.getKey(block)
      if (key != null) moduleKinds.put(pos, key)
      Some(block)
    } else {
      moduleKinds.get(pos).flatMap(id => {
        val opt = BuiltInRegistries.BLOCK.getOptional(id)
        if (opt.isPresent) Some(opt.get()) else None
      })
    }
  }

  def getNumOfModules(kind: ModuleType): Int = modules.count { pos =>
    getBlockForModule(pos) match {
      case Some(bm: BlockModule[_]) => bm.kind == kind
      case _ => getLevel != null && getLevel.isLoaded(pos) && getLevel.getTileSafe[TileModule](pos).exists(_.kind == kind)
    }
  }

  def getModuleTiles[T: ClassTag]: Set[T] =
    if (getLevel == null) Set.empty
    else modules.filter(getLevel.isLoaded).flatMap(pos => getLevel.getTileSafe[T](pos)).toSet

  def getModuleBlocks[T: ClassTag](implicit ct: ClassTag[T]): Map[BlockPos, T] =
    modules.flatMap { pos =>
      getBlockForModule(pos).collect {
        case b if ct.runtimeClass.isInstance(b) => pos -> b.asInstanceOf[T]
      }
    }.toMap

  def getModulePositions(block: BlockModule[_]): Set[BlockPos] =
    modules.filter(pos => getBlockForModule(pos).contains(block)).toSet

  def onModulesChanged(): Unit
  def onClick(player: Player): Unit

  def moduleConnected(module: TileModule): Boolean = {
    if (acceptNewModules) {
      val pos = module.getBlockPos
      val wasPresent = modules.contains(pos)
      modules.add(pos)
      if (getLevel != null && getLevel.isLoaded(pos)) {
        val key = BuiltInRegistries.BLOCK.getKey(getLevel.getBlockState(pos).getBlock)
        if (key != null) moduleKinds.put(pos, key)
      }
      if (!wasPresent) {
        modules.updated()
        modulesChanged = true
      }
      true
    } else false
  }

  def moduleRemoved(module: TileModule): Unit = {
    if (modules.remove(module.getBlockPos))
      modules.updated()
    moduleKinds.remove(module.getBlockPos)
    sendUpdateToClients()
    revalidateOnNextTick = true
    modulesChanged = true
  }

  def onBreak(): Unit = {
    acceptNewModules = false
    getModuleTiles[TileModule].foreach(_.coreRemoved())
    modules.clear()
    modules.updated()
    moduleKinds.clear()
  }

  def validateModules(): Unit = {
    if (getLevel == null) return
    modules.filter(x => {
      getLevel.isLoaded(x) && (getLevel.getTileSafe[TileModule](x).isEmpty || getLevel.getBlockSafe[BlockModule[TileModule]](x).isEmpty)
    }).foreach(x => {
      BdLib.logWarn("Block at %s is not a valid module, removing from machine %s at %s", x, this.getClass.getSimpleName, getBlockPos)
      if (modules.remove(x)) modules.updated()
      moduleKinds.remove(x)
    })
    // Record block IDs for all currently loaded modules so future chunk unloads preserve capacities.
    modules.filter(getLevel.isLoaded).foreach { pos =>
      val key = BuiltInRegistries.BLOCK.getKey(getLevel.getBlockState(pos).getBlock)
      if (key != null) moduleKinds.put(pos, key)
    }
    // A module can load before the controller's chunk (or be placed while the
    // controller chunk is unloaded). Give adjacent modules a chance to attach
    // before pruning the module set.
    if (acceptNewModules) {
      Direction.values().foreach { dir =>
        val neighborPos: BlockPos = getBlockPos.offset(dir.getStepX, dir.getStepY, dir.getStepZ)
        if (getLevel.isLoaded(neighborPos))
          getLevel.getTileSafe[TileModule](neighborPos).foreach(_.tryConnect())
      }
    }
    val reachable = Tools.findReachableModules(getLevel, getBlockPos, modules.toSet)
    // A controller can be replaced without its modules being broken; re-adopt
    // modules that still point at this controller position, but only if they are
    // still valid for this machine's module limits and compatibility rules.
    if (acceptNewModules) {
      for (pos <- reachable if !modules.contains(pos)) {
        val module = getLevel.getTileSafe[TileModule](pos)
        val kindAllowed = getBlockForModule(pos) match {
          case Some(bm: BlockModule[_]) =>
            cfg.modules().get(bm.kind).exists(limit => getNumOfModules(bm.kind) < limit)
          case _ => false
        }
        if (kindAllowed && module.exists(_.canConnectToCore(getBlockPos))) {
          modules.add(pos)
          if (getLevel.isLoaded(pos)) {
            val key = BuiltInRegistries.BLOCK.getKey(getLevel.getBlockState(pos).getBlock)
            if (key != null) moduleKinds.put(pos, key)
          }
          modules.updated()
        }
      }
    }
    // Prune loaded modules that are no longer reachable even across known unloaded bridges.
    // Never prune unloaded positions themselves; they will validate when their chunk reloads.
    val toRemove = modules
      .filter(pos => getLevel.isLoaded(pos) && !reachable.contains(pos))
      .flatMap(pos => getLevel.getTileSafe[TileModule](pos))
    if (toRemove.nonEmpty) {
      acceptNewModules = false
      toRemove.foreach(moduleRemoved)
      toRemove.foreach(_.coreRemoved())
      acceptNewModules = true
    }
    moduleKinds.retainAll(modules)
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
