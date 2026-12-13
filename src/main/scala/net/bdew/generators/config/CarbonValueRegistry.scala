package net.bdew.generators.config

import net.bdew.generators.recipes.CarbonSourceRecipe
import net.bdew.generators.registries.Recipes
import net.bdew.lib.recipes.RecipeReloadListener
import net.minecraft.core.RegistryAccess
import net.minecraft.world.item.{Item, ItemStack}
import net.minecraft.world.item.crafting.RecipeManager

import java.util.concurrent.ConcurrentHashMap

object CarbonValueRegistry {
  @volatile var recipes: List[CarbonSourceRecipe] = List.empty
  private val valueCache = new ConcurrentHashMap[Item, Option[Float]]()

  def refreshRecipes(manager: RecipeManager, ra: RegistryAccess): Unit = this.synchronized {
    recipes = Recipes.carbonSource.from(manager).toList
    valueCache.clear()
  }

  def init(): Unit = {
    RecipeReloadListener.onServerRecipeUpdate.listen(refreshRecipes)
    RecipeReloadListener.onClientRecipeUpdate.listen(refreshRecipes)
  }

  def getValueOpt(stack: ItemStack): Option[Float] = {
    if (stack == null || stack.isEmpty) return None
    if (!stack.isComponentsPatchEmpty) return recipes.find(_.ingredient.test(stack)).map(_.carbonValue)
    val item = stack.getItem
    var cached = valueCache.get(item)
    if (cached == null) {
      cached = recipes.find(_.ingredient.test(stack)).map(_.carbonValue)
      valueCache.put(item, cached)
    }
    cached
  }

  def isValid(stack: ItemStack): Boolean = {
    if (stack == null || stack.isEmpty) return false
    getValueOpt(stack).isDefined
  }
}
