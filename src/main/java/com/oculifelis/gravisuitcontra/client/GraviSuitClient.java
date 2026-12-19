package com.oculifelis.gravisuitcontra.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.oculifelis.gravisuitcontra.GraviSuitContra;
import com.oculifelis.gravisuitcontra.GraviSuitGear;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = GraviSuitContra.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class GraviSuitClient {
    private static final KeyMapping FLIGHT = new KeyMapping(
            "key.gravisuitcontra.flight", InputConstants.Type.KEYSYM, 71, "key.categories.misc");
    private static final KeyMapping MODE = new KeyMapping(
            "key.gravisuitcontra.mode", InputConstants.Type.KEYSYM, 77, "key.categories.misc");

    private GraviSuitClient() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(FLIGHT);
        event.register(MODE);
    }

    @EventBusSubscriber(modid = GraviSuitContra.MODID, value = Dist.CLIENT)
    public static final class Ticks {
        private Ticks() {}

        @SubscribeEvent
        public static void clientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || mc.isPaused()) return;

            while (FLIGHT.consumeClick()) {
                PacketDistributor.sendToServer(new GraviSuitGear.KeyPayload(
                        GraviSuitGear.KeyPayload.FLIGHT_OR_HOVER));
            }
            while (MODE.consumeClick()) {
                PacketDistributor.sendToServer(new GraviSuitGear.KeyPayload(
                        GraviSuitGear.KeyPayload.MODE_OR_SHIELD));
            }

            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (chest.getItem() instanceof GraviSuitGear.JetpackGear) {
                if (player.input.jumping) {
                    GraviSuitGear.JetpackLogic.tick(player, true, true);
                    PacketDistributor.sendToServer(new GraviSuitGear.KeyPayload(
                            GraviSuitGear.KeyPayload.THRUST));
                } else if (chest.getOrDefault(GraviSuitGear.Components.HOVER.get(), false)
                        && !player.onGround() && player.getDeltaMovement().y < -0.12D) {
                    GraviSuitGear.JetpackLogic.tick(player, false, true);
                    PacketDistributor.sendToServer(new GraviSuitGear.KeyPayload(
                            GraviSuitGear.KeyPayload.HOVER_TICK));
                }
            }
        }
    }
}
