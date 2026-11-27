package net.bdew.generators.items.wrench

import net.minecraft.server.level.{ServerLevel, ServerPlayer}
import net.minecraft.sounds.{SoundEvents, SoundSource}
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Block
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.event.level.BlockEvent

/**
 * Handles Shift + Left-Click instant pickup of any Advanced Generators block
 * with the Universal Wrench (in both Survival and Creative, respecting land claims).
 */
object UniversalWrenchEvents {
  def init(): Unit = {
    NeoForge.EVENT_BUS.addListener((event: PlayerInteractEvent.LeftClickBlock) => onLeftClickBlock(event))
  }

  private def onLeftClickBlock(event: PlayerInteractEvent.LeftClickBlock): Unit = {
    if (event.getAction != PlayerInteractEvent.LeftClickBlock.Action.START) return
    val player = event.getEntity
    if (player == null || !player.isShiftKeyDown) return

    val stack = event.getItemStack
    if (stack.isEmpty || !stack.getItem.isInstanceOf[UniversalWrench]) return

    val level = event.getLevel
    val pos = event.getPos
    val state = level.getBlockState(pos)
    if (!UniversalWrench.isAdvGeneratorsBlock(state)) return

    event.setCanceled(true)

    if (level.isClientSide) return

    val serverLevel = level.asInstanceOf[ServerLevel]
    if (!player.mayBuild()) return
    player match {
      case sp: ServerPlayer if sp.blockActionRestricted(serverLevel, pos, sp.gameMode.getGameModeForPlayer) => return
      case _ =>
    }

    val breakEvent = new BlockEvent.BreakEvent(serverLevel, pos, state, player)
    NeoForge.EVENT_BUS.post(breakEvent)
    if (breakEvent.isCanceled) return

    val be = serverLevel.getBlockEntity(pos)
    val drops = Block.getDrops(state, serverLevel, pos, be, player, stack)

    state.getBlock.playerWillDestroy(serverLevel, pos, state, player)
    if (!serverLevel.removeBlock(pos, false)) return

    if (drops.isEmpty) {
      val fallback = new ItemStack(state.getBlock)
      if (!fallback.isEmpty && !player.getInventory.add(fallback)) {
        Block.popResource(serverLevel, player.blockPosition(), fallback)
      }
    } else {
      drops.forEach { drop =>
        if (!drop.isEmpty && !player.getInventory.add(drop)) {
          Block.popResource(serverLevel, player.blockPosition(), drop)
        }
      }
    }

    serverLevel.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.2F)
    serverLevel.playSound(null, pos, SoundEvents.METAL_STEP, SoundSource.BLOCKS, 0.5F, 1.5F)
    player.swing(InteractionHand.MAIN_HAND, true)
  }
}
