package net.bdew.generators.integration.create

import net.bdew.generators.registries.Blocks
import net.bdew.lib.Text.pimpTextComponent
import net.bdew.lib.items.TooltipBlockItem
import net.bdew.lib.{DecFormat, Text}
import net.minecraft.network.chat.Component
import net.minecraft.world.item.{BlockItem, ItemStack, TooltipFlag}
import net.minecraft.world.level.Level

class BlockItemKineticConverter(block: BlockKineticConverter) extends BlockItem(block, Blocks.defaultItemProps) with TooltipBlockItem {
  override def getTooltip(stack: ItemStack, world: Level, flags: TooltipFlag): List[Component] = List(
    Text.translate("advgenerators.tooltip.kinetic_converter"),
    Text.translate("advgenerators.tooltip.kinetic_converter.stress",
      Text.string(s"${DecFormat.round(block.cfg.stressCapacity())} SU").setColor(Text.Color.YELLOW),
      Text.string(s"${block.cfg.speed()} RPM").setColor(Text.Color.YELLOW)
    ),
    Text.translate("advgenerators.tooltip.kinetic_converter.consume",
      Text.energyPerTick(block.cfg.fePerTick()).setColor(Text.Color.YELLOW)
    )
  )
}
