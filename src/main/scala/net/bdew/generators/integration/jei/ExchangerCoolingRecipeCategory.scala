package net.bdew.generators.integration.jei

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.drawable.IDrawable
import mezz.jei.api.gui.ingredient.IRecipeSlotsView
import mezz.jei.api.recipe.category.IRecipeCategory
import mezz.jei.api.recipe.{IFocusGroup, RecipeType}
import mezz.jei.api.registration.IRecipeRegistration
import net.bdew.generators.Generators
import net.bdew.generators.recipes.ExchangerRecipeCooling
import net.bdew.generators.registries.{Machines, Recipes}
import net.bdew.lib.Text
import net.bdew.lib.recipes.RecipeReloadListener
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack

import java.util
import scala.jdk.CollectionConverters._

object ExchangerCoolingRecipeCategory extends IRecipeCategory[ExchangerRecipeCooling] {
  override val getRecipeType: RecipeType[ExchangerRecipeCooling] =
    RecipeType.create(Generators.ModId, "exchanger_cooling", classOf[ExchangerRecipeCooling])

  private val ids = new util.IdentityHashMap[ExchangerRecipeCooling, ResourceLocation]()
  private val background: IDrawable = JEIPlugin.guiHelper.createBlankDrawable(120, 62)

  override def getTitle: Component = Text.translate("advgenerators.recipe.exchanger.cooling")
  override def getBackground: IDrawable = background
  private lazy val categoryIcon: IDrawable =
    JEIPlugin.guiHelper.createDrawableItemStack(new ItemStack(Machines.controllerExchanger.item.get()))
  override def getIcon: IDrawable = categoryIcon
  override def getRegistryName(recipe: ExchangerRecipeCooling): ResourceLocation =
    if (recipe == null) Generators.rl("jei/exchanger_cooling")
    else ids.getOrDefault(recipe, Generators.rl("jei/exchanger_cooling/" + System.identityHashCode(recipe)))

  override def setRecipe(builder: IRecipeLayoutBuilder, recipe: ExchangerRecipeCooling, focuses: IFocusGroup): Unit = {
    ExchangerJei.addInput(builder, recipe.input, 4, 4)
    ExchangerJei.addOutput(builder, recipe.output, ExchangerJei.outputAmount(recipe.input, recipe.inPerHU, recipe.outPerHU), 80, 4)
  }

  override def draw(recipe: ExchangerRecipeCooling, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics, mouseX: Double, mouseY: Double): Unit = {
    if (recipe.inPerHU > 0)
      guiGraphics.drawString(net.bdew.lib.Client.fontRenderer,
        Text.amount(ExchangerJei.inputAmount(recipe.input) / recipe.inPerHU, "hu"), 30, 50, 0x404040, false)
  }

  override def getTooltipStrings(recipe: ExchangerRecipeCooling, recipeSlotsView: IRecipeSlotsView, mouseX: Double, mouseY: Double): util.List[Component] =
    util.Collections.emptyList()

  def initRecipes(registration: IRecipeRegistration): Unit = {
    val all = Option(RecipeReloadListener.clientRecipeManager)
      .map(mgr => Recipes.exchangerCooling.from(mgr))
      .getOrElse(Nil)
    ids.clear()
    all.zipWithIndex.foreach { case (recipe, index) =>
      ids.put(recipe, Generators.rl(s"jei/exchanger_cooling/$index"))
    }
    registration.addRecipes(getRecipeType, all.asJava)
  }
}
