package net.bdew.generators.integration.jei

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.drawable.{IDrawable, IDrawableStatic}
import mezz.jei.api.gui.ingredient.IRecipeSlotsView
import mezz.jei.api.neoforge.NeoForgeTypes
import mezz.jei.api.recipe.category.IRecipeCategory
import mezz.jei.api.recipe.{IFocusGroup, RecipeIngredientRole, RecipeType}
import mezz.jei.api.registration.IRecipeRegistration
import net.bdew.generators.Generators
import net.bdew.generators.config.TurbineFuelRegistry
import net.bdew.generators.recipes.LiquidFuelRecipe
import net.bdew.generators.registries.{Machines, Recipes}
import net.bdew.lib.Text
import net.bdew.lib.recipes.{FluidIngredient, GenIngredient, RecipeReloadListener}
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.neoforged.neoforge.fluids.FluidStack

import java.util
import scala.jdk.CollectionConverters._

object TurbineFuelRecipeCategory extends IRecipeCategory[LiquidFuelRecipe] {
  override val getRecipeType: RecipeType[LiquidFuelRecipe] =
    RecipeType.create(Generators.ModId, "turbine_fuels", classOf[LiquidFuelRecipe])

  private val ids = new util.IdentityHashMap[LiquidFuelRecipe, ResourceLocation]()

  private val background: IDrawable = JEIPlugin.guiHelper.createBlankDrawable(120, 62)

  override def getTitle: Component = Text.translate("advgenerators.recipe.turbine_fuels")
  override def getBackground: IDrawable = background
  override def getIcon: IDrawable = JEIPlugin.guiHelper.createDrawableItemStack(new ItemStack(Machines.controllerFuelTurbine.item.get()))

  override def getRegistryName(recipe: LiquidFuelRecipe): ResourceLocation =
    if (recipe == null) Generators.rl("jei/turbine_fuel")
    else ids.getOrDefault(recipe, Generators.rl("jei/turbine_fuel/" + System.identityHashCode(recipe)))

  override def setRecipe(builder: IRecipeLayoutBuilder, recipe: LiquidFuelRecipe, focuses: IFocusGroup): Unit = {
    val fluids = recipe.input.fluids.toList.map(f => new FluidStack(f, 1000))
    if (fluids.nonEmpty) {
      builder.addSlot(RecipeIngredientRole.INPUT, 4, 4)
        .addIngredients(NeoForgeTypes.FLUID_STACK, fluids.asJava)
        .setFluidRenderer(1000, false, 18, 54)
    }
  }

  override def draw(recipe: LiquidFuelRecipe, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics, mouseX: Double, mouseY: Double): Unit = {
    guiGraphics.drawString(net.bdew.lib.Client.fontRenderer, Text.energy(recipe.fePerMb * 1000), 30, 24, 0x404040, false)
  }

  override def getTooltipStrings(recipe: LiquidFuelRecipe, recipeSlotsView: IRecipeSlotsView, mouseX: Double, mouseY: Double): util.List[Component] =
    util.Collections.emptyList()

  def initRecipes(registration: IRecipeRegistration): Unit = {
    val datapack = Option(RecipeReloadListener.clientRecipeManager)
      .map(Recipes.liquidFuel.from)
      .getOrElse(Nil)
      .filter(_.input.fluids.nonEmpty)

    val effectiveDatapack = datapack.flatMap { recipe =>
      val effective = recipe.input.fluids.headOption.map(TurbineFuelRegistry.getFuelValue).getOrElse(recipe.fePerMb)
      if (effective > 0F) Some(new LiquidFuelRecipe(recipe.id, recipe.input, effective))
      else None
    }

    val dynamicExtras = TurbineFuelRegistry.discoveredExtraFuels(datapack).zipWithIndex.map { case ((fluid, fePerMb), idx) =>
      new LiquidFuelRecipe(
        Generators.rl(s"jei/turbine_fuel_dynamic/$idx"),
        FluidIngredient(Set(GenIngredient.of(fluid))),
        fePerMb
      )
    }

    val all = effectiveDatapack ++ dynamicExtras
    ids.clear()
    all.zipWithIndex.foreach { case (recipe, index) =>
      ids.put(recipe, Generators.rl(s"jei/turbine_fuel/$index"))
    }
    registration.addRecipes(getRecipeType, all.asJava)
  }
}
