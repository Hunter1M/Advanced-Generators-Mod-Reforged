package net.bdew.generators.integration.mekanism.gasInput

import mekanism.api.chemical.{Chemical, ChemicalStack}
import mekanism.api.recipes.{MekanismRecipeTypes, RotaryRecipe}
import net.bdew.lib.recipes.RecipeReloadListener
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.level.Level
import net.minecraft.world.level.material.Fluid
import net.neoforged.neoforge.fluids.FluidStack

import java.util.concurrent.ConcurrentHashMap
import scala.jdk.CollectionConverters._

/**
 * Caches Mekanism Rotary Condensentrator recipe lookups (chemical <-> fluid).
 * Client and server have distinct RecipeManagers on an integrated server, so each
 * side gets its own snapshot/cache instead of invalidating each other every tick.
 */
object GasConversion {
  private final class Cache {
    @volatile var manager: RecipeManager = _
    @volatile var recipes: Vector[RotaryRecipe] = Vector.empty
    val chemToRecipe = new ConcurrentHashMap[Chemical, Option[RotaryRecipe]]()
    val fluidToRecipe = new ConcurrentHashMap[Fluid, Option[RotaryRecipe]]()

    def invalidate(): Unit = {
      manager = null
      recipes = Vector.empty
      chemToRecipe.clear()
      fluidToRecipe.clear()
    }
  }

  private val serverCache = new Cache
  private val clientCache = new Cache

  RecipeReloadListener.onServerRecipeUpdate.listen((_, _) => invalidate())
  RecipeReloadListener.onClientRecipeUpdate.listen((_, _) => invalidate())

  def invalidate(): Unit = {
    serverCache.invalidate()
    clientCache.invalidate()
  }

  private def cacheFor(level: Level): Cache = if (level.isClientSide) clientCache else serverCache

  private def ensureRecipes(level: Level): Cache = {
    val cache = cacheFor(level)
    val manager = level.getRecipeManager
    if (cache.manager ne manager) cache.synchronized {
      if (cache.manager ne manager) {
        val list = manager.getAllRecipesFor(MekanismRecipeTypes.TYPE_ROTARY.get())
          .asScala.map(_.value()).toVector
        cache.chemToRecipe.clear()
        cache.fluidToRecipe.clear()
        cache.recipes = list
        cache.manager = manager
      }
    }
    cache
  }

  def chemicalToFluid(level: Level, stack: ChemicalStack): FluidStack = {
    if (level == null || stack == null || stack.isEmpty) return FluidStack.EMPTY
    val cache = ensureRecipes(level)
    val chem = stack.getChemical
    val recipeOpt = cache.chemToRecipe.computeIfAbsent(chem, _ =>
      cache.recipes.find(r => r.hasChemicalToFluid && r.getChemicalInput.testType(stack))
    )
    recipeOpt match {
      case Some(recipe) =>
        val needed = recipe.getChemicalInput.getNeededAmount(stack)
        val out = recipe.getFluidOutput(stack)
        if (out.isEmpty || needed <= 0L) FluidStack.EMPTY
        else {
          val amount = Math.max(1L, Math.min(Int.MaxValue.toLong,
            stack.getAmount.toLong * out.getAmount.toLong / needed))
          out.copyWithAmount(amount.toInt)
        }
      case None => FluidStack.EMPTY
    }
  }

  def fluidToChemical(level: Level, stack: FluidStack): ChemicalStack = {
    if (level == null || stack == null || stack.isEmpty) return ChemicalStack.EMPTY
    val cache = ensureRecipes(level)
    val fluid = stack.getFluid
    val recipeOpt = cache.fluidToRecipe.computeIfAbsent(fluid, _ =>
      cache.recipes.find(r => r.hasFluidToChemical && r.getFluidInput.testType(stack))
    )
    recipeOpt match {
      case Some(recipe) =>
        val needed = recipe.getFluidInput.getNeededAmount(stack)
        val out = recipe.getChemicalOutput(stack)
        if (out.isEmpty || needed <= 0L) ChemicalStack.EMPTY
        else {
          val amount = Math.max(1L, stack.getAmount.toLong * out.getAmount / needed)
          out.copyWithAmount(amount)
        }
      case None => ChemicalStack.EMPTY
    }
  }
}
