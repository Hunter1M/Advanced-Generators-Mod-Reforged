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
import net.bdew.generators.recipes.CarbonSourceRecipe
import net.bdew.generators.registries.{Fluids, Machines, Recipes}
import net.bdew.lib.Text
import net.bdew.lib.recipes.RecipeReloadListener
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.neoforged.neoforge.fluids.FluidStack

import java.util
import scala.jdk.CollectionConverters._

object SyngasRecipeCategory extends IRecipeCategory[CarbonSourceRecipe] {
  override val getRecipeType: RecipeType[CarbonSourceRecipe] =
    RecipeType.create(Generators.ModId, "syngas_conversion", classOf[CarbonSourceRecipe])

  private val ids = new util.IdentityHashMap[CarbonSourceRecipe, ResourceLocation]()
  private var maxSyngas = 1000
  private val background: IDrawable = JEIPlugin.guiHelper.createBlankDrawable(120, 62)

  override def getTitle: Component = Text.translate("advgenerators.recipe.syngas_conversion")
  override def getBackground: IDrawable = background
  private lazy val categoryIcon: IDrawable =
    JEIPlugin.guiHelper.createDrawableItemStack(new ItemStack(Machines.controllerSyngas.item.get()))
  override def getIcon: IDrawable = categoryIcon

  override def getRegistryName(recipe: CarbonSourceRecipe): ResourceLocation =
    if (recipe == null) Generators.rl("jei/syngas")
    else ids.getOrDefault(recipe, Generators.rl("jei/syngas/" + System.identityHashCode(recipe)))

  override def setRecipe(builder: IRecipeLayoutBuilder, recipe: CarbonSourceRecipe, focuses: IFocusGroup): Unit = {
    builder.addSlot(RecipeIngredientRole.INPUT, 4, 22)
      .addIngredients(recipe.ingredient)
    val syngas = Math.max(1, (recipe.carbonValue / Config.SyngasProducer.carbonPerMBSyngas()).toInt)
    builder.addSlot(RecipeIngredientRole.OUTPUT, 76, 4)
      .addIngredient(NeoForgeTypes.FLUID_STACK, new FluidStack(Fluids.syngas.source.get(), syngas))
      .setFluidRenderer(Math.max(maxSyngas, syngas), false, 18, 54)
  }

  override def draw(recipe: CarbonSourceRecipe, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics, mouseX: Double, mouseY: Double): Unit = {
    guiGraphics.drawString(net.bdew.lib.Client.fontRenderer,
      Text.amount(recipe.carbonValue, "carbon"), 30, 24, 0x404040, false)
  }

  override def getTooltipStrings(recipe: CarbonSourceRecipe, recipeSlotsView: IRecipeSlotsView, mouseX: Double, mouseY: Double): util.List[Component] =
    util.Collections.emptyList()

  def initRecipes(registration: IRecipeRegistration): Unit = {
    val all = Option(RecipeReloadListener.clientRecipeManager)
      .map(mgr => Recipes.carbonSource.from(mgr))
      .getOrElse(Nil)
    ids.clear()
    all.zipWithIndex.foreach { case (recipe, index) =>
      ids.put(recipe, Generators.rl(s"jei/syngas/$index"))
    }
    maxSyngas = all.map(r => Math.max(1, (r.carbonValue / Config.SyngasProducer.carbonPerMBSyngas()).toInt)).maxOption.getOrElse(1000)
    registration.addRecipes(getRecipeType, all.asJava)
  }
}
