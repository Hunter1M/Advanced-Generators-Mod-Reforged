package net.bdew.lib.capabilities

import net.minecraft.core.Direction

class SidedCapHandler[T <: AnyRef](factory: Direction => T, allowNull: Boolean = true) {
  // Ordinal-indexed array plus a slot for the unsided (null) query.
  private val handlers: Array[T] = {
    val arr = new Array[AnyRef](7).asInstanceOf[Array[T]]
    for (side <- Direction.values())
      arr(side.ordinal()) = factory(side)
    if (allowNull)
      arr(6) = factory(null)
    arr
  }

  def get(side: Direction): T =
    handlers(if (side == null) 6 else side.ordinal())
  def invalidate(): Unit = {}
}
