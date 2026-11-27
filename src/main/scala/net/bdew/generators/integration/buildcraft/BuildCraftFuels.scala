package net.bdew.generators.integration.buildcraft

import buildcraft.api.v2.{BuildCraftApi, BuildCraftServices}
import buildcraft.api.v2.fluid.FluidVariant
import buildcraft.lib.fluid.FuelApiBridge
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.level.material.Fluid

/**
 * Isolated BuildCraft Community Edition runtime fuel registry lookup.
 * Only loaded when "buildcraftlib" is installed.
 */
object BuildCraftFuels {
  def fePerMb(fluid: Fluid): Float = {
    if (fluid == null) return 0F
    val id = BuiltInRegistries.FLUID.getKey(fluid)
    if (id == null) return 0F
    val found = BuildCraftApi.service(BuildCraftServices.ENERGY_FLUIDS).findFuel(FluidVariant.of(id), FuelApiBridge.MATCH_CONTEXT)
    if (found.isEmpty) return 0F
    val profile = found.get().profile()
    val microMjPerBucket = profile.powerPerTickMicroMj().toDouble * profile.burnTicksPerBucket().toDouble
    val microMjPerFe = BuildCraftApi.service(BuildCraftServices.ENERGY).conversion().microMjPerFe()
    if (microMjPerFe <= 0L) 0F
    else (microMjPerBucket / 1000.0D / microMjPerFe.toDouble).toFloat
  }
}
