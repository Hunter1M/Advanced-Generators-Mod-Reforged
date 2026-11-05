package net.bdew.generators.integration.jade

import net.bdew.generators.integration.create.{BlockKineticConverter, TileKineticConverter}
import snownee.jade.api.{IWailaClientRegistration, IWailaCommonRegistration}

/** Create-only registrations, loaded only when Create is present. */
object JadeCreatePlugin {
  def registerCommon(registration: IWailaCommonRegistration): Unit =
    registration.registerBlockDataProvider(JadeDataProvider, classOf[TileKineticConverter])

  def registerClient(registration: IWailaClientRegistration): Unit =
    registration.registerBlockComponent(JadeClientProvider, classOf[BlockKineticConverter])
}
