package net.bdew.lib.capabilities.helpers

import net.bdew.lib.capabilities.adapters.InventoryAdapter
import net.bdew.lib.capabilities.{CapAdapters, CapabilityProvider}
import net.minecraft.core.{BlockPos, Direction}
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.items.IItemHandler

object ItemHelper {
  CapAdapters.add(Capabilities.ItemHandler.BLOCK, InventoryAdapter)

  def hasItemHandler(world: Level, pos: BlockPos, side: Direction): Boolean =
    getItemHandler(world, pos, side).isDefined

  def hasItemHandler(stack: ItemStack): Boolean =
    getItemHandler(stack).isDefined

  def getItemHandler(world: Level, pos: BlockPos, side: Direction): Option[IItemHandler] = {
    // getCapability/getBlockEntity both load chunks. Never touch an unloaded position from
    // a ticking machine, otherwise cross-chunk lookups synchronously force-load terrain.
    if (world == null || !world.isLoaded(pos)) return None
    Option(world.getCapability(Capabilities.ItemHandler.BLOCK, pos, side)).orElse {
      val tile = world.getBlockEntity(pos)
      if (tile == null) None
      else CapAdapters.get(Capabilities.ItemHandler.BLOCK).wrap(tile, side)
    }
  }

  def getItemHandler(stack: ItemStack): Option[IItemHandler] = {
    if (stack.isEmpty) return None
    Option(stack.getCapability(Capabilities.ItemHandler.ITEM)).orElse(
      CapAdapters.get(Capabilities.ItemHandler.ITEM).wrap(stack)
    )
  }

  def pushItems(from: IItemHandler, to: IItemHandler, maxItems: Int = Int.MaxValue, filter: ItemStack => Boolean = !_.isEmpty): Unit = {
    var itemsPushed = 0
    var fromSlot = 0
    while (fromSlot < from.getSlots && itemsPushed < maxItems) {
      if (filter(from.getStackInSlot(fromSlot))) {
        val canExtract = from.extractItem(fromSlot, maxItems - itemsPushed, true)
        if (!canExtract.isEmpty) {
          // Never hand the simulated stack itself to another handler: some modded
          // handlers mutate the input stack, which corrupts the source count.
          var remaining = canExtract.copy()
          var toSlot = 0
          while (toSlot < to.getSlots && !remaining.isEmpty && itemsPushed < maxItems) {
            val offered = remaining.copy()
            val original = offered.getCount
            val leftAfterInsert = to.insertItem(toSlot, offered, false)
            val left = if (leftAfterInsert == null) 0 else Math.max(0, leftAfterInsert.getCount)
            val moved = Math.max(0, Math.min(original, original - left))
            if (moved > 0) {
              from.extractItem(fromSlot, moved, false)
              itemsPushed += moved
              remaining.shrink(moved)
            }
            toSlot += 1
          }
        }
      }
      fromSlot += 1
    }
  }
}
