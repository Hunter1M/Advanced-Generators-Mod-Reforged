package net.bdew.lib.nbt.converters

import net.bdew.lib.nbt.{ConvertedType, NBT}
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.{CompoundTag, Tag}
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.{ItemStack, Items}

object TItemStack extends ConvertedType[ItemStack, CompoundTag] {
  override def encode(v: ItemStack): CompoundTag = {
    if (v == null || v.isEmpty) new CompoundTag()
    else v.saveOptional(NBT.currentRegistries) match {
      case c: CompoundTag => c
      case _ => new CompoundTag()
    }
  }

  override def decode(v: CompoundTag): Option[ItemStack] = {
    if (v == null || v.isEmpty) return None
    // Legacy 1.7.0.x format compatibility: {"id": ..., "Count": byte, "tag": {...}}
    if (v.contains("Count") && !v.contains("count")) {
      if (!v.contains("id", Tag.TAG_STRING)) return None
      val id = ResourceLocation.tryParse(v.getString("id"))
      if (id == null) return None
      val item = BuiltInRegistries.ITEM.get(id)
      if (item == null || item == Items.AIR) return None
      val count = v.getInt("Count") & 0xFF
      if (count <= 0) return None
      val stack = new ItemStack(item, count)
      if (v.contains("tag", Tag.TAG_COMPOUND))
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(v.getCompound("tag").copy()))
      return Some(stack)
    }
    val stack = ItemStack.parseOptional(NBT.currentRegistries, v)
    if (stack.isEmpty) None else Some(stack)
  }
}
