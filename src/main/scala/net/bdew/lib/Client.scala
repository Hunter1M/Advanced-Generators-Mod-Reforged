package net.bdew.lib

import net.bdew.lib.gui.{Color, Texture}
import net.minecraft.client.Minecraft
import net.minecraft.client.color.block.BlockColors
import net.minecraft.client.color.item.ItemColors
import net.minecraft.client.gui.Font
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.player.LocalPlayer
import net.minecraft.client.renderer.texture.{TextureAtlas, TextureManager}
import net.minecraft.client.sounds.SoundManager
import net.minecraft.core.{BlockPos, HolderLookup, RegistryAccess}
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.{Item, ItemStack}

/**
 * Misc functions and shortcuts for client-side code
 */
object Client {

  def minecraft: Minecraft = Minecraft.getInstance()
  def fontRenderer: Font = minecraft.font
  def textureManager: TextureManager = minecraft.getTextureManager
  def soundManager: SoundManager = minecraft.getSoundManager
  def world: ClientLevel = minecraft.level
  def player: LocalPlayer = minecraft.player
  def registryAccess: Option[HolderLookup.Provider] = Option(world).map(_.registryAccess())
  def registryAccessRaw: Option[RegistryAccess] = Option(world).map(_.registryAccess())

  def blocksAtlas: ResourceLocation = TextureAtlas.LOCATION_BLOCKS
  def blockAtlas: TextureAtlas = textureManager.getTexture(blocksAtlas).asInstanceOf[TextureAtlas]
  def blockColors: BlockColors = minecraft.getBlockColors
  def itemColors: ItemColors = minecraft.getItemColors

  def itemParticleTexture(item: Item): Texture =
    Texture.block(minecraft.getItemRenderer.getItemModelShaper.getItemModel(item).getParticleIcon)

  def itemColor(stack: ItemStack, tintIndex: Int): Color =
    Color.fromInt(itemColors.getColor(stack, tintIndex))

  def doRenderUpdate(pos: BlockPos): Unit = {
    // Connected textures read neighbours, so the surrounding sections must rebuild too.
    minecraft.levelRenderer.setSectionDirtyWithNeighbors(pos.getX >> 4, pos.getY >> 4, pos.getZ >> 4)
  }
}
