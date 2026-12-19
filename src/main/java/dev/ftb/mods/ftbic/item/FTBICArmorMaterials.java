package dev.ftb.mods.ftbic.item;

import dev.ftb.mods.ftbic.FTBIC;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Registered armor materials used by the carbon and quantum suits.
 *
 * Defense values remain zero because the suits' protection is handled by
 * EnergyArmorDamageHandler and their energy reserves, not vanilla armor points.
 */
public final class FTBICArmorMaterials {
	public static final DeferredRegister<ArmorMaterial> REGISTRY =
			DeferredRegister.create(Registries.ARMOR_MATERIAL, FTBIC.MOD_ID);

	public static final DeferredHolder<ArmorMaterial, ArmorMaterial> CARBON =
			REGISTRY.register("carbon", () -> create("carbon"));

	public static final DeferredHolder<ArmorMaterial, ArmorMaterial> QUANTUM =
			REGISTRY.register("quantum", () -> create("quantum"));

	private static ArmorMaterial create(String textureName) {
		Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
		for (ArmorItem.Type type : ArmorItem.Type.values()) {
			defense.put(type, 0);
		}

		return new ArmorMaterial(
				Map.copyOf(defense),
				10,
				SoundEvents.ARMOR_EQUIP_IRON,
				() -> Ingredient.EMPTY,
				List.of(new ArmorMaterial.Layer(FTBIC.id(textureName))),
				0.0F,
				0.0F
		);
	}

	private FTBICArmorMaterials() {}
}
