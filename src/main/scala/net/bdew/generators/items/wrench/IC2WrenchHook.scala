package net.bdew.generators.items.wrench

import ic2.api.tile.IWrenchAble
import ic2.core.item.tool.ItemToolWrench
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.context.UseOnContext

/**
 * Isolated optional IC2: Nostalgia wrench hook. Only loaded when the "ic2" mod is present.
 */
object IC2WrenchHook {
  def useOn(ctx: UseOnContext): InteractionResult = {
    val level = ctx.getLevel
    val pos = ctx.getClickedPos
    val state = level.getBlockState(pos)
    val player = ctx.getPlayer
    if (player == null) return InteractionResult.PASS

    val be = level.getBlockEntity(pos)
    val isIc2Target =
      ItemToolWrench.isWrenchTarget(state) ||
        state.getBlock.isInstanceOf[IWrenchAble] ||
        be.isInstanceOf[IWrenchAble]

    if (!isIc2Target) return InteractionResult.PASS

    if (player.isShiftKeyDown) {
      if (ItemToolWrench.tryRemoveWithWrench(level, player, pos, state))
        InteractionResult.sidedSuccess(level.isClientSide)
      else
        InteractionResult.PASS
    } else {
      ItemToolWrench.trySetFacingFromHit(ctx, player)
    }
  }
}
