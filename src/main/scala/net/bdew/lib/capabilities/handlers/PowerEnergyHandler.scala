package net.bdew.lib.capabilities.handlers

import net.bdew.lib.power.DataSlotPower
import net.neoforged.neoforge.energy.IEnergyStorage

class PowerEnergyHandler(power: DataSlotPower, receive: Boolean, extract: Boolean) extends IEnergyStorage {
  override def getEnergyStored: Int = Math.min(Int.MaxValue.toDouble, Math.max(0D, power.stored.floor)).toInt
  override def getMaxEnergyStored: Int = Math.min(Int.MaxValue.toDouble, Math.max(0D, power.capacity.floor)).toInt

  override def canReceive: Boolean = receive
  override def receiveEnergy(maxReceive: Int, simulate: Boolean): Int = {
    if (receive && maxReceive > 0)
      power.inject(maxReceive.toDouble, simulate).floor.toInt
    else
      0
  }

  override def canExtract: Boolean = extract
  override def extractEnergy(maxExtract: Int, simulate: Boolean): Int =
    if (extract && maxExtract > 0) {
      val wholeAvailable = Math.min(maxExtract.toDouble, Math.max(0D, power.stored.floor))
      if (wholeAvailable > 0D)
        power.extract(wholeAvailable, simulate).floor.toInt
      else
        0
    } else
      0
}

object PowerEnergyHandler {
  def create(power: DataSlotPower, receive: Boolean, extract: Boolean): IEnergyStorage = {
    new PowerEnergyHandler(power, receive, extract)
  }
}
