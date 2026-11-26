package net.bdew.generators.integration.create

import net.bdew.lib.config.ConfigSection
import net.neoforged.neoforge.common.ModConfigSpec

class ConfigKineticConverter(
  spec: ModConfigSpec.Builder,
  defaultFePerTick: Int,
  defaultSpeed: Int,
  defaultStressCapacity: Int,
  defaultBuffer: Int
) extends ConfigSection {
  val fePerTick: () => Int = intVal(spec, "FEPerTick",
    "FE consumed per tick while providing rotation", defaultFePerTick, 1, 1000000)
  val speed: () => Int = intVal(spec, "SpeedRPM",
    "Generated rotation speed in RPM", defaultSpeed, 1, 256)
  val stressCapacity: () => Int = intVal(spec, "StressCapacity",
    "Total stress capacity (SU) provided while powered", defaultStressCapacity, 1, 10000000)
  val buffer: () => Int = intVal(spec, "Buffer",
    "Internal FE buffer", defaultBuffer, 1, 100000000)
}

class CreateConfig(spec: ModConfigSpec.Builder) extends ConfigSection {
  val tier1: ConfigKineticConverter = ConfigSection(spec, "Tier1", "Basic Kinetic Converter",
    new ConfigKineticConverter(spec, 100, 256, 4096, 16000))
  val tier2: ConfigKineticConverter = ConfigSection(spec, "Tier2", "Enhanced Kinetic Converter",
    new ConfigKineticConverter(spec, 400, 256, 16384, 64000))
  val tier3: ConfigKineticConverter = ConfigSection(spec, "Tier3", "Advanced Kinetic Converter",
    new ConfigKineticConverter(spec, 1600, 256, 65536, 256000))
  val tier4: ConfigKineticConverter = ConfigSection(spec, "Tier4", "Reinforced Kinetic Converter",
    new ConfigKineticConverter(spec, 6400, 256, 262144, 1000000))
}
