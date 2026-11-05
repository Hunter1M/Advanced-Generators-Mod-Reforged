package net.bdew.lib.misc

object RSMode extends Enumeration {
  val ALWAYS: RSMode.Value = Value(0, "ALWAYS")
  val RS_ON: RSMode.Value = Value(1, "RS_ON")
  val RS_OFF: RSMode.Value = Value(2, "RS_OFF")
  val NEVER: RSMode.Value = Value(3, "NEVER")

  /** Tolerate missing or unknown values from older/corrupt data. */
  def fromId(id: Int): Value = values.find(_.id == id).getOrElse(ALWAYS)
}
