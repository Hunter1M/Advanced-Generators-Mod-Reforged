package net.bdew.generators.recipes

import com.google.gson.{JsonObject, JsonSyntaxException}
import net.bdew.generators.registries.Recipes
import net.bdew.lib.multiblock.block.BlockModule
import net.bdew.lib.multiblock.tile.TileModule
import net.bdew.lib.recipes.{BaseMachineRecipe, BaseMachineRecipeSerializer}
import net.minecraft.network.{FriendlyByteBuf, RegistryFriendlyByteBuf}
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.{Item, Items}
import net.minecraft.world.item.crafting.{RecipeSerializer, RecipeType}
import net.minecraft.world.level.block.Block
import net.minecraft.core.registries.BuiltInRegistries

class UpgradeRecipeSerializer extends BaseMachineRecipeSerializer[UpgradeRecipe] {
  private def parseBlock(name: String, field: String): BlockModule[_ <: TileModule] = {
    val id = ResourceLocation.tryParse(name)
    if (id == null) throw new JsonSyntaxException(s"Invalid $field block id '$name'")
    BuiltInRegistries.BLOCK.get(id) match {
      case b: BlockModule[_] => b.asInstanceOf[BlockModule[_ <: TileModule]]
      case other => throw new JsonSyntaxException(s"$field must be a multiblock module, got $other")
    }
  }

  private def validateItem(item: Item): Item = {
    if (item == null || item == Items.AIR)
      throw new JsonSyntaxException("Upgrade item must be a real item")
    item
  }

  override def fromJson(recipeId: ResourceLocation, obj: JsonObject): UpgradeRecipe = {
    val item = validateItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(obj.get("item").getAsString)))
    val from = parseBlock(obj.get("from").getAsString, "from")
    val to = parseBlock(obj.get("to").getAsString, "to")
    new UpgradeRecipe(recipeId, item, from, to)
  }

  override def fromNetwork(recipeId: ResourceLocation, buff: FriendlyByteBuf): UpgradeRecipe = {
    val item = validateItem(BuiltInRegistries.ITEM.get(buff.readResourceLocation()))
    val fromId = buff.readResourceLocation()
    val toId = buff.readResourceLocation()
    val from = BuiltInRegistries.BLOCK.get(fromId) match {
      case b: BlockModule[_] => b.asInstanceOf[BlockModule[_ <: TileModule]]
      case other => throw new IllegalArgumentException(s"Upgrade 'from' must be a module, got $other")
    }
    val to = BuiltInRegistries.BLOCK.get(toId) match {
      case b: BlockModule[_] => b.asInstanceOf[BlockModule[_ <: TileModule]]
      case other => throw new IllegalArgumentException(s"Upgrade 'to' must be a module, got $other")
    }
    new UpgradeRecipe(recipeId, item, from, to)
  }

  override def toNetwork(buffer: FriendlyByteBuf, recipe: UpgradeRecipe): Unit = {
    buffer.writeResourceLocation(BuiltInRegistries.ITEM.getKey(recipe.item))
    buffer.writeResourceLocation(BuiltInRegistries.BLOCK.getKey(recipe.from))
    buffer.writeResourceLocation(BuiltInRegistries.BLOCK.getKey(recipe.to))
  }
}

class UpgradeRecipe(id: ResourceLocation, val item: Item, val from: BlockModule[_ <: TileModule], val to: BlockModule[_ <: TileModule]) extends BaseMachineRecipe(id) {
  override def getSerializer: RecipeSerializer[_] = Recipes.upgrade.serializer
  override def getType: RecipeType[_] = Recipes.upgrade.recipeType
}
