package net.bdew.generators.modules.turbine

import net.bdew.lib.config.ConfigSection
import net.neoforged.neoforge.common.ModConfigSpec

class ConfigTurbine(spec: ModConfigSpec.Builder, maxFEPerTickDefault: Int, inertiaDefault: Double) extends ConfigSection {
  val maxFEPerTick: () => Int = getter(spec.comment("Maximum FE generated per tick")
    .defineInRange("MaxFEPerTick", maxFEPerTickDefault, 1, Int.MaxValue), Int.unbox)
  val inertia: () => Double = getter(spec.comment("Turbine inertia multiplier")
    .defineInRange("Inertia", inertiaDefault, 0D, 100D), Double.unbox)
}
