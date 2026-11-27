package net.bdew.lib.resource

import net.bdew.lib.gui.{Color, Texture}
import net.bdew.lib.{Client, Text}
import net.minecraft.nbt.{CompoundTag, Tag}
import net.minecraft.network.chat.{Component, MutableComponent}
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.{Item, ItemStack, Items}
import net.neoforged.api.distmarker.{Dist, OnlyIn}
import net.minecraft.core.registries.BuiltInRegistries

case class ItemResource(item: Item) extends ResourceKind {
  @OnlyIn(Dist.CLIENT)
  override def getTexture: Texture = Client.itemParticleTexture(item)

  @OnlyIn(Dist.CLIENT)
  override def getColor: Color = Client.itemColor(makeStack(1), 0)

  override def getName: Component = item.getDescription

  override def getFormattedString(amount: Double, capacity: Double): MutableComponent =
    Text.withCap(amount, capacity)

  override def capacityMultiplier: Double = 1 / 250D

  def makeStack(n: Int) = new ItemStack(item, n)

  override def toString: String = "ItemResource(%s)".format(BuiltInRegistries.ITEM.getKey(item))
  override def helperObject: ResourceHelper[_ >: ItemResource.this.type] = ItemResourceHelper
}

object ItemResourceHelper extends ResourceHelper[ItemResource]("item") {
  override def loadFromNBT(tag: CompoundTag): Option[ItemResource] = {
    if (tag.contains("id", Tag.TAG_STRING)) {
      Option(ResourceLocation.tryParse(tag.getString("id")))
        .map(BuiltInRegistries.ITEM.get)
        .filter(i => i != null && i != Items.AIR)
        .map(ItemResource)
    } else None
  }
  override def saveToNBT(tag: CompoundTag, r: ItemResource): Unit = {
    tag.putString("id", BuiltInRegistries.ITEM.getKey(r.item).toString)
  }
}

