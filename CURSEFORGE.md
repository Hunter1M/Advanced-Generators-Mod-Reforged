 Advanced Generators Reforged
 Free-form multiblock power generation for Minecraft 1.21.1 - NeoForge

Advanced Generators Reforged is a modular, free-form multiblock power mod. Instead of building a fixed controller-and-casing structure, you build the machine itself out of functional modules. Add turbines, fuel tanks, capacitors, valves, sensors, and upgrades in any contiguous arrangement, and the controller turns the assembly into a working power plant. Expand it, shrink it, or reconfigure it at any time - no fixed blueprint, and no separate casing block.

This is the Minecraft 1.21.1 / NeoForge 21.1.259+ port of bdew's Advanced Generators. bdlib and the Scala runtime are bundled, so there are no separate library or Scala-loader dependencies. The Scala runtime is shaded under a private package, so it can coexist with Scala provider mods such as Scalable Cat's Force.

---

 Four machines, many ways to build them

 Gas Turbine
Burn liquid fuels (and Mekanism gaseous fuels via the Gas Intake Valve) directly for FE.

- Output scales with the number and tier of Turbine modules: 100 / 150 / 250 / 500 / 1,000 FE/t per module.
- Default fuel efficiency is 110%, rising to 135% with a Fuel/Air Mixer and 185% with a Gas Mix Compressor.
- Fuel Tank modules add 16,000 mB of fuel storage each; the controller has a 1,000 mB internal buffer.
- Power Capacitor modules add 1M / 5M / 25M FE of buffering.
- Six power-output channels by default, with per-face output configuration and redstone modes.
- Plays a looping 3D positional turbine hum when actively holding FE and a player is nearby.

 Steam Turbine
Generate FE from steam with a simulated rotor.

- Accepts the `c:steam`, `neoforge:steam`, and `forge:steam` fluid tags, including the mod's own steam, IC2: Nostalgia steam, superheated steam, and Mekanism steam (via the Gas Intake Valve).
- Turbines spin up over time, carry inertia, and lose speed under load instead of instantly producing maximum power.
- Default maximum speed is 5,000 RPM.
- Default energy density is 2 FE/mB of steam.
- Uses the same five Turbine module tiers as the Gas Turbine and plays ambient 3D turbine audio while powered.

 Syngas Producer
Turn water and carbon into a portable, high-value fuel.

- Heating Chamber modules heat water into steam internally.
- Mixing Chamber modules combine that steam with carbon to produce Syngas.
- Carbon can come from coal, charcoal, coke, logs, planks, dusts, and blocks - different inputs have different carbon values.
- Syngas burns at 1,000 FE/mB in a Gas Turbine, and can be stored in tanks or carried in a Syngas Bucket.
- Item Input and Fluid Output ports make the whole process automatable.

 Heat Exchanger
Move heat between fluids, or use heat to process materials.

- Default recipes turn water into steam and cool lava into obsidian.
- Use it to produce steam for a Steam Turbine, or as a fluid-processing machine.
- Heat Exchanger modules determine maximum heat transfer; internal heat builds up and decays over time.
- Supports item inputs/outputs and selectable fluid outputs.

---

 Energy outputs

Every energy system has its own output block or module. Install only the ones you need.

- FE / RF - Flux Generator
- EU (IC2: Nostalgia, Modern Industrialization, Industrial Recrafted) - Low, Medium, High, Extreme, and Insane Voltage Emitters
- Mekanism Joules & Gas Input - Joules Emitter and Gas Intake Valve
- BuildCraft Community Edition MJ - MJ Emitter
- Electrodynamics Joules - Electrodynamics Joules Emitter
- Create rotation / SU - 4 tiers of Kinetic Converters (Basic, Enhanced, Advanced, and Reinforced)

Conversion ratios, output rates, and voltage behavior are configurable. IC2, Modern Industrialization, Industrial Recrafted, Mekanism, BuildCraft, Electrodynamics, and Create integrations only load when those mods are present; the base mod works without them.

 Create Kinetic Converters (Pending CurseForge Update)

Four progressive tiers of Kinetic Converters turn FE into Create rotation and work both directly attached to a multiblock (drawing FE directly with seamless connected textures) or standalone with any FE cable.

- Basic Kinetic Converter - 4,096 SU @ 256 RPM (100 FE/t)
- Enhanced Kinetic Converter - 16,384 SU @ 256 RPM (400 FE/t)
- Advanced Kinetic Converter - 65,536 SU @ 256 RPM (1,600 FE/t)
- Reinforced Kinetic Converter - 262,144 SU @ 256 RPM (6,400 FE/t)
- All RPM, SU, and FE/t values are configurable.
- Only the two faces along the working axis expose shaft connections; the other four sides are solid casing.
- Use a Universal Wrench or Create wrench to cycle the working axis between Y, Z, and X immediately without save-and-reload.
- If FE runs out, the converter keeps its kinetic network attached and drops stress capacity to zero cleanly.

