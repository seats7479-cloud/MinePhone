package com.minephone.client;

import com.minephone.MinePhone;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.message.MessageType;
import net.minecraft.sound.SoundEvents;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

public final class MinePhoneClient {
    public static void init() {
        PhoneData.load();
        MinePhone.opener = () -> MinecraftClient.getInstance().setScreen(new PhoneScreen());
        MinecraftForge.EVENT_BUS.addListener(MinePhoneClient::tick);
        MinecraftForge.EVENT_BUS.addListener(MinePhoneClient::chat);
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) Apps.tick(MinecraftClient.getInstance());
    }

    private static void chat(ClientChatReceivedEvent event) {
        var type = event.getBoundChatType();
        if (type == null || !type.type().matchesKey(MessageType.MSG_COMMAND_INCOMING)) return;
        PhoneData.inbox.add(0, event.getMessage().getString());
        var player = MinecraftClient.getInstance().player;
        if (player != null) player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.4f);
    }
}
