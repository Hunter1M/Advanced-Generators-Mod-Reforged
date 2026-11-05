package net.bdew.generators.integration.emi

import dev.emi.emi.api.recipe.EmiRecipeCategory
import dev.emi.emi.api.render.EmiRenderable
import dev.emi.emi.api.stack.{EmiIngredient, EmiStack}
import net.bdew.lib.Text
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation

class AgEmiCategory(id: ResourceLocation, icon: EmiRenderable, titleKey: String)
  extends EmiRecipeCategory(id, icon) {
  override def getName: Component = Text.translate(titleKey)
}
