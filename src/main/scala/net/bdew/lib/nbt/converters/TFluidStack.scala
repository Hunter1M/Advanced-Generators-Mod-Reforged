package net.bdew.lib.nbt.converters

import net.bdew.lib.nbt.{ConvertedType, NBT}
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.{CompoundTag, Tag}
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.material.Fluids
import net.neoforged.neoforge.fluids.FluidStack

object TFluidStack extends ConvertedType[FluidStack, CompoundTag] {
  override def encode(v: FluidStack): CompoundTag = {
    if (v == null || v.isEmpty) new CompoundTag()
    else v.saveOptional(NBT.currentRegistries) match {
      case c: CompoundTag => c
      case _ => new CompoundTag()
    }
  }

  override def decode(v: CompoundTag): Option[FluidStack] = {
    if (v == null || v.isEmpty) return None
    // Legacy 1.7.0.x format compatibility: {"Fluid": "...", "Amount": int}
    if (v.contains("Fluid", Tag.TAG_STRING) && !v.contains("id", Tag.TAG_STRING)) {
      val id = ResourceLocation.tryParse(v.getString("Fluid"))
      if (id == null) return None
      val fluid = BuiltInRegistries.FLUID.get(id)
      val amount = v.getInt("Amount")
      if (fluid == null || fluid == Fluids.EMPTY || amount <= 0) return None
      return Some(new FluidStack(fluid, amount))
    }
    val stack = FluidStack.parseOptional(NBT.currentRegistries, v)
    if (stack.isEmpty) None else Some(stack)
  }
}
