package pl.kwadratowamasakra.lightspigot.connection.packets.out.login;

import pl.kwadratowamasakra.lightspigot.connection.registry.PacketBuffer;
import pl.kwadratowamasakra.lightspigot.connection.registry.PacketOut;
import pl.kwadratowamasakra.lightspigot.connection.user.PlayerConnection;

public class PacketLoginOutPluginRequest extends PacketOut {
    public static final int TRANSACTION_ID = 0;

    @Override
    public void write(final PlayerConnection connection, final PacketBuffer buffer) {
        buffer.writeVarInt(TRANSACTION_ID);
        buffer.writeString("velocity:player_info");
        buffer.writeByte(1); // request forwarding v1: UUID, address and profile properties
    }
}
