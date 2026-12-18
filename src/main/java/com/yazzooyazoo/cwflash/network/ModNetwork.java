package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.PowerInput;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterStyle;
import com.yazzooyazoo.cwflash.suit.SuitAction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Messages between the server and players' games. */
public final class ModNetwork {
    /** Raise this when packets change, so mismatched versions refuse to connect instead of breaking. */
    private static final String PROTOCOL_VERSION = "3";

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            CWFlash.id("main"), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(SyncPowerPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncPowerPacket::encode)
                .decoder(SyncPowerPacket::decode)
                .consumerMainThread(SyncPowerPacket::handle)
                .add();
        CHANNEL.messageBuilder(PowerInputPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PowerInputPacket::encode)
                .decoder(PowerInputPacket::decode)
                .consumerMainThread(PowerInputPacket::handle)
                .add();
        CHANNEL.messageBuilder(UpdateStylePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UpdateStylePacket::encode)
                .decoder(UpdateStylePacket::decode)
                .consumerMainThread(UpdateStylePacket::handle)
                .add();
        CHANNEL.messageBuilder(LightningPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(LightningPacket::encode)
                .decoder(LightningPacket::decode)
                .consumerMainThread(LightningPacket::handle)
                .add();
        CHANNEL.messageBuilder(SuitActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SuitActionPacket::encode)
                .decoder(SuitActionPacket::decode)
                .consumerMainThread(SuitActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(SuitChangePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SuitChangePacket::encode)
                .decoder(SuitChangePacket::decode)
                .consumerMainThread(SuitChangePacket::handle)
                .add();
    }

    /** Sends a player's power to themselves and everyone who can see them. */
    public static void syncPower(ServerPlayer player) {
        PlayerPower.get(player).ifPresent(slot -> CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SyncPowerPacket(player.getId(), slot.serializeNBT())));
    }

    /** Sends a player's power to one viewer. */
    public static void syncPowerTo(ServerPlayer player, ServerPlayer viewer) {
        PlayerPower.get(player).ifPresent(slot -> CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> viewer),
                new SyncPowerPacket(player.getId(), slot.serializeNBT())));
    }

    /** Tells the server that a power key was pressed. Client only. */
    public static void sendInput(PowerInput input) {
        CHANNEL.sendToServer(new PowerInputPacket(input));
    }

    /** Sends the player's chosen look to the server. Client only. */
    public static void sendStyle(SpeedsterStyle style) {
        CompoundTag tag = new CompoundTag();
        style.save(tag);
        CHANNEL.sendToServer(new UpdateStylePacket(tag));
    }

    /** Shows a thrown lightning bolt to the thrower and everyone who can see them. */
    public static void showLightning(ServerPlayer thrower, Vec3 from, Vec3 to) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> thrower),
                new LightningPacket(thrower.getId(), from, to));
    }

    /** Tells the server that a suit key was pressed. Client only. */
    public static void sendSuitAction(SuitAction action) {
        CHANNEL.sendToServer(new SuitActionPacket(action));
    }

    /** Shows a suit growing out of a ring, or shrinking into one, to everyone who can see the player. */
    public static void showSuitChange(ServerPlayer player, boolean puttingOn) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SuitChangePacket(player.getId(), puttingOn));
    }

    private ModNetwork() {}
}
