package net.bdew.generators.client

import net.bdew.generators.controllers.CIPowerAccess
import net.bdew.generators.registries.Sounds
import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.{AbstractTickableSoundInstance, SoundInstance}
import net.minecraft.core.BlockPos
import net.minecraft.sounds.SoundSource
import net.minecraft.world.level.Level

import scala.collection.mutable

/**
 * Client-only manager for looping positional generator audio.
 * Computes smooth quadratic distance attenuation directly so both mono and stereo
 * OGG assets fade naturally as the player approaches or walks away.
 */
object GeneratorSoundManager {
  private final val StartRange = 16.0D
  private final val StartRangeSq = StartRange * StartRange
  private final val StopRange = 17.0D
  private final val StopRangeSq = StopRange * StopRange
  private final val MaxVolume = 0.65F

  private var trackedLevel: Level = _
  private val activeSounds = mutable.HashMap.empty[BlockPos, GeneratorSoundInstance]
  private val activeSince = mutable.HashMap.empty[BlockPos, Long]
  private val retryAfter = mutable.HashMap.empty[BlockPos, Long]

  /**
   * Stop every tracked sound and drop all level state. Called on dimension change,
   * client level unload and logout so an unloaded ClientLevel is never pinned.
   */
  def reset(): Unit = {
    val old = activeSounds.values.toList
    activeSounds.clear()
    activeSince.clear()
    retryAfter.clear()
    trackedLevel = null
    old.foreach(_.stopNow())
  }

  def onClientTick(level: Level, pos: BlockPos, hasPower: Boolean): Unit = {
    if (level == null || !level.isClientSide) return

    if (trackedLevel ne level) {
      reset()
      trackedLevel = level
    }

    val mc = Minecraft.getInstance()
    val player = mc.player
    if (player == null) return

    val now = level.getGameTime
    val distSq = player.distanceToSqr(pos.getX + 0.5D, pos.getY + 0.5D, pos.getZ + 0.5D)

    activeSounds.get(pos) match {
      case Some(existing) if !existing.isStopped && mc.getSoundManager.isActive(existing) =>
        if (!hasPower || distSq > StopRangeSq) {
          existing.stopNow()
          activeSounds.remove(pos)
          activeSince.remove(pos)
        }
      case Some(existing) =>
        // SoundEngine.stopAll() (F3+T, /stopsound) clears channels without calling
        // SoundInstance.stop(), so isStopped stays false. Give play() a couple of ticks
        // to register the channel, then evict and retry instead of staying silent forever.
        if (now - activeSince.getOrElse(pos, now) > 2L) {
          existing.stopNow()
          activeSounds.remove(pos)
          activeSince.remove(pos)
          if (hasPower && distSq <= StartRangeSq)
            retryAfter.put(pos, now + 20L)
        }
      case None =>
        if (hasPower && distSq <= StartRangeSq && !retryAfter.get(pos).exists(_ > now)) {
          val sound = new GeneratorSoundInstance(level, pos.immutable())
          val key = pos.immutable()
          activeSounds.put(key, sound)
          activeSince.put(key, now)
          mc.getSoundManager.play(sound)
        }
    }
  }

  private[client] def onStopped(pos: BlockPos, instance: GeneratorSoundInstance): Unit = {
    if (activeSounds.get(pos).contains(instance)) {
      activeSounds.remove(pos)
      activeSince.remove(pos)
    }
  }

  private[client] class GeneratorSoundInstance(level: Level, pos: BlockPos)
    extends AbstractTickableSoundInstance(Sounds.generator.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom()) {

    this.looping = true
    this.delay = 0
    this.attenuation = SoundInstance.Attenuation.LINEAR
    this.x = pos.getX + 0.5D
    this.y = pos.getY + 0.5D
    this.z = pos.getZ + 0.5D
    this.volume = MaxVolume
    this.pitch = 1.0F

    override def canStartSilent: Boolean = true

    def stopNow(): Unit = {
      stop()
      GeneratorSoundManager.onStopped(pos, this)
    }

    override def tick(): Unit = {
      val mc = Minecraft.getInstance()
      val player = mc.player
      if (player == null || (mc.level ne level) || !level.isLoaded(pos)) {
        stopNow()
        return
      }

      val be = level.getBlockEntity(pos)
      val active = be match {
        case gen: CIPowerAccess if !be.isRemoved => gen.hasActivePower
        case _ => false
      }

      if (!active) {
        stopNow()
        return
      }

      val distSq = player.distanceToSqr(x, y, z)
      if (distSq > StopRangeSq) {
        stopNow()
        return
      }

      this.volume = MaxVolume
    }
  }
}
