package net.bdew.generators.items.wrench

import com.simibubi.create.content.equipment.wrench.IWrenchable
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.block.Block
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.level.BlockEvent

/**
 * Isolated optional Create wrench hook. Only loaded when the "create" mod is present.
 */
object CreateWrenchHook {
  private val WRENCH_PICKUP_TAG = TagKey.create(
    Registries.BLOCK,
    ResourceLocation.fromNamespaceAndPath("create", "wrench_pickup")
  )

  def useOn(ctx: UseOnContext): InteractionResult = {
    val level = ctx.getLevel
    val pos = ctx.getClickedPos
    val state = level.getBlockState(pos)
    val player = ctx.getPlayer
    val sneaking = player != null && player.isShiftKeyDown

    state.getBlock match {
      case wrenchable: IWrenchable =>
        if (sneaking) wrenchable.onSneakWrenched(state, ctx)
        else wrenchable.onWrenched(state, ctx)

      case _ if sneaking && player != null && state.is(WRENCH_PICKUP_TAG) =>
        if (!level.isClientSide) {
          val serverLevel = level.asInstanceOf[ServerLevel]
          val breakEvent = new BlockEvent.BreakEvent(serverLevel, pos, state, player)
          NeoForge.EVENT_BUS.post(breakEvent)
          if (breakEvent.isCanceled) return InteractionResult.FAIL

          if (!player.isCreative) {
            val drops = Block.getDrops(state, serverLevel, pos, serverLevel.getBlockEntity(pos), player, ctx.getItemInHand)
            drops.forEach { drop =>
              if (!drop.isEmpty && !player.getInventory.add(drop)) {
                Block.popResource(serverLevel, player.blockPosition(), drop)
              }
            }
          }
          state.spawnAfterBreak(serverLevel, pos, ItemStack.EMPTY, true)
          serverLevel.destroyBlock(pos, false)
          IWrenchable.playRemoveSound(serverLevel, pos)
        }
        InteractionResult.SUCCESS

      case _ =>
        InteractionResult.PASS
    }
  }
}
