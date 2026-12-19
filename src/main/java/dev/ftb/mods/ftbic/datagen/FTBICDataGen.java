package dev.ftb.mods.ftbic.datagen;

import dev.ftb.mods.ftbic.FTBIC;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = FTBIC.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class FTBICDataGen {

	@SubscribeEvent
	public static void gatherData(GatherDataEvent event) {
		DataGenerator generator = event.getGenerator();
		PackOutput output = generator.getPackOutput();
		var lookup = event.getLookupProvider();

		generator.addProvider(event.includeClient(), new FTBICModelProvider(output, event.getExistingFileHelper()));
		generator.addProvider(event.includeClient(), new FTBICLanguageProvider(output));
		generator.addProvider(event.includeServer(), new FTBICRecipeProvider(output));
		generator.addProvider(event.includeServer(), new FTBICBlockTagsProvider(output, lookup, event.getExistingFileHelper()));
		generator.addProvider(event.includeServer(), new FTBICItemTagsProvider(output, lookup, event.getExistingFileHelper()));
	}

	private FTBICDataGen() {}
}
