package com.blackkatana.net;

import com.blackkatana.BlackKatana;
import com.blackkatana.client.ClientFx;
import com.blackkatana.server.SkillManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

public final class Net {
    private Net() {}

    private static final String VERSION = "3";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BlackKatana.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** client -> server */
    public enum Action { SLASH, DRAW_START, DRAW_CANCEL, SHEATHE, SKILL_Z, SKILL_X }

    public record ActionMsg(Action action) {}

    public record WaveMsg(int id, double x, double y, double z, float dx, float dy, float dz,
                          float width, float speed, float range, float roll, int style) {}

    public record ExplodeMsg(int waveId, double x, double y, double z, float radius) {}

    /** type: 0=ฟันปกติ 1=Z 2=X 3=เริ่มชักดาบ 4=จบการชักดาบ/ยกเลิก 5=ชักดาบสำเร็จ */
    public record AnimMsg(int entityId, int type) {}

    public static void register() {
        CHANNEL.registerMessage(0, ActionMsg.class,
                (m, b) -> b.writeEnum(m.action()),
                b -> new ActionMsg(b.readEnum(Action.class)),
                Net::handleAction, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, WaveMsg.class, Net::writeWave, Net::readWave,
                (m, c) -> client(c, () -> ClientFx.addWave(m)), Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, ExplodeMsg.class,
                (m, b) -> {
                    b.writeInt(m.waveId());
                    b.writeDouble(m.x());
                    b.writeDouble(m.y());
                    b.writeDouble(m.z());
                    b.writeFloat(m.radius());
                },
                b -> new ExplodeMsg(b.readInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat()),
                (m, c) -> client(c, () -> ClientFx.addExplosion(m)), Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3, AnimMsg.class,
                (m, b) -> {
                    b.writeInt(m.entityId());
                    b.writeByte(m.type());
                },
                b -> new AnimMsg(b.readInt(), b.readByte()),
                (m, c) -> client(c, () -> ClientFx.anim(m)), Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static void writeWave(WaveMsg m, FriendlyByteBuf b) {
        b.writeInt(m.id());
        b.writeDouble(m.x());
        b.writeDouble(m.y());
        b.writeDouble(m.z());
        b.writeFloat(m.dx());
        b.writeFloat(m.dy());
        b.writeFloat(m.dz());
        b.writeFloat(m.width());
        b.writeFloat(m.speed());
        b.writeFloat(m.range());
        b.writeFloat(m.roll());
        b.writeByte(m.style());
    }

    private static WaveMsg readWave(FriendlyByteBuf b) {
        return new WaveMsg(b.readInt(), b.readDouble(), b.readDouble(), b.readDouble(),
                b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(),
                b.readFloat(), b.readByte());
    }

    private static void handleAction(ActionMsg msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) SkillManager.handle(player, msg.action());
        });
        ctx.get().setPacketHandled(true);
    }

    private static void client(Supplier<NetworkEvent.Context> ctx, Runnable task) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> task.run()));
        ctx.get().setPacketHandled(true);
    }

    public static void toDimension(ServerLevel level, Object msg) {
        CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), msg);
    }

    public static void toServer(Action action) {
        CHANNEL.sendToServer(new ActionMsg(action));
    }
}
