package net.bdew.generators.items

import net.bdew.generators.modules.{BaseController, BaseModule}
import net.bdew.generators.recipes.UpgradeRecipe
import net.bdew.generators.registries.{Items, Recipes}
import net.bdew.lib.PimpVanilla.pimpBlockReader
import net.bdew.lib.multiblock.tile.TileController
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.{SoundEvents, SoundSource}
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.item.{Item, ItemStack}
import net.minecraft.world.level.Level
import net.minecraft.core.registries.BuiltInRegistries
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.level.BlockEvent
import org.apache.logging.log4j.{LogManager, Logger}

class UpgradeKit extends Item(Items.upgradeKitProps) {
  val log: Logger = LogManager.getLogger

  def findCore(pos: BlockPos, world: Level): Option[TileController] = {
    world.getBlockState(pos).getBlock match {
      case x: BaseModule[_] => x.getTE(world, pos).getCore
      case x: BaseController[_] => Some(x.getTE(world, pos))
      case _ => None
    }
  }

  def findBlockToUpgrade(pos: BlockPos, world: Level, recipe: UpgradeRecipe): Option[BlockPos] = {
    if (world.getBlockState(pos).getBlock == recipe.from)
      Some(pos)
    else
      findCore(pos, world).flatMap(core =>
        core.getModulePositions(recipe.from).find(p => world.isLoaded(p)))
  }


  override def onItemUseFirst(stack: ItemStack, ctx: UseOnContext): InteractionResult = {
    val pos = ctx.getClickedPos
    val world = ctx.getLevel

    val player = Option(ctx.getPlayer)
    if (player.exists(_.isCrouching)) return InteractionResult.PASS
    if (!player.exists(_.mayBuild())) return InteractionResult.PASS

    val recipe = Recipes.upgrade.from(world.getRecipeManager).find(_.item == this).getOrElse({
      log.warn(s"No upgrade recipe found for ${BuiltInRegistries.ITEM.getKey(this)}")
      return InteractionResult.FAIL
    })

    val target = findBlockToUpgrade(pos, world, recipe).getOrElse(return InteractionResult.PASS)
    if (!world.isLoaded(target)) return InteractionResult.PASS

    if (world.isClientSide) return InteractionResult.SUCCESS

    val serverPlayer = player.get
    if (!world.mayInteract(serverPlayer, target)) return InteractionResult.PASS

    val breakEvent = new BlockEvent.BreakEvent(
      world.asInstanceOf[ServerLevel], target, world.getBlockState(target), serverPlayer)
    NeoForge.EVENT_BUS.post(breakEvent)
    if (breakEvent.isCanceled) return InteractionResult.PASS

    val oldTile = recipe.from.getTE(world, target)
    val oldConnected = oldTile.connected.value.filter(p => world.isLoaded(p))
    val controllerOpt = oldConnected.flatMap(p => world.getTileSafe[TileController](p))
    val previousRevalidate = controllerOpt.map(_.revalidateOnNextTick)

    // Replace block without triggering neighbor updates yet so modules bridged
    // through this position are never stranded while upgrading.
    oldTile.connected.unset()
    controllerOpt.foreach(c => c.acceptNewModules = false)
    val replaced = world.setBlock(target, recipe.to.defaultBlockState, 2)
    controllerOpt.foreach(c => c.acceptNewModules = true)

    if (!replaced) {
      oldConnected.foreach(oldTile.connected.set)
      return InteractionResult.FAIL
    }

    val newTile = recipe.to.getTE(world, target)

    controllerOpt.foreach { controller =>
      newTile.connect(controller)
      // Do not erase a validation already queued by a previous structural change.
      controller.revalidateOnNextTick = previousRevalidate.getOrElse(false)
      controller.modulesChanged = true
    }

    world.blockUpdated(target, recipe.to)
    val newState = world.getBlockState(target)
    world.sendBlockUpdated(target, newState, newState, 3)

    world.playSound(null, pos, SoundEvents.METAL_PLACE, player.map(_.getSoundSource).getOrElse(SoundSource.BLOCKS), 1, 1)

    if (!player.exists(_.getAbilities.instabuild)) {
      stack.shrink(1)
    }

    InteractionResult.CONSUME
  }
}
