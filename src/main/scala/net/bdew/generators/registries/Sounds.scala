package net.bdew.generators.registries

import net.bdew.generators.Generators
import net.bdew.lib.managers.RegistryManager
import net.bdew.lib.registries.RegistryObject
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.sounds.SoundEvent

object Sounds extends RegistryManager(BuiltInRegistries.SOUND_EVENT) {
  val generator: RegistryObject[SoundEvent] =
    register("generator", () => SoundEvent.createVariableRangeEvent(Generators.rl("generator")))
}
