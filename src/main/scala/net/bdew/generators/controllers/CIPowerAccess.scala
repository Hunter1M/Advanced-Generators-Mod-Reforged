package net.bdew.generators.controllers

import net.bdew.lib.power.DataSlotPower

trait CIPowerAccess {
  def power: DataSlotPower
  def hasActivePower: Boolean = power.stored > 0D
}
