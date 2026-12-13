package net.bdew.generators.sensor.data

import net.bdew.generators.controllers.CIPowerAccess
import net.bdew.generators.sensor.{CastSensor, Icons}
import net.bdew.lib.multiblock.interact.CIPowerOutput
import net.bdew.lib.sensors.GenericSensorParameter

object SensorPower extends CastSensor[CIPowerOutput] with Icons.Loader {
  override def iconName = "power"
  override def uid = "power"

  override val parameters = Vector(
    ParameterFill.empty,
    ParameterFill.nonEmpty,
    ParameterFill.gt5,
    ParameterFill.gt25,
    ParameterFill.gt50,
    ParameterFill.gt75,
    ParameterFill.gt95,
    ParameterFill.nonFull,
    ParameterFill.full
  )

  override def getResultTyped(param: GenericSensorParameter, te: CIPowerOutput): Boolean = param match {
    case x: ParameterFill =>
      // IEnergyStorage exposes Int; use the controller's double buffer when available so
      // machines carrying more than Int.MaxValue FE do not appear stuck at 100%.
      val (stored, capacity) = te match {
        case p: CIPowerAccess => (p.power.stored, p.power.capacity)
        case _ => (te.powerOutput.getEnergyStored.toDouble, te.powerOutput.getMaxEnergyStored.toDouble)
      }
      x.test(stored, capacity)
    case _ => false
  }
}
