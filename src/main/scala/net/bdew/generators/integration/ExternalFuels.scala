package net.bdew.generators.integration

import net.bdew.generators.config.Config
import net.bdew.generators.integration.buildcraft.BuildCraftFuels
import net.bdew.generators.integration.modernindustrialization.ModernIndustrializationFuels
import net.minecraft.world.level.material.{Fluid, Fluids}
import net.neoforged.fml.ModList
import org.apache.logging.log4j.{LogManager, Logger}

import java.util.concurrent.ConcurrentHashMap

/**
 * Dynamically discovers liquid turbine fuels registered by optional tech mods
 * (Modern Industrialization, BuildCraft Community Edition) with per-fluid caching.
 */
object ExternalFuels {
  private val log: Logger = LogManager.getLogger
  private val cache = new ConcurrentHashMap[Fluid, java.lang.Float]()

  @volatile private var miFailed = false
  @volatile private var bcFailed = false

  def clearCache(): Unit = {
    cache.clear()
    // A transient config/datamap load failure must not disable MI/BC fuel lookup
    // for the rest of the process. Re-arm on every recipe/config reload.
    miFailed = false
    bcFailed = false
  }

  def fePerMb(fluid: Fluid): Float = {
    if (fluid == null || fluid == Fluids.EMPTY) return 0F
    val cached = cache.get(fluid)
    if (cached != null) return cached.floatValue()

    val computed = computeFePerMb(fluid)
    cache.put(fluid, java.lang.Float.valueOf(computed))
    computed
  }

  private def computeFePerMb(fluid: Fluid): Float = {
    var result = 0F

    if (!miFailed && ModList.get().isLoaded("modern_industrialization")) {
      try {
        val ratio = Config.Integration.IC2.ratio()
        val fePerEu = if (ratio > 0D) 1.0D / ratio else 4.0D
        result = ModernIndustrializationFuels.fePerMb(fluid, fePerEu)
      } catch {
        case err: Throwable =>
          miFailed = true
          log.warn("Failed to query Modern Industrialization fuel datamap, disabling dynamic MI fuel lookup", err)
      }
    }

    if (result <= 0F && !bcFailed && ModList.get().isLoaded("buildcraftlib")) {
      try {
        result = BuildCraftFuels.fePerMb(fluid)
      } catch {
        case err: Throwable =>
          bcFailed = true
          log.warn("Failed to query BuildCraft fuel service, disabling dynamic BuildCraft fuel lookup", err)
      }
    }

    if (result.isFinite && result > 0F) result else 0F
  }
}
