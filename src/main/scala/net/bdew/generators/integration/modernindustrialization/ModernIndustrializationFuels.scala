package net.bdew.generators.integration.modernindustrialization

import aztech.modern_industrialization.api.datamaps.FluidFuel
import net.minecraft.world.level.material.Fluid

/**
 * Isolated Modern Industrialization fuel datamap lookup.
 * Only loaded when "modern_industrialization" is installed.
 */
object ModernIndustrializationFuels {
  def fePerMb(fluid: Fluid, fePerEu: Double): Float = {
    if (fluid == null || fePerEu <= 0D) return 0F
    val eu = FluidFuel.getEu(fluid)
    if (eu > 0) (eu.toDouble * fePerEu).toFloat else 0F
  }
}
