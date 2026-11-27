package net.bdew.lib.multiblock.data

import net.bdew.lib.data.base.{DataSlot, DataSlotContainer, UpdateKind}
import net.minecraft.core.BlockPos
import net.minecraft.nbt.{CompoundTag, ListTag, Tag}
import net.minecraft.resources.ResourceLocation

import scala.collection.mutable

/**
 * Persists known block registry IDs for multiblock module positions so
 * unloaded chunks retain capacities, module counts, and bridge topology
 * without force-loading chunks. Fully optional on load for legacy saves.
 */
class DataSlotModuleKinds(val name: String, val parent: DataSlotContainer) extends DataSlot {
  val map: mutable.Map[BlockPos, ResourceLocation] = mutable.Map.empty

  def get(pos: BlockPos): Option[ResourceLocation] = map.get(pos)
  def contains(pos: BlockPos): Boolean = map.contains(pos)

  def put(pos: BlockPos, id: ResourceLocation): Unit = {
    if (!map.get(pos).contains(id)) {
      map.put(pos, id)
      parent.dataSlotChanged(this)
    }
  }

  def remove(pos: BlockPos): Unit = {
    if (map.remove(pos).isDefined) {
      parent.dataSlotChanged(this)
    }
  }

  def retainAll(valid: Iterable[BlockPos]): Unit = {
    val validSet = valid.toSet
    val toRemove = map.keys.filterNot(validSet.contains).toList
    if (toRemove.nonEmpty) {
      toRemove.foreach(map.remove)
      parent.dataSlotChanged(this)
    }
  }

  def clear(): Unit = {
    if (map.nonEmpty) {
      map.clear()
      parent.dataSlotChanged(this)
    }
  }

  override def save(t: CompoundTag, kind: UpdateKind.Value): Unit = {
    val list = new ListTag()
    for ((pos, id) <- map) {
      val entry = new CompoundTag()
      entry.putInt("x", pos.getX)
      entry.putInt("y", pos.getY)
      entry.putInt("z", pos.getZ)
      entry.putString("id", id.toString)
      list.add(entry)
    }
    t.put(name, list)
  }

  override def load(t: CompoundTag, kind: UpdateKind.Value): Unit = {
    map.clear()
    if (t.contains(name, Tag.TAG_LIST)) {
      val list = t.getList(name, Tag.TAG_COMPOUND)
      for (i <- 0 until list.size()) {
        val entry = list.getCompound(i)
        val id = ResourceLocation.tryParse(entry.getString("id"))
        if (id != null) {
          map.put(new BlockPos(entry.getInt("x"), entry.getInt("y"), entry.getInt("z")), id)
        }
      }
    }
  }
}
