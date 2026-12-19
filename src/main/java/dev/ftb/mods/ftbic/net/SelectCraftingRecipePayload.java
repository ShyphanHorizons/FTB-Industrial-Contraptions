package dev.ftb.mods.ftbic.net;

import dev.ftb.mods.ftbic.FTBIC;
import dev.ftb.mods.ftbic.screen.PoweredCraftingTableMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Optional;

public record SelectCraftingRecipePayload(List<Optional<Ingredient>> ingredients) implements CustomPacketPayload {
	public static final Type<SelectCraftingRecipePayload> TYPE = new Type<>(FTBIC.id("select_crafting_recipe"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SelectCraftingRecipePayload> STREAM_CODEC = StreamCodec.of(
			(buf, payload) -> {
				if (payload.ingredients().size() > 9) {
					throw new IllegalArgumentException("Crafting recipe payload cannot contain more than 9 slots");
				}
				buf.writeVarInt(payload.ingredients().size());
				for (Optional<Ingredient> ingredient : payload.ingredients()) {
					buf.writeBoolean(ingredient.isPresent());
					ingredient.ifPresent(value -> Ingredient.CONTENTS_STREAM_CODEC.encode(buf, value));
				}
			},
			buf -> {
				int size = buf.readVarInt();
				if (size < 0 || size > 9) {
					throw new IllegalArgumentException("Invalid crafting recipe payload size: " + size);
				}
				java.util.ArrayList<Optional<Ingredient>> ingredients = new java.util.ArrayList<>(size);
				for (int i = 0; i < size; i++) {
					ingredients.add(buf.readBoolean()
							? Optional.of(Ingredient.CONTENTS_STREAM_CODEC.decode(buf))
							: Optional.empty());
				}
				return new SelectCraftingRecipePayload(ingredients);
			}
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handleOnServer(SelectCraftingRecipePayload payload, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (context.player() instanceof ServerPlayer player
					&& player.containerMenu instanceof PoweredCraftingTableMenu menu) {
				menu.setIngredients(player, payload.ingredients());
			}
		});
	}
}
