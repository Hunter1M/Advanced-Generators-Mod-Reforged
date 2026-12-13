package net.bdew.generators.items.wrench

import net.bdew.generators.Generators
import net.bdew.lib.Text
import net.bdew.lib.block.WrenchableBlock
import net.minecraft.ChatFormatting
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.{BlockPos, Direction}
import net.minecraft.network.chat.Component
import net.minecraft.sounds.{SoundEvents, SoundSource}
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.item.{Item, ItemStack, TooltipFlag}
import net.minecraft.world.level.block._
import net.minecraft.world.level.block.piston.{MovingPistonBlock, PistonHeadBlock}
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.{BlockStateProperties, ChestType}
import net.minecraft.world.level.{Level, LevelReader}
import net.neoforged.fml.ModList

import java.util

class UniversalWrench extends Item(new Item.Properties().stacksTo(1)) {

  override def doesSneakBypassUse(stack: ItemStack, level: LevelReader, pos: BlockPos, player: Player): Boolean =
    // Only blocks whose own useItemOn handles wrenches should pre-empt item use while
    // sneaking. Returning true globally made shift-click open vanilla containers, IC2
    // machine GUIs and toggle repeaters/levers instead of running the wrench hooks.
    level.getBlockState(pos).getBlock.isInstanceOf[WrenchableBlock]

  override def canAttackBlock(state: BlockState, level: Level, pos: BlockPos, player: Player): Boolean = {
    if (player != null && player.isShiftKeyDown && UniversalWrench.isAdvGeneratorsBlock(state)) {
      false
    } else {
      super.canAttackBlock(state, level, pos, player)
    }
  }

  override def useOn(ctx: UseOnContext): InteractionResult = {
    val player = ctx.getPlayer
    if (player == null || !player.mayBuild()) return InteractionResult.PASS

    // 1. Optional Create IWrenchable / wrench_pickup integration
    if (ModList.get().isLoaded("create")) {
      val createRes = CreateWrenchHook.useOn(ctx)
      if (createRes != InteractionResult.PASS) return createRes
    }

    // 2. Optional IC2: Nostalgia IWrenchAble integration
    if (ModList.get().isLoaded("ic2")) {
      val ic2Res = IC2WrenchHook.useOn(ctx)
      if (ic2Res != InteractionResult.PASS) return ic2Res
    }

    // 3. Universal rotation fallback for vanilla and modded blocks (Forestry, etc.)
    //    that did not already consume the click via wrench tags.
    tryGenericRotate(ctx)
  }

  private def tryGenericRotate(ctx: UseOnContext): InteractionResult = {
    val level = ctx.getLevel
    val pos = ctx.getClickedPos
    val state = level.getBlockState(pos)
    val player = ctx.getPlayer
    val sneaking = player != null && player.isShiftKeyDown

    if (player != null && !level.mayInteract(player, pos)) return InteractionResult.PASS
    if (!UniversalWrench.canGenericallyRotate(state)) return InteractionResult.PASS

    // Wall-mounted blocks can reject one orientation in a corner; keep stepping until a
    // valid orientation is found instead of leaving the block unrotatable.
    var candidate = state
    var rotated: BlockState = null
    var steps = 0
    while (steps < 4 && rotated == null) {
      UniversalWrench.computeRotatedState(candidate, level, pos, sneaking) match {
        case Some(next) if next != candidate =>
          if (next.canSurvive(level, pos)) rotated = next
          else candidate = next
        case _ => return InteractionResult.PASS
      }
      steps += 1
    }

    if (rotated == null) return InteractionResult.PASS
    if (!level.isClientSide) {
      level.setBlock(pos, rotated, Block.UPDATE_ALL)
      level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.45F, 1.45F)
    }
    InteractionResult.sidedSuccess(level.isClientSide)
  }

  override def appendHoverText(stack: ItemStack, context: Item.TooltipContext, tooltip: util.List[Component], flag: TooltipFlag): Unit = {
    tooltip.add(Text.translate("advgenerators.tooltip.wrench.right_click").withStyle(ChatFormatting.GRAY))
    tooltip.add(Text.translate("advgenerators.tooltip.wrench.shift_right_click").withStyle(ChatFormatting.GRAY))
    tooltip.add(Text.translate("advgenerators.tooltip.wrench.shift_left_click").withStyle(ChatFormatting.AQUA))
    super.appendHoverText(stack, context, tooltip, flag)
  }
}

