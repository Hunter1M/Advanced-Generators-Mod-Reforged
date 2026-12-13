package net.bdew.generators.integration.jei

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.drawable.IDrawable
import mezz.jei.api.recipe.category.IRecipeCategory
import mezz.jei.api.recipe.{IFocusGroup, RecipeIngredientRole, RecipeType}
import mezz.jei.api.registration.IRecipeRegistration
import net.bdew.generators.Generators
import net.bdew.generators.recipes.UpgradeRecipe
import net.bdew.generators.registries.{Items, Recipes}
import net.bdew.lib.Text
import net.bdew.lib.recipes.RecipeReloadListener
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack

import java.util
import scala.jdk.CollectionConverters._

object UpgradeRecipeCategory extends IRecipeCategory[UpgradeRecipe] {
  override val getRecipeType: RecipeType[UpgradeRecipe] =
    RecipeType.create(Generators.ModId, "upgrade", classOf[UpgradeRecipe])

  private val ids = new util.IdentityHashMap[UpgradeRecipe, ResourceLocation]()
  private val background: IDrawable = JEIPlugin.guiHelper.createBlankDrawable(120, 62)

  override def getTitle: Component = Text.translate("advgenerators.recipe.upgrade")
  override def getBackground: IDrawable = background
  private lazy val categoryIcon: IDrawable =
    JEIPlugin.guiHelper.createDrawableItemStack(new ItemStack(Items.upgradeKit.get()))
  override def getIcon: IDrawable = categoryIcon
  override def getRegistryName(recipe: UpgradeRecipe): ResourceLocation =
    if (recipe == null) Generators.rl("jei/upgrade")
    else ids.getOrDefault(recipe, Generators.rl("jei/upgrade/" + System.identityHashCode(recipe)))

  override def setRecipe(builder: IRecipeLayoutBuilder, recipe: UpgradeRecipe, focuses: IFocusGroup): Unit = {
    builder.addSlot(RecipeIngredientRole.INPUT, 4, 22)
      .addItemStack(new ItemStack(recipe.from))
    builder.addSlot(RecipeIngredientRole.INPUT, 30, 22)
      .addItemStack(new ItemStack(recipe.item))
    builder.addSlot(RecipeIngredientRole.OUTPUT, 82, 22)
      .addItemStack(new ItemStack(recipe.to))
  }

  def initRecipes(registration: IRecipeRegistration): Unit = {
    val all = Option(RecipeReloadListener.clientRecipeManager)
      .map(mgr => Recipes.upgrade.from(mgr))
      .getOrElse(Nil)
    ids.clear()
    all.zipWithIndex.foreach { case (recipe, index) =>
      ids.put(recipe, Generators.rl(s"jei/upgrade/$index"))
    }
    registration.addRecipes(getRecipeType, all.asJava)
  }
}
