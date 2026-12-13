package net.bdew.generators.integration.jei

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.drawable.IDrawable
import mezz.jei.api.gui.ingredient.IRecipeSlotsView
import mezz.jei.api.neoforge.NeoForgeTypes
import mezz.jei.api.recipe.category.IRecipeCategory
import mezz.jei.api.recipe.{IFocusGroup, RecipeIngredientRole, RecipeType}
import mezz.jei.api.registration.IRecipeRegistration
import net.bdew.generators.Generators
import net.bdew.generators.config.Config
import net.bdew.generators.registries.{Fluids, Machines}
import net.bdew.lib.Text
import net.bdew.lib.misc.Taggable
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.material.Fluid
import net.neoforged.neoforge.fluids.FluidStack

import java.util
import scala.jdk.CollectionConverters._

case class TurbineSteamRecipe(fePerBucket: Double)

object TurbineSteamRecipeCategory extends IRecipeCategory[TurbineSteamRecipe] {
  override val getRecipeType: RecipeType[TurbineSteamRecipe] =
    RecipeType.create(Generators.ModId, "turbine_steam", classOf[TurbineSteamRecipe])

  private val background: IDrawable = JEIPlugin.guiHelper.createBlankDrawable(120, 62)

  override def getTitle: Component = Text.translate("advgenerators.recipe.turbine_steam")
  override def getBackground: IDrawable = background
  private lazy val categoryIcon: IDrawable =
    JEIPlugin.guiHelper.createDrawableItemStack(new ItemStack(Machines.controllerSteamTurbine.item.get()))
  override def getIcon: IDrawable = categoryIcon
  override def getRegistryName(recipe: TurbineSteamRecipe): ResourceLocation = Generators.rl("jei/turbine_steam")

  override def setRecipe(builder: IRecipeLayoutBuilder, recipe: TurbineSteamRecipe, focuses: IFocusGroup): Unit = {
    val fluids = Taggable[Fluid].resolve(Fluids.steamTag).toList.map(f => new FluidStack(f, 1000))
    if (fluids.nonEmpty) {
      builder.addSlot(RecipeIngredientRole.INPUT, 4, 4)
        .addIngredients(NeoForgeTypes.FLUID_STACK, fluids.asJava)
        .setFluidRenderer(1000, false, 18, 54)
    }
  }

  override def draw(recipe: TurbineSteamRecipe, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics, mouseX: Double, mouseY: Double): Unit = {
    guiGraphics.drawString(net.bdew.lib.Client.fontRenderer, Text.energy(recipe.fePerBucket), 30, 24, 0x404040, false)
  }

  override def getTooltipStrings(recipe: TurbineSteamRecipe, recipeSlotsView: IRecipeSlotsView, mouseX: Double, mouseY: Double): util.List[Component] =
    util.Collections.emptyList()

  def initRecipes(registration: IRecipeRegistration): Unit = {
    if (Taggable[Fluid].resolve(Fluids.steamTag).nonEmpty)
      registration.addRecipes(getRecipeType,
        util.Collections.singletonList(TurbineSteamRecipe(Config.SteamTurbine.steamEnergyDensity() * 1000)))
  }
}
