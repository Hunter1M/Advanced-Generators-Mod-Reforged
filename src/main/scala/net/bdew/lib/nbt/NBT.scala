package net.bdew.lib.nbt

import net.minecraft.core.{HolderLookup, RegistryAccess}
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.{CompoundTag, ListTag, Tag}
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.neoforge.server.ServerLifecycleHooks

import scala.language.implicitConversions

object NBT {
  private val activeRegistries = new ThreadLocal[HolderLookup.Provider]()
  private lazy val builtinRegistries: HolderLookup.Provider =
    RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)

  def withRegistries[T](registries: HolderLookup.Provider)(f: => T): T = {
    val prev = activeRegistries.get()
    if (registries != null) activeRegistries.set(registries)
    try f
    finally {
      if (prev != null) activeRegistries.set(prev)
      else activeRegistries.remove()
    }
  }

  def currentRegistries: HolderLookup.Provider = {
    val active = activeRegistries.get()
    if (active != null) active
    else {
      val server = ServerLifecycleHooks.getCurrentServer
      if (server != null) server.registryAccess()
      else if (FMLEnvironment.dist.isClient)
        net.bdew.lib.Client.registryAccess.getOrElse(builtinRegistries)
      else builtinRegistries
    }
  }

  class NBTSerialized(val value: Tag) extends AnyVal

  object NBTSerialized {
    implicit def serializeNbtPrimitive[T: Type](v: T): NBTSerialized = new NBTSerialized(Type[T].toNBT(v))

    implicit def serializeNbtList[T: Type](v: Iterable[T]): NBTSerialized = {
      val list = new ListTag()
      for (x <- v) list.add(Type[T].toNBT(x))
      new NBTSerialized(list)
    }
  }

  def apply(pairs: (String, NBTSerialized)*): CompoundTag = {
    val tag = new CompoundTag()
    for ((k, v) <- pairs)
      tag.put(k, v.value)
    tag
  }

  def from(f: CompoundTag => Unit): CompoundTag = {
    val v = new CompoundTag
    f(v)
    v
  }
}
