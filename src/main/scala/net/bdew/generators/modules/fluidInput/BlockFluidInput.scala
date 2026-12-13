package net.bdew.generators.modules.fluidInput

import net.bdew.generators.modules.BaseModule
import net.bdew.generators.registries.Modules
import net.bdew.lib.capabilities.helpers.FluidHelper
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.{InteractionHand, ItemInteractionResult}

class BlockFluidInput extends BaseModule[TileFluidInput](Modules.fluidInput) {
  override def useItemOn(stack: ItemStack, state: BlockState, world: Level, pos: BlockPos, player: Player, hand: InteractionHand, hit: BlockHitResult): ItemInteractionResult = {
    // Sneaking must be a no-op on both sides; otherwise the client falls through to
    // BucketItem while the server consumes the interaction.
    if (!player.isCrouching && !world.isClientSide) {
      if (FluidHelper.blockFluidInteract(world, pos, player, hand, hit.getDirection))
        return ItemInteractionResult.CONSUME
    }
    super.useItemOn(stack, state, world, pos, player, hand, hit)
  }
}
