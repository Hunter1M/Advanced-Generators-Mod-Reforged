package net.bdew.lib.capabilities.helpers.fluid

import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.capability.IFluidHandler

/**
 * Composes multiple fluid handlers into one.
 */
abstract class FluidMultiHandler() extends IFluidHandler {
  def handlers: List[IFluidHandler]
  def mapTanks: List[(IFluidHandler, Int)]

  override def getTanks: Int = handlers.map(_.getTanks).sum

  private def run[T](slot: Int, f: (IFluidHandler, Int) => T): Option[T] =
    mapTanks.lift(slot).map(x => f.tupled(x))

  override def getFluidInTank(tank: Int): FluidStack =
    run(tank, _.getFluidInTank(_)).getOrElse(FluidStack.EMPTY)

  override def getTankCapacity(tank: Int): Int =
    run(tank, _.getTankCapacity(_)).getOrElse(0)

  override def isFluidValid(tank: Int, stack: FluidStack): Boolean =
    run(tank, _.isFluidValid(_, stack)).getOrElse(false)

  override def fill(original: FluidStack, action: IFluidHandler.FluidAction): Int = {
    if (original.isEmpty) return 0
    val resource = original.copy()
    val starting = resource.getAmount
    for (tank <- handlers) {
      val filled = tank.fill(resource.copy(), action)
      resource.shrink(filled)
      if (resource.isEmpty)
        return starting
    }
    starting - resource.getAmount
  }

  override def drain(resource: FluidStack, action: IFluidHandler.FluidAction): FluidStack = {
    if (resource.isEmpty) return FluidStack.EMPTY
    var remaining = resource.getAmount
    var result: FluidStack = FluidStack.EMPTY
    for (tank <- handlers if remaining > 0) {
      val drained = tank.drain(resource.copyWithAmount(remaining), action)
      if (!drained.isEmpty) {
        if (result.isEmpty) result = drained.copy()
        else result.grow(drained.getAmount)
        remaining -= drained.getAmount
      }
    }
    result
  }

  override def drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack = {
    if (maxDrain <= 0) return FluidStack.EMPTY
    var remaining = maxDrain
    var result: FluidStack = FluidStack.EMPTY
    for (tank <- handlers if remaining > 0) {
      val simulated = tank.drain(remaining, IFluidHandler.FluidAction.SIMULATE)
      if (!simulated.isEmpty && (result.isEmpty || result.getFluid == simulated.getFluid)) {
        val drained = tank.drain(remaining, action)
        if (!drained.isEmpty) {
          if (result.isEmpty) result = drained.copy()
          else result.grow(drained.getAmount)
          remaining -= drained.getAmount
        }
      }
    }
    result
  }
}

class FluidMultiHandlerStatic(val handlers: List[IFluidHandler]) extends FluidMultiHandler {
  override val mapTanks: List[(IFluidHandler, Int)] = handlers.flatMap(x => (0 until x.getTanks).map(t => (x, t)))
}

class FluidMultiHandlerDynamic(getHandlers: () => List[IFluidHandler]) extends FluidMultiHandler {
  override def handlers: List[IFluidHandler] = getHandlers()
  override def mapTanks: List[(IFluidHandler, Int)] = getHandlers().flatMap(x => (0 until x.getTanks).map(t => (x, t)))
}


object FluidMultiHandler {
  def wrap(handlers: List[IFluidHandler]): IFluidHandler = {
    if (handlers.length == 1)
      handlers.head
    else
      new FluidMultiHandlerStatic(handlers)
  }

  def wrap(handlers: IFluidHandler*): IFluidHandler = {
    if (handlers.length == 1)
      handlers.head
    else
      new FluidMultiHandlerStatic(handlers.toList)
  }

  def dynamic(getHandlers: () => List[IFluidHandler]): IFluidHandler = {
    new FluidMultiHandlerDynamic(getHandlers)
  }
}