Pre 1.7.0.4 is a single tier 256SU converter that when updated will autoconvert to Basic Kinetic Converter

 Universal Wrench

- Right-Click: Rotate or configure machines across Create, BuildCraft, IC2: Nostalgia, Mekanism, Forestry, vanilla, and other tech mods.
- Shift + Right-Click: Dismantle / alternate wrench action (including Create `wrench_pickup` and IC2 lossless machine removal).
- Shift + Left-Click: Instantly pick up any Advanced Generators block directly into your inventory (respects land-claim protection).

---

 Automation and control

- JEI and EMI recipe categories - browse turbine fuels (including dynamically discovered BuildCraft and Modern Industrialization fuels and custom config overrides), steam power, syngas conversion, upgrade kits, and heat exchanger heating/cooling recipes directly in either recipe viewer.
- Jade and The One Probe overlays - inspect controller output, fuel/steam levels, energy storage, turbine speed, heat exchange data, and module connection status while looking at a block.
- Redstone Control Module - enable on signal or disable on signal, with machine-specific actions such as fuel use, steam use, energy generation, heat exchange, water heating, and syngas mixing.
- Sensor Module - emits redstone based on tank fill levels, internal heat, turbine speed, power generation, and other machine conditions. Thresholds are configurable.
- Item Input Port / Item Output Port - automate carbon inputs and item byproducts.
- Fluid Intake Valve / Gas Intake Valve / Fluid Output Valve - pipe liquid fuels, Mekanism chemicals/gases, water, steam, syngas, and hot/cold fluids in and out.
- Per-face output configuration - choose which faces output and set independent redstone modes.
- Controller GUI - live production, fuel/steam consumption, efficiency, RPM, internal heat, tank levels, and output configuration. Buffers can be cleared from the GUI.

---

 Upgrades

Upgrades are installed in place with an upgrade kit - no need to break the machine.

- Turbine modules - Basic, Enhanced, Advanced, Reinforced, and Composite tiers.
- Power Capacitors - Basic, Advanced, and High Density tiers.
- Fuel/Air Mixer - raises gas-turbine fuel efficiency to 135%.
- Gas Mix Compressor - raises it to 185%; requires a Fuel/Air Mixer.
- Turbine Upgrade Kits - upgrade turbine modules to tiers 2-5.
- Capacitor Upgrade Kits - upgrade capacitor modules to tiers 2-3.

Recipes adapt to available metals, including steel, invar, electrum, signalum, enderium, and IC2 materials when those mods are installed.

---

 Fuel support

Advanced Generators Reforged ships with 74 built-in fuel recipes, loaded as datapack recipes with per-mod conditions, plus automatic runtime fuel discovery from Modern Industrialization and BuildCraft Community Edition fuel registries. Supported fluids include:

- Advanced Generators Reforged - Syngas
- BuildCraft Community Edition - oil, heavy oil, dense oil, distilled oil, oil residue, and the full range of gaseous, light, dense, mixed-light, mixed-heavy, hot, and searing fuels (20 static entries + runtime BuildCraft fuel registry discovery)
- Modern Industrialization - automatic runtime discovery for all fuels registered in MI's `FluidFuel` datamap
- IC2: Nostalgia - biogas, biomass, creosote, hydrogen
- Industrial Recrafted - bio fuel
- Mekanism - ethene, hydrogen (liquid or piped directly as gases via the Gas Intake Valve)
- Electrodynamics - ethanol, hydrogen, polyethylene
- Thermal - refined fuel
- EnderIO - hootch, fire water, rocket fuel
- Forestry - biomass, ethanol, seed oil, short mead
- Immersive Engineering - biodiesel, high-power biodiesel, ethanol, creosote, plant oil
- Immersive Petroleum - crude oil, diesel, sulfur diesel, gasoline, kerosene, naphtha, napalm, benzol, petroleum gas
- TFMG - butane, creosote, crude oil, diesel, ethylene, furnace gas, gasoline, heavy oil, hydrogen, kerosene, liquid asphalt, LPG, lubrication oil, napalm, naphtha, propane, propylene
- Ad Astra - cryo fuel, fuel, hydrogen, oil

Fuel values range from 80 FE/mB for hydrogen to 11,260 FE/mB for ethene, so fuel choice and processing chains matter.

 Add your own fuels

Any fluid or fluid tag can be added through the `[Fuels]` section of `config/advgenerators-common.toml`:

```toml
[Fuels]
     Global multiplier applied to every fuel value
    Multiplier = 1.0
     "fluid_id=fe_per_mb" or "fluid_tag=fe_per_mb"
    FuelValues = [
        "minecraft:lava=200",
        "c:fuel_light=3000"
    ]
```

