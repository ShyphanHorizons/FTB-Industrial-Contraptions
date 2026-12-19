package com.ftbicolor;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Loads the original Colorations blockstate/model/texture overrides as an always-on
 * built-in pack. This keeps FTBIC's original art and only changes its intended
 * paintable casing surfaces.
 */
@EventBusSubscriber(modid = FTBIColor.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class FTBIColorResourcePack {
    private static final String PACK_NAME = "ftbicolor_override";

    private FTBIColorResourcePack() {
    }

    @SubscribeEvent
    public static void addOverridePack(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }

        event.addPackFinders(
                ResourceLocation.fromNamespaceAndPath(FTBIColor.MOD_ID, PACK_NAME),
                PackType.CLIENT_RESOURCES,
                Component.literal("FTB Industrial Colorations"),
                PackSource.BUILT_IN,
                true,
                Pack.Position.TOP
        );
    }
}
