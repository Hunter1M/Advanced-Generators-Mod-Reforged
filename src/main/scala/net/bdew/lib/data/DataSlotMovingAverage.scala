package net.bdew.lib.data

import net.bdew.lib.data.base.{DataSlot, DataSlotContainer, UpdateKind}
import net.minecraft.nbt.CompoundTag

import java.io.{ByteArrayInputStream, ByteArrayOutputStream, DataInputStream, DataOutputStream}
import scala.collection.mutable

case class DataSlotMovingAverage(name: String, parent: DataSlotContainer, size: Int) extends DataSlot {
  val values: mutable.Queue[Double] = mutable.Queue.empty[Double]
  private var runningSum = 0D
  var average: Double = 0

  setUpdate(UpdateKind.GUI, UpdateKind.SAVE)

  def reset(): Unit = {
    values.clear()
    runningSum = 0D
    average = 0
  }

  def update(v: Double): Unit = {
    if (size > 0 && values.length >= size)
      runningSum -= values.dequeue()
    values += v
    runningSum += v
    average = if (values.nonEmpty) runningSum / values.length else 0D
    parent.dataSlotChanged(this)
  }

  override def save(t: CompoundTag, kind: UpdateKind.Value): Unit = {
    if (kind == UpdateKind.GUI) {
      t.putDouble(name, average)
    } else {
      val b = new ByteArrayOutputStream()
      val o = new DataOutputStream(b)
      o.writeByte(values.size)
      values.foreach(o.writeDouble)
      t.putByteArray(name, b.toByteArray)
      o.close()
    }
  }

  override def load(t: CompoundTag, kind: UpdateKind.Value): Unit = {
    if (kind == UpdateKind.GUI) {
      average = t.getDouble(name)
    } else {
      values.clear()
      if (t.contains(name)) {
        val bytes = t.getByteArray(name)
        if (bytes.nonEmpty) {
          val i = new DataInputStream(new ByteArrayInputStream(bytes))
          try {
            val len = i.readByte() & 0xFF
            val available = (bytes.length - 1) / 8
            val count = Math.min(Math.min(len, size), available)
            values ++= (for (_ <- 0 until count) yield i.readDouble())
          } finally {
            i.close()
          }
        }
      }
      runningSum = values.sum
      average = if (values.nonEmpty) runningSum / values.length else 0D
    }
  }
}
