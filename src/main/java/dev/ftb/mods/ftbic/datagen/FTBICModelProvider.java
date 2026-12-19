package dev.ftb.mods.ftbic.datagen;

import dev.ftb.mods.ftbic.FTBIC;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * 1.21.1 model provider.
 *
 * The complete blockstate/model set is versioned under src/generated/resources and
 * the hand-authored exceptions under src/main/resources. Keeping this provider
 * registered lets NeoForge's datagen pipeline run without attempting to use the
 * 26.1 vanilla model-generator API against 1.21.1.
 */
public final class FTBICModelProvider extends BlockStateProvider {
	public FTBICModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
		super(output, FTBIC.MOD_ID, existingFileHelper);
	}

	@Override
	protected void registerStatesAndModels() {
		// Generated models and blockstates are checked into the repository.
		// Do not regenerate them from the incompatible 26.1 source implementation.
	}
}
