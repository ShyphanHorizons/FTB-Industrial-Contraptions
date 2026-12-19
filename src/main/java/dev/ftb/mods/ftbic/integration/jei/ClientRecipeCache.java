package dev.ftb.mods.ftbic.integration.jei;

import dev.ftb.mods.ftbic.FTBIC;
import dev.ftb.mods.ftbic.FTBICConfig;
import dev.ftb.mods.ftbic.recipe.AntimatterBoostRecipe;
import dev.ftb.mods.ftbic.recipe.BasicGeneratorFuelRecipe;
import dev.ftb.mods.ftbic.recipe.FTBICRecipes;
import dev.ftb.mods.ftbic.recipe.MachineRecipe;
import dev.ftb.mods.ftbic.util.IngredientWithCount;
import dev.ftb.mods.ftbic.util.StackWithChance;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ClientRecipeCache {
	private static IJeiRuntime runtime;
	private static final Map<RecipeType<?>, List<Object>> CACHE = new HashMap<>();
	private static final RecipeType<MachineRecipe> FTBIC_SMELTING =
			RecipeType.create(FTBIC.MOD_ID, "smelting", MachineRecipe.class);

	public static synchronized void setRuntime(IJeiRuntime jeiRuntime) {
		runtime = jeiRuntime;
		pushToJei();
	}

	public static synchronized void clearRuntime() {
		runtime = null;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static synchronized void applySyncedRecipes(List<RecipeHolder<?>> recipes) {
		CACHE.clear();
		double baseTicks = FTBICConfig.MACHINES.MACHINE_RECIPE_BASE_TICKS.get();
		for (RecipeHolder<?> holder : recipes) {
			Recipe<?> recipe = holder.value();
			if (recipe instanceof SmeltingRecipe smelting) {
				var level = Minecraft.getInstance().level;
				if (level == null || smelting.getIngredients().isEmpty()) continue;
				ItemStack result = smelting.getResultItem(level.registryAccess());
				if (result.isEmpty()) continue;
				MachineRecipe machineRecipe = new MachineRecipe(
						FTBICRecipes.SMELTING,
						List.of(new IngredientWithCount(smelting.getIngredients().get(0), 1)),
						List.of(),
						List.of(new StackWithChance(result, 1D)),
						List.of(),
						smelting.getCookingTime() / baseTicks,
						false);
				CACHE.computeIfAbsent(FTBIC_SMELTING, key -> new ArrayList<>()).add(machineRecipe);
			} else {
				if (recipe instanceof MachineRecipe machineRecipe
						&& (!machineRecipe.isVisibleJEI() || !hasResolvableInputs(machineRecipe))) {
					continue;
				}
				RecipeType<?> jeiType = toJeiType(recipe.getType());
				if (jeiType != null) {
					CACHE.computeIfAbsent(jeiType, key -> new ArrayList<>()).add(recipe);
				}
			}
		}
		pushToJei();
	}

	public static synchronized void showRecipesForType(net.minecraft.world.item.crafting.RecipeType<?> vanillaType) {
		showRecipesForTypes(List.of(vanillaType));
	}

	public static synchronized void setSearchFilter(String text) {
		if (runtime == null) return;
		runtime.getIngredientFilter().setFilterText(text);
	}

	public static synchronized void showRecipesForTypes(List<net.minecraft.world.item.crafting.RecipeType<?>> vanillaTypes) {
		if (runtime == null) return;
		List<RecipeType<?>> jeiTypes = new ArrayList<>();
		for (net.minecraft.world.item.crafting.RecipeType<?> type : vanillaTypes) {
			RecipeType<?> mapped = toJeiType(type);
			if (mapped != null) jeiTypes.add(mapped);
		}
		if (!jeiTypes.isEmpty()) runtime.getRecipesGui().showTypes(jeiTypes);
	}

	private static RecipeType<?> toJeiType(net.minecraft.world.item.crafting.RecipeType<?> type) {
		var id = BuiltInRegistries.RECIPE_TYPE.getKey(type);
		if (id == null) return null;

		if (id.getNamespace().equals(FTBIC.MOD_ID)) {
			return switch (id.getPath()) {
				case "smelting", "macerating", "separating", "compressing",
						"reprocessing", "canning", "rolling", "extruding" ->
						RecipeType.create(FTBIC.MOD_ID, id.getPath(), MachineRecipe.class);
				case "basic_generator_fuel" ->
						RecipeType.create(FTBIC.MOD_ID, id.getPath(), BasicGeneratorFuelRecipe.class);
				case "antimatter_boost" ->
						RecipeType.create(FTBIC.MOD_ID, id.getPath(), AntimatterBoostRecipe.class);
				default -> null;
			};
		}

		if (!id.getNamespace().equals("minecraft")) return null;
		return switch (id.getPath()) {
			case "crafting" -> RecipeTypes.CRAFTING;
			case "smelting" -> RecipeTypes.SMELTING;
			case "blasting" -> RecipeTypes.BLASTING;
			case "smoking" -> RecipeTypes.SMOKING;
			case "campfire_cooking" -> RecipeTypes.CAMPFIRE_COOKING;
			case "stonecutting" -> RecipeTypes.STONECUTTING;
			case "smithing" -> RecipeTypes.SMITHING;
			default -> null;
		};
	}

	private static boolean hasResolvableInputs(MachineRecipe recipe) {
		for (IngredientWithCount input : recipe.inputs) {
			var ingredient = input.ingredient();
			if (ingredient.getCustomIngredient() != null) continue;
			var values = ingredient.getValues();
			if (values == null || values.length == 0) return false;
		}
		return true;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static synchronized void pushToJei() {
		if (runtime == null) return;
		for (Map.Entry<RecipeType<?>, List<Object>> entry : CACHE.entrySet()) {
			if (entry.getValue().isEmpty()) continue;
			try {
				runtime.getRecipeManager().addRecipes((RecipeType) entry.getKey(), (List) entry.getValue());
			} catch (Throwable t) {
				FTBIC.LOGGER.warn("ClientRecipeCache.pushToJei: failed for {}: {}", entry.getKey(), t.toString());
			}
		}
	}

	private ClientRecipeCache() {}
}
