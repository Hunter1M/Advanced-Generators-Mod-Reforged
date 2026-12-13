package net.bdew.generators.integration.emi

import dev.emi.emi.api.recipe.{EmiRecipe, EmiRecipeCategory}
import dev.emi.emi.api.stack.{EmiIngredient, EmiStack}
import dev.emi.emi.api.widget.WidgetHolder
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation

import scala.jdk.CollectionConverters._

case class EmiSlot(ingredient: EmiIngredient, x: Int, y: Int)
case class EmiText(text: Component, x: Int, y: Int)

class SimpleEmiRecipe(
  category: EmiRecipeCategory,
  id: ResourceLocation,
  inputSlots: List[EmiSlot],
  outputSlots: List[EmiSlot],
  text: List[EmiText],
  catalysts: List[EmiIngredient],
  width: Int = 120,
  height: Int = 62
) extends EmiRecipe {

  override def getCategory: EmiRecipeCategory = category
  override def getId: ResourceLocation = id
  override def getInputs: java.util.List[EmiIngredient] = inputSlots.map(_.ingredient).asJava
  override def getOutputs: java.util.List[EmiStack] = outputSlots.map(_.ingredient).collect {
    case stack: EmiStack => stack
  }.asJava
  override def getCatalysts: java.util.List[EmiIngredient] = catalysts.asJava
  override def getDisplayWidth: Int = width
  override def getDisplayHeight: Int = height

  override def addWidgets(widgets: WidgetHolder): Unit = {
    for (slot <- inputSlots ++ outputSlots)
      widgets.addSlot(slot.ingredient, slot.x, slot.y).recipeContext(this)
    for (line <- text)
      widgets.addText(line.text, line.x, line.y, 0x404040, false)
  }
}
