package net.bdew.lib.power

import net.bdew.lib.Misc
import net.bdew.lib.config.PowerConfig
import net.bdew.lib.data.base.{DataSlot, DataSlotContainer, UpdateKind}
import net.minecraft.nbt.{CompoundTag, Tag}

case class DataSlotPower(name: String, parent: DataSlotContainer) extends DataSlot {
  updateKind = Set(UpdateKind.GUI, UpdateKind.SAVE)

  var stored = 0D
  var capacity = 0D
  var maxReceive = 0D

  def inject(v: Double, simulate: Boolean): Double = {
    if (v <= 0D || !v.isFinite) return 0D
    val space = Math.max(0D, capacity - stored)
    val canAdd = Misc.clamp(v, 0D, Misc.min(space, Math.max(0D, maxReceive)))
    if ((canAdd > 0D) && !simulate) {
      stored += canAdd
      parent.dataSlotChanged(this)
    }
    canAdd
  }

  def extract(v: Double, simulate: Boolean): Double = {
    if (v <= 0D || !v.isFinite) return 0D
    val available = Math.max(0D, stored)
    val canExtract = Misc.clamp(v, 0D, available)
    if ((canExtract > 0D) && !simulate) {
      stored -= canExtract
      if (stored < 1e-6D) stored = 0D
      parent.dataSlotChanged(this)
    }
    canExtract
  }

  def configure(cfg: PowerConfig): Unit = {
    configure(cfg.capacity().toDouble, cfg.maxReceive().toDouble)
  }

  def configure(capacity: Double, maxReceive: Double): Unit = {
    this.capacity = Math.max(0D, capacity)
    this.maxReceive = Math.max(0D, maxReceive)
    if (this.stored > this.capacity) this.stored = this.capacity
    parent.dataSlotChanged(this)
  }

  def save(t: CompoundTag, kind: UpdateKind.Value): Unit = {
    val tag = new CompoundTag()
    tag.putDouble("stored", stored)
    if (kind == UpdateKind.GUI)
      tag.putDouble("capacity", capacity)
    t.put(name, tag)
  }

  def load(t: CompoundTag, kind: UpdateKind.Value): Unit = {
    if (t.contains(name, Tag.TAG_COMPOUND)) {
      val tag = t.getCompound(name)
      // CompoundTag.getDouble reads both legacy FloatTag (1.7.0.x saves) and DoubleTag
      val loadedStored = tag.getDouble("stored")
      stored = if (loadedStored.isFinite && loadedStored >= 0D) loadedStored else 0D
      if (kind == UpdateKind.GUI && tag.contains("capacity")) {
        val loadedCap = tag.getDouble("capacity")
        capacity = if (loadedCap.isFinite && loadedCap >= 0D) loadedCap else 0D
      }
    }
  }
}


