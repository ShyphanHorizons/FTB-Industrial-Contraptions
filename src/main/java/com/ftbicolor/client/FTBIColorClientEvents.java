package com.ftbicolor.client;

import com.ftbicolor.FTBIColor;
import com.ftbicolor.item.FTBIColorItems;
import dev.ftb.mods.ftbic.block.FTBICBlocks;
import dev.ftb.mods.ftbic.block.FTBICElectricBlocks;
import dev.ftb.mods.ftbic.block.SprayPaintable;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = FTBIColor.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FTBIColorClientEvents {
    private FTBIColorClientEvents() {}

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        var color = (net.minecraft.client.color.block.BlockColor) (state, level, pos, tintIndex) ->
                state != null && state.hasProperty(SprayPaintable.COLOR)
                        ? state.getValue(SprayPaintable.COLOR).getTextureDiffuseColor()
                        : -1;
        for (var instance : FTBICElectricBlocks.ALL) {
            event.register(color, instance.block.get());
        }
        event.register(color,
                FTBICBlocks.MACHINE_BLOCK.get(), FTBICBlocks.ADVANCED_MACHINE_BLOCK.get(),
                FTBICBlocks.REINFORCED_STONE.get(), FTBICBlocks.REINFORCED_GLASS.get(),
                FTBICBlocks.IRON_FURNACE.get(), FTBICBlocks.NUCLEAR_REACTOR_CHAMBER.get(),
                FTBICBlocks.BURNT_CABLE.get(), FTBICBlocks.BURNT_REINFORCED_CABLE.get());
        for (var block : FTBICBlocks.CABLES) event.register(color, block.get());
        for (var block : FTBICBlocks.REINFORCED_CABLES) event.register(color, block.get());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        for (var entry : FTBIColorItems.SPRAY_CANS.entrySet()) {
            var dye = entry.getKey();
            event.register((stack, tintIndex) -> dye.getTextureDiffuseColor(), entry.getValue().get());
        }
    }
}
