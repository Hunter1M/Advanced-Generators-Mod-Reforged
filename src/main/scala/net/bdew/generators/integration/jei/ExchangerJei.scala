package net.bdew.generators.integration.jei

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.neoforge.NeoForgeTypes
import mezz.jei.api.recipe.RecipeIngredientRole
import net.bdew.lib.recipes.{MixedIngredient, ResourceOutput}
import net.minecraft.world.item.ItemStack
import net.neoforged.neoforge.fluids.FluidStack

import scala.jdk.CollectionConverters._

private[jei] object ExchangerJei {
  def inputAmount(input: MixedIngredient): Double = input match {
    case _: MixedIngredient.Fluid => 1000D
    case _: MixedIngredient.Item => 1D
  }

  def addInput(builder: IRecipeLayoutBuilder, input: MixedIngredient, x: Int, y: Int): Unit = input match {
    case MixedIngredient.Fluid(ingredient) =>
      val fluids = ingredient.fluids.toList.map(f => new FluidStack(f, 1000))
      if (fluids.nonEmpty)
        builder.addSlot(RecipeIngredientRole.INPUT, x, y)
          .addIngredients(NeoForgeTypes.FLUID_STACK, fluids.asJava)
          .setFluidRenderer(1000, false, 18, 54)
    case MixedIngredient.Item(ingredient) =>
      builder.addSlot(RecipeIngredientRole.INPUT, x, y)
        .addIngredients(ingredient)
  }

  def addOutput(builder: IRecipeLayoutBuilder, output: ResourceOutput, amount: Double, x: Int, y: Int): Unit = output match {
    case ResourceOutput.FluidOutput(fluid) =>
      val fluidAmount = Math.max(1, Math.round(amount).toInt)
      builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
        .addIngredient(NeoForgeTypes.FLUID_STACK, new FluidStack(fluid, fluidAmount))
        .setFluidRenderer(Math.max(fluidAmount, 1000), false, 18, 54)
    case ResourceOutput.ItemOutput(item) =>
      val count = Math.max(1, Math.round(amount).toInt)
      builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
        .addItemStack(new ItemStack(item, count))
  }

  def outputAmount(input: MixedIngredient, inPerHU: Double, outPerHU: Double): Double =
    if (inPerHU <= 0) 0 else inputAmount(input) / inPerHU * outPerHU
}
