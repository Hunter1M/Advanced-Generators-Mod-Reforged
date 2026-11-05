package net.bdew.generators.integration.jade

import net.bdew.generators.Generators
import net.bdew.generators.integration.create.CreateIntegration
import net.bdew.generators.integration.tooltip.MachineTooltip
import net.bdew.lib.BdLib
import net.bdew.lib.multiblock.block.{BlockController, BlockModule}
import net.bdew.lib.tile.TileExtended
import net.minecraft.nbt.{CompoundTag, ListTag, StringTag, Tag}
import net.minecraft.network.chat.Component
import snownee.jade.api.config.IPluginConfig
import snownee.jade.api.{BlockAccessor, IComponentProvider, IServerDataProvider, ITooltip, IWailaClientRegistration, IWailaCommonRegistration, IWailaPlugin, WailaPlugin}

@WailaPlugin("advgenerators")
class JadePlugin extends IWailaPlugin {
  override def register(registration: IWailaCommonRegistration): Unit = {
    registration.registerBlockDataProvider(JadeDataProvider, classOf[TileExtended])
    if (CreateIntegration.isAvailable)
      JadeCreatePlugin.registerCommon(registration)
  }

  override def registerClient(registration: IWailaClientRegistration): Unit = {
    BdLib.logInfo("Jade loaded, registering tooltip provider")
    registration.registerBlockComponent(JadeClientProvider, classOf[BlockController[_]])
    registration.registerBlockComponent(JadeClientProvider, classOf[BlockModule[_]])
    if (CreateIntegration.isAvailable)
      JadeCreatePlugin.registerClient(registration)
  }
}

object JadeDataProvider extends IServerDataProvider[BlockAccessor] {
  override def getUid = Generators.rl("jade_data")
  override def shouldRequestData(accessor: BlockAccessor): Boolean = true

  override def appendServerData(tag: CompoundTag, accessor: BlockAccessor): Unit = {
    val lines = Option(accessor.getBlockEntity).map(MachineTooltip.lines).getOrElse(Nil)
    if (lines.nonEmpty) {
      val list = new ListTag
      val registries = accessor.getLevel.registryAccess()
      lines.foreach(line => list.add(StringTag.valueOf(Component.Serializer.toJson(line, registries))))
      tag.put("advgenerators_lines", list)
    }
  }
}

object JadeClientProvider extends IComponentProvider[BlockAccessor] {
  override def getUid = Generators.rl("jade_client")

  override def appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig): Unit = {
    val data = accessor.getServerData
    if (data != null && data.contains("advgenerators_lines", Tag.TAG_LIST)) {
      val lines = data.getList("advgenerators_lines", Tag.TAG_STRING)
      val registries = accessor.getLevel.registryAccess()
      for (i <- 0 until lines.size()) {
        val line = Component.Serializer.fromJson(lines.getString(i), registries)
        if (line != null) tooltip.add(line)
      }
    }
  }
}
