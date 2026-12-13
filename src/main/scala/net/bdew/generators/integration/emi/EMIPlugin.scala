package net.bdew.generators.integration.emi

import dev.emi.emi.api.{EmiEntrypoint, EmiPlugin, EmiRegistry}
import dev.emi.emi.api.stack.{EmiIngredient, EmiStack}
import net.bdew.generators.Generators
import net.bdew.generators.config.{Config, TurbineFuelRegistry}
import net.bdew.generators.recipes.ExchangerRecipe
import net.bdew.generators.registries.{Fluids, Items, Machines, Recipes}
import net.bdew.lib.{BdLib, Text}
import net.bdew.lib.misc.Taggable
import net.bdew.lib.recipes.{MixedIngredient, ResourceOutput}
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.level.material.Fluid

import scala.jdk.CollectionConverters._

@EmiEntrypoint
class EMIPlugin extends EmiPlugin {
  BdLib.logInfo("EMI plugin discovered")
  override def register(registry: EmiRegistry): Unit = EMIPlugin.register(registry)
}

object EMIPlugin {
  private val fuelIcon = EmiStack.of(Machines.controllerFuelTurbine.item.get())
  private val steamIcon = EmiStack.of(Machines.controllerSteamTurbine.item.get())
  private val syngasIcon = EmiStack.of(Machines.controllerSyngas.item.get())
  private val upgradeIcon = EmiStack.of(Items.upgradeKit.get())
  private val exchangerIcon = EmiStack.of(Machines.controllerExchanger.item.get())

  private val fuelCategory = new AgEmiCategory(Generators.rl("turbine_fuels"), fuelIcon, "advgenerators.recipe.turbine_fuels")
  private val steamCategory = new AgEmiCategory(Generators.rl("turbine_steam"), steamIcon, "advgenerators.recipe.turbine_steam")
  private val syngasCategory = new AgEmiCategory(Generators.rl("syngas_conversion"), syngasIcon, "advgenerators.recipe.syngas_conversion")
  private val upgradeCategory = new AgEmiCategory(Generators.rl("upgrade"), upgradeIcon, "advgenerators.recipe.upgrade")
  private val exchangerHeatingCategory = new AgEmiCategory(Generators.rl("exchanger_heating"), exchangerIcon, "advgenerators.recipe.exchanger.heating")
  private val exchangerCoolingCategory = new AgEmiCategory(Generators.rl("exchanger_cooling"), exchangerIcon, "advgenerators.recipe.exchanger.cooling")

  private def fluidIngredient(fluids: Iterable[Fluid], amount: Long): Option[EmiIngredient] = {
    val stacks: List[EmiIngredient] = fluids.toList.map(f => EmiStack.of(f, amount).asInstanceOf[EmiIngredient])
    if (stacks.isEmpty) None else Some(EmiIngredient.of(stacks.asJava))
  }

  private def itemIngredient(ingredient: Ingredient): EmiIngredient =
    EmiIngredient.of(ingredient)

  private def inputSlot(input: MixedIngredient, x: Int, y: Int): Option[EmiSlot] = input match {
    case MixedIngredient.Fluid(ingredient) =>
      fluidIngredient(ingredient.fluids, 1000).map(EmiSlot(_, x, y))
    case MixedIngredient.Item(ingredient) =>
      Some(EmiSlot(itemIngredient(ingredient), x, y))
  }

  private def outputSlot(output: ResourceOutput, amount: Double, x: Int, y: Int): Option[EmiSlot] = output match {
    case ResourceOutput.FluidOutput(fluid) =>
      Some(EmiSlot(EmiStack.of(fluid, Math.max(1, Math.round(amount).toInt)), x, y))
    case ResourceOutput.ItemOutput(item) =>
      Some(EmiSlot(EmiStack.of(new ItemStack(item, Math.max(1, Math.round(amount).toInt))), x, y))
  }

  private def exchangerInputAmount(input: MixedIngredient): Double = input match {
    case _: MixedIngredient.Fluid => 1000D
    case _: MixedIngredient.Item => 1D
  }

  private def exchangerAmount(recipe: ExchangerRecipe): Double = {
    if (recipe.inPerHU <= 0) return 0
    exchangerInputAmount(recipe.input) / recipe.inPerHU * recipe.outPerHU
  }

  private def exchangerHuText(recipe: ExchangerRecipe): List[EmiText] =
    if (recipe.inPerHU > 0)
      List(EmiText(Text.amount(exchangerInputAmount(recipe.input) / recipe.inPerHU, "hu"), 30, 50))
    else
      Nil

  private def addFuelRecipes(registry: EmiRegistry): Unit = {
    val manager = registry.getRecipeManager
    val datapack = Recipes.liquidFuel.from(manager).toList
    var index = 0
    datapack.foreach { recipe =>
      recipe.input.fluids.toList.groupBy(TurbineFuelRegistry.getFuelValue).foreach {
        case (effective, fluids) if effective > 0F && fluids.nonEmpty =>
          fluidIngredient(fluids, 1000).foreach { ingredient =>
            registry.addRecipe(new SimpleEmiRecipe(
              fuelCategory,
              Generators.rl(s"emi/turbine_fuel/$index"),
              List(EmiSlot(ingredient, 4, 4)),
              Nil,
              List(EmiText(Text.energy(effective * 1000), 30, 24)),
              List(fuelIcon.asInstanceOf[EmiIngredient])
            ))
            index += 1
          }
        case _ =>
      }
    }
    TurbineFuelRegistry.discoveredExtraFuels(datapack).foreach { case (fluid, fePerMb) =>
      fluidIngredient(List(fluid), 1000).foreach { ingredient =>
        registry.addRecipe(new SimpleEmiRecipe(
          fuelCategory,
          Generators.rl(s"emi/turbine_fuel/$index"),
          List(EmiSlot(ingredient, 4, 4)),
          Nil,
          List(EmiText(Text.energy(fePerMb * 1000), 30, 24)),
          List(fuelIcon.asInstanceOf[EmiIngredient])
        ))
        index += 1
      }
    }
  }

