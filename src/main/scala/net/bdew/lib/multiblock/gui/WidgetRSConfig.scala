package net.bdew.lib.multiblock.gui

import net.bdew.lib.Text
import net.bdew.lib.gui.widgets.{WidgetButtonIcon, WidgetSubContainer}
import net.bdew.lib.gui.{Point, Rect, Texture}
import net.bdew.lib.misc.RSMode
import net.bdew.lib.multiblock.data.OutputConfigRSControllable
import net.bdew.lib.multiblock.interact.CIOutputFaces
import net.bdew.lib.multiblock.network.{MsgOutputCfgRSMode, MultiblockNetHandler}
import net.minecraft.network.chat.Component

import java.util.Locale

class WidgetRSConfig(te: CIOutputFaces, output: Int, p: Point) extends WidgetSubContainer(new Rect(p, 16, 16)) {
  def cfgOpt: Option[OutputConfigRSControllable] =
    te.outputConfig.get(output).collect { case c: OutputConfigRSControllable => c }

  def cfg: OutputConfigRSControllable = cfgOpt.orNull

  val bt: WidgetButtonIcon = add(new WidgetButtonIcon(Point(0, 0), clicked, te.resources.btBase, te.resources.btHover) {
    override def icon: Texture = cfgOpt.map(c => icons(c.rsMode)).orNull
    override def hover: Component =
      cfgOpt.map(c => Text.translate("bdlib.rsmode." + c.rsMode.toString.toLowerCase(Locale.US))).orNull
    override def mouseClicked(p: Point, button: Int): Boolean =
      cfgOpt.isDefined && super.mouseClicked(p, button)
  })

  val icons = Map(
    RSMode.ALWAYS -> te.resources.btEnabled,
    RSMode.NEVER -> te.resources.btDisabled,
    RSMode.RS_ON -> te.resources.btRsOn,
    RSMode.RS_OFF -> te.resources.btRsOff
  )

  val next = Map(
    RSMode.ALWAYS -> RSMode.RS_ON,
    RSMode.RS_ON -> RSMode.RS_OFF,
    RSMode.RS_OFF -> RSMode.NEVER,
    RSMode.NEVER -> RSMode.ALWAYS
  )

  def clicked(b: WidgetButtonIcon): Unit = {
    cfgOpt.foreach(c => MultiblockNetHandler.sendToServer(MsgOutputCfgRSMode(output, next(c.rsMode))))
  }
}
