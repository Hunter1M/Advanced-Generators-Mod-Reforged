package net.bdew.generators.integration.ic2c

sealed case class IC2Tier(number: Int, name: String) {
  val maxPowerLong: Long = 8L << (2 * number)
  val maxPower: Double = maxPowerLong.toDouble
}

object IC2Tier {
  val LV: IC2Tier = IC2Tier(1, "LV")
  val MV: IC2Tier = IC2Tier(2, "MV")
  val HV: IC2Tier = IC2Tier(3, "HV")
  val EV: IC2Tier = IC2Tier(4, "EV")
  val IV: IC2Tier = IC2Tier(5, "IV")
}
