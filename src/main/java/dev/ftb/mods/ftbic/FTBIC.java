package dev.ftb.mods.ftbic;

import com.mojang.logging.LogUtils;
import dev.ftb.mods.ftbic.block.FTBICBlocks;
import dev.ftb.mods.ftbic.block.FTBICElectricBlocks;
import dev.ftb.mods.ftbic.block.entity.FTBICBlockEntities;
import dev.ftb.mods.ftbic.entity.FTBICEntities;
import dev.ftb.mods.ftbic.item.FTBICArmorMaterials;
import dev.ftb.mods.ftbic.item.FTBICItems;
import dev.ftb.mods.ftbic.recipe.FTBICRecipes;
import dev.ftb.mods.ftbic.registry.ModCreativeTabs;
import dev.ftb.mods.ftbic.registry.ModDataComponents;
import dev.ftb.mods.ftbic.screen.FTBICMenus;
import dev.ftb.mods.ftbic.sound.FTBICSounds;
import dev.ftb.mods.ftbic.util.FTBICIngredientTypes;
import dev.ftb.mods.ftbic.util.FTBICUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(FTBIC.MOD_ID)
public class FTBIC {
	public static final String MOD_ID = "ftbic";
	public static final String MOD_NAME = "FTB Industrial Contraptions";
	public static final Logger LOGGER = LogUtils.getLogger();

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	public FTBIC(IEventBus eventBus, ModContainer container) {
		FTBICElectricBlocks.init();

		ModDataComponents.DATA_COMPONENTS.register(eventBus);
		ModCreativeTabs.TABS.register(eventBus);
		FTBICBlocks.REGISTRY.register(eventBus);
		FTBICArmorMaterials.REGISTRY.register(eventBus);
		FTBICItems.REGISTRY.register(eventBus);
		FTBICBlockEntities.REGISTRY.register(eventBus);
		FTBICSounds.REGISTRY.register(eventBus);
		FTBICEntities.REGISTRY.register(eventBus);
		FTBICMenus.REGISTRY.register(eventBus);
		FTBICRecipes.SERIALIZERS.register(eventBus);
		FTBICRecipes.TYPES.register(eventBus);
		FTBICIngredientTypes.REGISTRY.register(eventBus);

		container.registerConfig(ModConfig.Type.COMMON, FTBICConfig.COMMON_SPEC);
		if (net.neoforged.fml.ModList.get().isLoaded("guideme")) {
			try {
				Class<?> guideClass = Class.forName("dev.ftb.mods.ftbic.integration.guideme.FTBICGuide");
				guideClass.getMethod("init").invoke(null);
			} catch (ReflectiveOperationException e) {
				LOGGER.error("GuideME is installed, but the FTBIC guide could not be registered", e);
			}
		}

		FTBICConfig.init();
		FTBICUtils.init();
	}
}
