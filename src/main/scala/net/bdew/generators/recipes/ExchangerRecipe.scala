package net.bdew.generators.recipes

import com.google.gson.{JsonObject, JsonSyntaxException}
import net.bdew.generators.registries.Recipes
import net.bdew.lib.recipes.{BaseMachineRecipe, BaseMachineRecipeSerializer, MixedIngredient, ResourceOutput}
import net.bdew.lib.{JSDouble, JSObj}
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.crafting.{RecipeSerializer, RecipeType}

abstract class ExchangerRecipeSerializer[T <: ExchangerRecipe] extends BaseMachineRecipeSerializer[T] {
  def recipeFactory(id: ResourceLocation, input: MixedIngredient, output: ResourceOutput, inPerHU: Double, outPerHU: Double): T

  override def fromJson(recipeId: ResourceLocation, obj: JsonObject): T = {
    (obj.get("input"), obj.get("output"), obj.get("heat")) match {
      case (JSObj(input), JSObj(output), JSDouble(heat)) =>
        if (!heat.isFinite || heat <= 0D)
          throw new JsonSyntaxException("heat must be positive and finite")
        val inputAmount = Option(input.get("amount")).map(_.getAsDouble)
          .getOrElse(throw new JsonSyntaxException("input.amount is required"))
        val outputAmount = Option(output.get("amount")).map(_.getAsDouble)
          .getOrElse(throw new JsonSyntaxException("output.amount is required"))
        if (!inputAmount.isFinite || inputAmount <= 0D || !outputAmount.isFinite || outputAmount <= 0D)
          throw new JsonSyntaxException("input.amount and output.amount must be positive and finite")
        recipeFactory(recipeId,
          MixedIngredient.fromJson(input),
          ResourceOutput.fromJson(output),
          inputAmount / heat,
          outputAmount / heat
        )
      case _ => throw new JsonSyntaxException("Input and output objects required")
    }
  }

  override def fromNetwork(recipeId: ResourceLocation, buff: FriendlyByteBuf): T = {
    val input = MixedIngredient.fromPacket(buff)
    val output = ResourceOutput.fromPacket(buff)
    val inPerHU = buff.readDouble()
    val outPerHU = buff.readDouble()
    if (!inPerHU.isFinite || inPerHU <= 0D || !outPerHU.isFinite || outPerHU <= 0D)
      throw new IllegalArgumentException("Exchanger recipe conversion rates must be positive and finite")
    recipeFactory(recipeId, input, output, inPerHU, outPerHU)
  }

  override def toNetwork(buffer: FriendlyByteBuf, recipe: T): Unit = {
    recipe.input.toPacket(buffer)
    recipe.output.toPacket(buffer)
    buffer.writeDouble(recipe.inPerHU)
    buffer.writeDouble(recipe.outPerHU)
  }
}

class ExchangerHeatingRecipeSerializer extends ExchangerRecipeSerializer[ExchangerRecipeHeating] {
  override def recipeFactory(id: ResourceLocation, input: MixedIngredient, output: ResourceOutput, inPerHU: Double, outPerHU: Double): ExchangerRecipeHeating =
    new ExchangerRecipeHeating(id, input, output, inPerHU, outPerHU)
}

class ExchangerCoolingRecipeSerializer extends ExchangerRecipeSerializer[ExchangerRecipeCooling] {
  override def recipeFactory(id: ResourceLocation, input: MixedIngredient, output: ResourceOutput, inPerHU: Double, outPerHU: Double): ExchangerRecipeCooling =
    new ExchangerRecipeCooling(id, input, output, inPerHU, outPerHU)
}

abstract class ExchangerRecipe(id: ResourceLocation, val input: MixedIngredient, val output: ResourceOutput, val inPerHU: Double, val outPerHU: Double) extends BaseMachineRecipe(id)

class ExchangerRecipeHeating(id: ResourceLocation, input: MixedIngredient, output: ResourceOutput, inPerHU: Double, outPerHU: Double) extends ExchangerRecipe(id, input, output, inPerHU, outPerHU) {
  override def getSerializer: RecipeSerializer[_] = Recipes.exchangerHeating.serializer
  override def getType: RecipeType[_] = Recipes.exchangerHeating.recipeType
}

class ExchangerRecipeCooling(id: ResourceLocation, input: MixedIngredient, output: ResourceOutput, inPerHU: Double, outPerHU: Double) extends ExchangerRecipe(id, input, output, inPerHU, outPerHU) {
  override def getSerializer: RecipeSerializer[_] = Recipes.exchangerCooling.serializer
  override def getType: RecipeType[_] = Recipes.exchangerCooling.recipeType
}
