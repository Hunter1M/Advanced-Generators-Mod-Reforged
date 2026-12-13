package net.bdew.generators.items.wrench

import net.minecraft.server.level.{ServerLevel, ServerPlayer}
import net.minecraft.sounds.{SoundEvents, SoundSource}
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.{Block, LiquidBlock}
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.event.level.BlockEvent

import java.util.UUID
import scala.collection.mutable

/**
 * Handles Shift + Left-Click instant pickup of any Advanced Generators block
 * with the Universal Wrench (in both Survival and Creative, respecting land claims).
 */
object UniversalWrenchEvents {
  private val lastPickup = mutable.HashMap.empty[UUID, Long]
  private final val PickupCooldownTicks = 4L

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
    if (!level.isLoaded(pos)) return
    val state = level.getBlockState(pos)
    if (state.isAir || state.getBlock.isInstanceOf[LiquidBlock]) return
    if (!UniversalWrench.isAdvGeneratorsBlock(state)) return

    event.setCanceled(true)

    // LeftClickBlock fires before vanilla reach/build-height/world-border/spawn checks,
    // so every permission check must be repeated here for modified clients.
    if (level.isClientSide) return
    val serverLevel = level.asInstanceOf[ServerLevel]
    if (!player.mayBuild()) return
    if (!serverLevel.mayInteract(player, pos)) return
    if (!serverLevel.getWorldBorder.isWithinBounds(pos)) return
    if (pos.getY >= serverLevel.getMaxBuildHeight) return
    player match {
      case sp: ServerPlayer =>
        if (!sp.canInteractWithBlock(pos, 1.0)) return
        if (sp.blockActionRestricted(serverLevel, pos, sp.gameMode.getGameModeForPlayer)) return
      case _ => return
    }

    val now = serverLevel.getGameTime
    if (lastPickup.get(player.getUUID).exists(prev => now - prev < PickupCooldownTicks)) return

    val breakEvent = new BlockEvent.BreakEvent(serverLevel, pos, state, player)
    NeoForge.EVENT_BUS.post(breakEvent)
    if (breakEvent.isCanceled) return

    lastPickup.put(player.getUUID, now)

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