  private def addSteamRecipe(registry: EmiRegistry): Unit = {
    fluidIngredient(Taggable[Fluid].resolve(Fluids.steamTag), 1000).foreach { ingredient =>
      registry.addRecipe(new SimpleEmiRecipe(
        steamCategory,
        Generators.rl("emi/turbine_steam/0"),
        List(EmiSlot(ingredient, 4, 4)),
        Nil,
        List(EmiText(Text.energy(Config.SteamTurbine.steamEnergyDensity() * 1000), 30, 24)),
        List(steamIcon.asInstanceOf[EmiIngredient])
      ))
    }
  }

  private def addSyngasRecipes(registry: EmiRegistry): Unit = {
    val manager = registry.getRecipeManager
    Recipes.carbonSource.from(manager).zipWithIndex.foreach { case (recipe, index) =>
      val syngas = Math.max(1, (recipe.carbonValue / Config.SyngasProducer.carbonPerMBSyngas()).toInt)
      registry.addRecipe(new SimpleEmiRecipe(
        syngasCategory,
        Generators.rl(s"emi/syngas/$index"),
        List(EmiSlot(itemIngredient(recipe.ingredient), 4, 22)),
        List(EmiSlot(EmiStack.of(Fluids.syngas.source.get(), syngas), 76, 4)),
        List(EmiText(Text.amount(recipe.carbonValue, "carbon"), 30, 24)),
        List(syngasIcon.asInstanceOf[EmiIngredient])
      ))
    }
  }

  private def addUpgradeRecipes(registry: EmiRegistry): Unit = {
    val manager = registry.getRecipeManager
    Recipes.upgrade.from(manager).zipWithIndex.foreach { case (recipe, index) =>
      registry.addRecipe(new SimpleEmiRecipe(
        upgradeCategory,
        Generators.rl(s"emi/upgrade/$index"),
        List(
          EmiSlot(EmiStack.of(new ItemStack(recipe.from)), 4, 22),
          EmiSlot(EmiStack.of(new ItemStack(recipe.item)), 30, 22)
        ),
        List(EmiSlot(EmiStack.of(new ItemStack(recipe.to)), 82, 22)),
        Nil,
        List(upgradeIcon.asInstanceOf[EmiIngredient])
      ))
    }
  }

  private def addExchangerRecipes(registry: EmiRegistry): Unit = {
    val manager = registry.getRecipeManager
    Recipes.exchangerHeating.from(manager).zipWithIndex.foreach { case (recipe, index) =>
      val inputs = inputSlot(recipe.input, 4, 4).toList
      val outputs = outputSlot(recipe.output, exchangerAmount(recipe), 80, 4).toList
      if (inputs.nonEmpty && outputs.nonEmpty)
        registry.addRecipe(new SimpleEmiRecipe(
          exchangerHeatingCategory,
          Generators.rl(s"emi/exchanger_heating/$index"),
          inputs, outputs,
          exchangerHuText(recipe),
          List(exchangerIcon.asInstanceOf[EmiIngredient])
        ))
    }
    Recipes.exchangerCooling.from(manager).zipWithIndex.foreach { case (recipe, index) =>
      val inputs = inputSlot(recipe.input, 4, 4).toList
      val outputs = outputSlot(recipe.output, exchangerAmount(recipe), 80, 4).toList
      if (inputs.nonEmpty && outputs.nonEmpty)
        registry.addRecipe(new SimpleEmiRecipe(
          exchangerCoolingCategory,
          Generators.rl(s"emi/exchanger_cooling/$index"),
          inputs, outputs,
          exchangerHuText(recipe),
          List(exchangerIcon.asInstanceOf[EmiIngredient])
        ))
    }
  }

  def register(registry: EmiRegistry): Unit = {
    BdLib.logInfo("EMI loaded, registering recipe categories")
    registry.addCategory(fuelCategory)
    registry.addCategory(steamCategory)
    registry.addCategory(syngasCategory)
    registry.addCategory(upgradeCategory)
    registry.addCategory(exchangerHeatingCategory)
    registry.addCategory(exchangerCoolingCategory)

    registry.addWorkstation(fuelCategory, fuelIcon)
    registry.addWorkstation(steamCategory, steamIcon)
    registry.addWorkstation(syngasCategory, syngasIcon)
    registry.addWorkstation(upgradeCategory, upgradeIcon)
    registry.addWorkstation(exchangerHeatingCategory, exchangerIcon)
    registry.addWorkstation(exchangerCoolingCategory, exchangerIcon)

    addFuelRecipes(registry)
    addSteamRecipe(registry)
    addSyngasRecipes(registry)
    addUpgradeRecipes(registry)
    addExchangerRecipes(registry)
  }
}
