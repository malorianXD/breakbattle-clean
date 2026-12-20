package com.malorianxd.breakbattle;

import com.malorianxd.breakbattle.client.ClientBattleState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.UUID;
import java.util.function.Supplier;

public final class BattleNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BreakBattleMod.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static boolean registered;

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.registerMessage(0, Input.class, Input::encode, Input::decode, Input::handle);
        CHANNEL.registerMessage(1, State.class, State::encode, State::decode, State::handle);
        CHANNEL.registerMessage(2, TestPose.class, TestPose::encode, TestPose::decode, TestPose::handle);
    }
    public static void sendInput(int direction) { CHANNEL.sendToServer(new Input(direction)); }
    public static void sendState(net.minecraft.server.level.ServerPlayer player, State state) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), state);
    }
    public static void sendPose(net.minecraft.server.level.ServerPlayer player, UUID id, int pose) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new TestPose(id, pose));
    }

    public record Input(int direction) {
        static void encode(Input msg, FriendlyByteBuf buf) { buf.writeVarInt(msg.direction); }
        static Input decode(FriendlyByteBuf buf) { return new Input(buf.readVarInt()); }
        static void handle(Input msg, Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
            var context = ctx.get();
            context.enqueueWork(() -> {
                if (context.getSender() != null) com.malorianxd.breakbattle.battle.BattleSession.input(context.getSender(), msg.direction);
            });
            context.setPacketHandled(true);
        }
    }

    public record State(boolean running, UUID first, UUID second, int activeIndex, int elapsed,
                        int firstScore, int secondScore, int firstPose, int secondPose) {
        static void encode(State msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.running);
            buf.writeUUID(msg.first == null ? new UUID(0, 0) : msg.first);
            buf.writeUUID(msg.second == null ? new UUID(0, 0) : msg.second);
            buf.writeVarInt(msg.activeIndex); buf.writeVarInt(msg.elapsed);
            buf.writeVarInt(msg.firstScore); buf.writeVarInt(msg.secondScore);
            buf.writeVarInt(msg.firstPose); buf.writeVarInt(msg.secondPose);
        }
        static State decode(FriendlyByteBuf buf) {
            boolean running = buf.readBoolean(); UUID first = buf.readUUID(); UUID second = buf.readUUID();
            return new State(running, first, second, buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }
        static void handle(State msg, Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
            var context = ctx.get(); context.enqueueWork(() -> ClientBattleState.accept(msg)); context.setPacketHandled(true);
        }
    }

    public record TestPose(UUID entity, int pose) {
        static void encode(TestPose msg, FriendlyByteBuf buf) { buf.writeUUID(msg.entity); buf.writeVarInt(msg.pose); }
        static TestPose decode(FriendlyByteBuf buf) { return new TestPose(buf.readUUID(), buf.readVarInt()); }
        static void handle(TestPose msg, Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx) {
            var context = ctx.get(); context.enqueueWork(() -> ClientBattleState.setTestPose(msg.entity, msg.pose)); context.setPacketHandled(true);
        }
    }
    private BattleNetwork() {}
}
