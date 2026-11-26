package net.bdew.generators.controllers

import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

/**
 * Side-safe hook so common controller block entities never reference client sound classes.
 * Wired to GeneratorSoundManager in ClientHandler on the client distribution.
 */
object GeneratorSoundHook {
  var clientTick: (Level, BlockPos, Boolean) => Unit = (_, _, _) => ()
}
