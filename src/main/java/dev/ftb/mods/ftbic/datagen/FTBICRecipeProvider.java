package dev.ftb.mods.ftbic.datagen;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import java.util.concurrent.CompletableFuture;

/**
 * Recipe resources are checked into src/generated/resources/data/ftbic/recipe.
 *
 * The original provider implementation targets the newer Minecraft 26.1
 * RecipeProvider helper API. The checked-in 1.21.1 JSON and custom recipe
 * resources are the canonical runtime definitions; this provider intentionally
 * leaves those source-controlled files unchanged during datagen.
 */
public final class FTBICRecipeProvider implements DataProvider {
	public FTBICRecipeProvider(PackOutput output) {
		// Keep the datagen constructor explicit; all recipe assets are source controlled.
	}

	@Override
	public CompletableFuture<?> run(CachedOutput output) {
		return CompletableFuture.completedFuture(null);
	}

	@Override
	public String getName() {
		return "FTB Industrial Contraptions checked-in 1.21.1 recipes";
	}
}
