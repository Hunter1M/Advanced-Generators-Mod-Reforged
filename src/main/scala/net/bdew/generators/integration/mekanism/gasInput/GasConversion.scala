package net.bdew.generators.integration.mekanism.gasInput

import mekanism.api.chemical.{Chemical, ChemicalStack}
import mekanism.api.recipes.RotaryRecipe
import net.bdew.lib.recipes.RecipeReloadListener
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.level.Level
import net.minecraft.world.level.material.Fluid
import net.neoforged.neoforge.fluids.FluidStack

import java.util.concurrent.ConcurrentHashMap
import scala.jdk.CollectionConverters._

/**
 * Caches Mekanism Rotary Condensentrator recipe lookups (chemical <-> fluid)
 * per RecipeManager so pipe ticks do not re-stream every rotary recipe.
 */
object GasConversion {
  @volatile private var cachedManager: RecipeManager = _
  @volatile private var cachedRecipes: Vector[RotaryRecipe] = Vector.empty
  private val chemToRecipe = new ConcurrentHashMap[Chemical, Option[RotaryRecipe]]()
  private val fluidToRecipe = new ConcurrentHashMap[Fluid, Option[RotaryRecipe]]()

  RecipeReloadListener.onServerRecipeUpdate.listen((_, _) => invalidate())
  RecipeReloadListener.onClientRecipeUpdate.listen((_, _) => invalidate())

  def invalidate(): Unit = {
    cachedManager = null
    cachedRecipes = Vector.empty
    chemToRecipe.clear()
    fluidToRecipe.clear()
  }

  private def ensureRecipes(level: Level): Vector[RotaryRecipe] = {
    if (level == null) return Vector.empty
    val manager = level.getRecipeManager
    if (manager ne cachedManager) {
      val list = manager.getRecipes.asScala.map(_.value()).collect { case r: RotaryRecipe => r }.toVector
      chemToRecipe.clear()
      fluidToRecipe.clear()
      cachedRecipes = list
      cachedManager = manager
    }
    cachedRecipes
  }

  def chemicalToFluid(level: Level, stack: ChemicalStack): FluidStack = {
    if (level == null || stack == null || stack.isEmpty) return FluidStack.EMPTY
    val recipes = ensureRecipes(level)
    val chem = stack.getChemical
    val recipeOpt = chemToRecipe.computeIfAbsent(chem, _ =>
      recipes.find(r => r.hasChemicalToFluid && r.test(stack))
    )
    recipeOpt match {
      case Some(recipe) =>
        val out = recipe.getFluidOutput(stack)
        if (out.isEmpty) FluidStack.EMPTY
        else {
          val copy = out.copy()
          copy.setAmount(Math.min(Int.MaxValue.toLong, stack.getAmount).toInt)
          copy
        }
      case None => FluidStack.EMPTY
    }
  }

  def fluidToChemical(level: Level, stack: FluidStack): ChemicalStack = {
    if (level == null || stack == null || stack.isEmpty) return ChemicalStack.EMPTY
    val recipes = ensureRecipes(level)
    val fluid = stack.getFluid
    val recipeOpt = fluidToRecipe.computeIfAbsent(fluid, _ =>
      recipes.find(r => r.hasFluidToChemical && r.test(stack))
    )
    recipeOpt match {
      case Some(recipe) =>
        val out = recipe.getChemicalOutput(stack)
        if (out.isEmpty) ChemicalStack.EMPTY
        else out.copyWithAmount(stack.getAmount.toLong)
      case None => ChemicalStack.EMPTY
    }
  }
}
