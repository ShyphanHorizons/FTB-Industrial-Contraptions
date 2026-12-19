package com.oculifelis.gravisuitcontra.client;

import com.oculifelis.gravisuitcontra.GraviSuitContra;
import com.oculifelis.gravisuitcontra.logic.JetpackLogic;
import com.oculifelis.gravisuitcontra.network.KeyPayload;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = GraviSuitContra.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final int KEY_G = 71;
    private static final int KEY_M = 77;
    private static boolean lastJump;
    public static final KeyMapping FLIGHT_KEY = new KeyMapping("key.gravisuitcontra.flight", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.gameplay");
    public static final KeyMapping MODE_KEY = new KeyMapping("key.gravisuitcontra.mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.gameplay");

    private ClientEvents() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(FLIGHT_KEY);
        event.register(MODE_KEY);
    }

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused()) return;
        while (FLIGHT_KEY.consumeClick()) PacketDistributor.sendToServer(new KeyPayload(KeyPayload.FLIGHT));
        while (MODE_KEY.consumeClick()) PacketDistributor.sendToServer(new KeyPayload(KeyPayload.MODE));
        boolean jump = player.input.jumping;
        if (jump != lastJump) {
            lastJump = jump;
            PacketDistributor.sendToServer(new KeyPayload(jump ? KeyPayload.JUMP_START : KeyPayload.JUMP_STOP));
        }
        JetpackLogic.tick(player, jump, true);
    }
}
