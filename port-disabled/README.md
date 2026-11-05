# Disabled optional integrations

These sources are part of the original Advanced Generators code but are not
compiled in the 1.21.1 NeoForge port yet:

- `net/bdew/generators/integration/mekanism` - Mekanism gas input integration
  written against the 1.20.1 Forge capability API.

JEI, EMI, Jade, and The One Probe integrations are now implemented in the main
source tree against their 1.21.1 APIs. IC2 support is also enabled against the
IC2: Nostalgia API.

To re-enable the remaining disabled integration, move its source tree back under
`src/main/scala`, restore the registration calls in `registries/Machines.scala`,
and port the code to the corresponding NeoForge 1.21.1 capability API.