object UniversalWrench {
  private val hopperDirections: Array[Direction] = Array(
    Direction.DOWN, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
  )

  def isAdvGeneratorsBlock(state: BlockState): Boolean = {
    val key = BuiltInRegistries.BLOCK.getKey(state.getBlock)
    key != null && key.getNamespace == Generators.ModId
  }

  def canGenericallyRotate(state: BlockState): Boolean = {
    val block = state.getBlock
    if (block.isInstanceOf[BedBlock] ||
      block.isInstanceOf[DoorBlock] ||
      block.isInstanceOf[DoublePlantBlock] ||
      block.isInstanceOf[EndPortalFrameBlock] ||
      block.isInstanceOf[NetherPortalBlock] ||
      block.isInstanceOf[AttachedStemBlock] ||
      block.isInstanceOf[PistonHeadBlock] ||
      block.isInstanceOf[MovingPistonBlock] ||
      block.isInstanceOf[GameMasterBlock]) {
      return false
    }
    if (state.hasProperty(BlockStateProperties.EXTENDED) && state.getValue(BlockStateProperties.EXTENDED)) {
      return false
    }
    if (state.hasProperty(BlockStateProperties.CHEST_TYPE) && state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE) {
      return false
    }
    true
  }

  def computeRotatedState(state: BlockState, level: Level, pos: BlockPos, reverse: Boolean): Option[BlockState] = {
    if (state.hasProperty(BlockStateProperties.FACING)) {
      val current = state.getValue(BlockStateProperties.FACING)
      val dirs = Direction.values()
      val idx = dirs.indexOf(current)
      val nextIdx = if (reverse) (idx + dirs.length - 1) % dirs.length else (idx + 1) % dirs.length
      Some(state.setValue(BlockStateProperties.FACING, dirs(nextIdx)))
    } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
      val rot = if (reverse) Rotation.COUNTERCLOCKWISE_90 else Rotation.CLOCKWISE_90
      Some(state.rotate(level, pos, rot))
    } else if (state.hasProperty(BlockStateProperties.AXIS)) {
      val nextAxis = state.getValue(BlockStateProperties.AXIS) match {
        case Direction.Axis.X => if (reverse) Direction.Axis.Z else Direction.Axis.Y
        case Direction.Axis.Y => if (reverse) Direction.Axis.X else Direction.Axis.Z
        case Direction.Axis.Z => if (reverse) Direction.Axis.Y else Direction.Axis.X
      }
      Some(state.setValue(BlockStateProperties.AXIS, nextAxis))
    } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
      val nextAxis = state.getValue(BlockStateProperties.HORIZONTAL_AXIS) match {
        case Direction.Axis.X => Direction.Axis.Z
        case _ => Direction.Axis.X
      }
      Some(state.setValue(BlockStateProperties.HORIZONTAL_AXIS, nextAxis))
    } else if (state.hasProperty(BlockStateProperties.FACING_HOPPER)) {
      val current = state.getValue(BlockStateProperties.FACING_HOPPER)
      val idx = hopperDirections.indexOf(current)
      if (idx >= 0) {
        val nextIdx = if (reverse) (idx + hopperDirections.length - 1) % hopperDirections.length else (idx + 1) % hopperDirections.length
        Some(state.setValue(BlockStateProperties.FACING_HOPPER, hopperDirections(nextIdx)))
      } else None
    } else if (state.hasProperty(BlockStateProperties.ROTATION_16)) {
      val current = state.getValue(BlockStateProperties.ROTATION_16)
      val next = if (reverse) (current + 15) % 16 else (current + 1) % 16
      Some(state.setValue(BlockStateProperties.ROTATION_16, Integer.valueOf(next)))
    } else {
      None
    }
  }
}