Config entries override matching datapack recipes. Fuel recipes can also be added as datapack JSON using the `advgenerators:liquid_fuel` recipe type.

---

 Items and blocks

 Controllers
- Gas Turbine Controller - liquid-fuel power generation
- Steam Turbine Controller - steam power generation with rotor inertia
- Syngas Producer Controller - water + carbon -> syngas
- Heat Exchanger Controller - heat transfer and fluid processing

 Multiblock modules
- Turbines - Basic, Enhanced, Advanced, Reinforced, Composite
- Storage - Fuel Tank; Basic, Advanced, and High Density Power Capacitor
- I/O - Fluid Intake Valve, Gas Intake Valve (Mekanism), Fluid Output Valve, Item Input Port, Item Output Port
- Machine parts - Heating Chamber, Mixing Chamber, Heat Exchanger
- Control - Redstone Control Module, Sensor Module
- Efficiency - Fuel/Air Mixer, Gas Mix Compressor
- Power outputs - Flux Generator; Low/Medium/High/Extreme/Insane Voltage Emitters; Joules Emitter; MJ Emitter; Electrodynamics Joules Emitter; Basic, Enhanced, Advanced, and Reinforced Kinetic Converters

 Tools, crafting components, and upgrades
- Universal Wrench - cross-mod wrench + Shift + Left-Click instant pickup for any Advanced Generators block
- Iron Frame, Iron Tubing, Redstone-Iron Wiring, Control Circuit, Power IO Module, Pressure Valve, Advanced Pressure Valve, Turbine Blade
- Basic, Enhanced, Advanced, Reinforced, and Composite Turbine Rotors
- Upgrade Kit
- Turbine Upgrade Kits (tiers 2-5)
- Capacitor Upgrade Kits (tiers 2-3)
- Steam Bucket, Syngas Bucket

---

 Getting started

1. Craft the iron components: Iron Frame, Iron Tubing, Redstone-Iron Wiring, and a Control Circuit.
2. Craft a controller and a set of modules.
3. Place the controller. Attach modules directly adjacent to it - the controller adopts modules placed before or after it.
4. Build a working machine:
   - Gas Turbine: at least one Turbine module, a way to feed fuel (a Fluid Intake Valve is recommended), and a power output.
   - Steam Turbine: at least one Turbine module, a steam input, and a power output.
   - Syngas Producer: at least one Mixing Chamber, water input, carbon input, and a syngas output.
   - Heat Exchanger: at least one Heat Exchanger module, plus fluid/item inputs and outputs.
5. Right-click the controller to open its GUI, configure outputs, and connect redstone.

There is no required rectangular shape or casing. Any contiguous group of modules connected to the controller is a valid machine, provided its required modules are present and the per-module limits in the config are respected.

---

 Configuration

The common config file is created at `config/advgenerators-common.toml`. It includes sections for:

- `[TurbineFuel]` - turbine output, fuel capacity, energy capacity, and efficiency
- `[TurbineSteam]` - RPM, inertia, drag, steam energy density, and internal capacity
- `[SyngasProducer]` - heat, carbon/steam ratios, and chamber throughput
- `[HeatExchanger]` - heat capacity, transfer, and decay
- `[Modules]` - turbine, capacitor, fuel tank, and heat exchanger module stats
- `[Fuels]` - global fuel multiplier and custom/overriding fuel values
- `[Integration]` - EU, Joules, MJ, Electrodynamics, and Create conversion settings

Machine structure limits (how many of each module can connect) are configured per controller under the machine's own config section.

---

 Requirements and compatibility

- Minecraft: 1.21.1
- NeoForge: 21.1.259 or newer
- Java: 21
- No hard dependencies. Scala is bundled with the mod.

Optional integrations:

- IC2: Nostalgia - EU output and steam compatibility
- Modern Industrialization - EU output and dynamic fuel discovery
- Industrial Recrafted - EU output and Bio Fuel support
- Mekanism - Joules output and Gas Intake Valve
- BuildCraft Community Edition - MJ output and static + dynamic fuel support
- Create - 4-tier FE-to-rotation Kinetic Converters (inline multiblock or standalone) and Universal Wrench support
- Electrodynamics - Joules output
- JEI - recipe categories
- EMI - recipe categories
- Jade - block tooltip overlay
- The One Probe - block tooltip overlay
- Scalable Cat's Force / `kotori_scala` - compatible; the bundled Scala runtime is relocated so it does not collide with the external Scala provider

The base machines and FE output work without any of these installed.

---

 Credits

Original Advanced Generators by bdew, licensed under the MIT License.

Minecraft 1.21.1 / NeoForge port maintained by Hunter1M. bdlib is embedded with the mod.

CurseForge project ID: 1770293.

You are welcome to include Advanced Generators Reforged in modpacks.
