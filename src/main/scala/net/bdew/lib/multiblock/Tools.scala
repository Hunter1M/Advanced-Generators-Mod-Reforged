package net.bdew.lib.multiblock

import net.bdew.lib.PimpVanilla._
import net.bdew.lib.multiblock.tile.{TileController, TileModule}
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

import scala.collection.mutable

object Tools {
  def canConnect(world: Level, core: BlockPos, kind: ModuleType): Boolean = {
    world.getTileSafe[TileController](core) exists { t =>
      !t.hasUnknownUnloadedModule &&
        t.cfg.modules().get(kind).exists(_ > t.getNumOfModules(kind))
    }
  }

  def findConnections(world: Level, start: BlockPos, kind: ModuleType): Iterable[BlockPos] =
    (start.neighbours.values.filter(world.isLoaded) flatMap { pos =>
      (world.getBlockEntity(pos) match {
        case t: TileModule => t.connected.value
        case t: TileController => Some(pos)
        case _ => None
      }) filter (x => world.isLoaded(x) && canConnect(world, x, kind))
    }).toList.distinct

  def getConnectedNeighbours(w: Level, core: BlockPos, pos: BlockPos, seen: mutable.Set[BlockPos], knownModules: Set[BlockPos] = Set.empty): Iterable[BlockPos] =
    pos.neighbours.values
      .filterNot(seen.contains)
      .filter { p =>
        if (w.isLoaded(p))
          w.getTileSafe[TileModule](p).exists(_.connected.contains(core))
        else
          knownModules.contains(p)
      }

  def findReachableModules(world: Level, core: BlockPos, knownModules: Set[BlockPos] = Set.empty): Set[BlockPos] = {
    val seen = mutable.Set.empty[BlockPos]
    val queue = mutable.Queue.empty[BlockPos]
    for (n <- getConnectedNeighbours(world, core, core, seen, knownModules) if seen.add(n))
      queue.enqueue(n)
    while (queue.nonEmpty) {
      val current = queue.dequeue()
      for (n <- getConnectedNeighbours(world, core, current, seen, knownModules) if seen.add(n))
        queue.enqueue(n)
    }
    seen.toSet
  }
}
