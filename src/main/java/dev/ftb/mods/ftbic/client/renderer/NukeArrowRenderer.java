package dev.ftb.mods.ftbic.client.renderer;

import dev.ftb.mods.ftbic.FTBIC;
import dev.ftb.mods.ftbic.entity.NukeArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class NukeArrowRenderer extends ArrowRenderer<NukeArrowEntity> {
	private static final ResourceLocation TEXTURE = FTBIC.id("textures/item/nuke_arrow.png");

	public NukeArrowRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public ResourceLocation getTextureLocation(NukeArrowEntity entity) {
		return TEXTURE;
	}
}
