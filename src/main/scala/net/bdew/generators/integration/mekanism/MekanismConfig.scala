package net.bdew.generators.integration.mekanism

import net.bdew.lib.config.ConfigSection
import net.neoforged.neoforge.common.ModConfigSpec

class MekanismConfig(spec: ModConfigSpec.Builder) extends ConfigSection {
  val fePerJoule: () => Double = doubleVal(spec, "FEPerJoule",
    "FE required for one Joule of Mekanism energy (Mekanism default is 0.4 FE/J, i.e. 2.5 J/FE)", 0.4D, 0.0001D, 10000D)
}
