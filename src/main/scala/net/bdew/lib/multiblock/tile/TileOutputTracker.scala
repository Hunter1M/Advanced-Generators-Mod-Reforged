package net.bdew.lib.multiblock.tile

import net.bdew.lib.Misc
import net.bdew.lib.block.BlockFace
import net.bdew.lib.multiblock.data.OutputConfig
import net.minecraft.core.Direction

class TileOutputTracker[T <: OutputConfig](te: TileOutput[T], updateConfig: (T, Float) => Unit) {
  private val directions = Direction.values()
  // te.getBlockPos is fixed for the lifetime of the block entity.
  private val faces = directions.map(side => BlockFace(te.getBlockPos, side))

  // Ordinal-indexed primitive accumulator avoids one immutable Map allocation per track().
  private val outThisTick = new Array[Float](6)

  def track(side: Direction, amount: Float): Unit =
    outThisTick(side.ordinal()) += amount

  te.serverTick.listen(() => {
    te.getCore foreach { core =>
      var updated = false
      for {
        i <- directions.indices
        oNum <- core.outputFaces.get(faces(i))
        cfgGen <- core.outputConfig.get(oNum)
        cfg <- Misc.asInstanceOpt(cfgGen, te.outputConfigType)
      } {
        updateConfig(cfg, outThisTick(directions(i).ordinal()))
        updated = true
      }
      if (updated) {
        core.outputConfig.updated()
        java.util.Arrays.fill(outThisTick, 0f)
      }
    }
  })
}
