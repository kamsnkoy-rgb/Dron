package com.dronewar;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class Net {
    static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(new ResourceLocation(DroneWar.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    static void register() {
        CH.registerMessage(0, Order.class, Order::write, Order::new, Order::handle);
        CH.registerMessage(1, Drive.class, Drive::write, Drive::new, Drive::handle);
    }

    public record Order(int x, int z, int weapon, int who) {
        Order(FriendlyByteBuf b) { this(b.readInt(), b.readInt(), b.readInt(), b.readInt()); }
        void write(FriendlyByteBuf b) { b.writeInt(x); b.writeInt(z); b.writeInt(weapon); b.writeInt(who); }
        void handle(Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                ServerPlayer p = c.get().getSender();
                if (p == null) return;
                for (Drone d : p.serverLevel().getEntitiesOfClass(Drone.class, p.getBoundingBox().inflate(320), e -> p.getUUID().equals(e.owner)))
                    if (who == 0 || d.type() == who - 1) d.order(x, z, Mth.clamp(weapon, 0, 3));
            });
            c.get().setPacketHandled(true);
        }
    }

    public record Drive(float forward, float turn, boolean fire) {
        Drive(FriendlyByteBuf b) { this(b.readFloat(), b.readFloat(), b.readBoolean()); }
        void write(FriendlyByteBuf b) { b.writeFloat(forward); b.writeFloat(turn); b.writeBoolean(fire); }
        void handle(Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                ServerPlayer p = c.get().getSender();
                if (p != null && p.getVehicle() instanceof AirDefense a) a.input(forward, turn, fire);
            });
            c.get().setPacketHandled(true);
        }
    }
}
