package net.bdew.generators.config

import net.bdew.generators.recipes.ExchangerRecipe
import net.bdew.generators.registries.Recipes
import net.bdew.lib.recipes.RecipeReloadListener
import net.bdew.lib.resource.{Resource, ResourceKind}
import net.minecraft.core.RegistryAccess
import net.minecraft.world.item.crafting.RecipeManager

import java.util.concurrent.ConcurrentHashMap

object ExchangerRecipeRegistry {
  @volatile var coolers: List[ExchangerRecipe] = List.empty
  @volatile var heaters: List[ExchangerRecipe] = List.empty
  private val coolerCache = new ConcurrentHashMap[ResourceKind, Option[ExchangerRecipe]]()
  private val heaterCache = new ConcurrentHashMap[ResourceKind, Option[ExchangerRecipe]]()

  def refreshRecipes(manager: RecipeManager, ra: RegistryAccess): Unit = this.synchronized {
    coolers = Recipes.exchangerHeating.from(manager).toList
    heaters = Recipes.exchangerCooling.from(manager).toList
    coolerCache.clear()
    heaterCache.clear()
  }

  def init(): Unit = {
    RecipeReloadListener.onServerRecipeUpdate.listen(refreshRecipes)
    RecipeReloadListener.onClientRecipeUpdate.listen(refreshRecipes)
  }

  def findHeater(res: Resource): Option[ExchangerRecipe] =
    heaterCache.computeIfAbsent(res.kind, _ => heaters.find(_.input.matches(res)))

  def findCooler(res: Resource): Option[ExchangerRecipe] =
    coolerCache.computeIfAbsent(res.kind, _ => coolers.find(_.input.matches(res)))

  def isValidHeater(res: Resource): Boolean =
    findHeater(res).isDefined

  def isValidCooler(res: Resource): Boolean =
    findCooler(res).isDefined
}
