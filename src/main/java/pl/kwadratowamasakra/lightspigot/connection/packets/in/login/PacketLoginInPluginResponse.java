package pl.kwadratowamasakra.lightspigot.connection.packets.in.login;

import pl.kwadratowamasakra.lightspigot.LightSpigotServer;
import pl.kwadratowamasakra.lightspigot.connection.ConnectionState;
import pl.kwadratowamasakra.lightspigot.connection.packets.out.login.PacketLoginOutPluginRequest;
import pl.kwadratowamasakra.lightspigot.connection.registry.PacketBuffer;
import pl.kwadratowamasakra.lightspigot.connection.registry.PacketIn;
import pl.kwadratowamasakra.lightspigot.connection.user.PlayerConnection;
import pl.kwadratowamasakra.lightspigot.connection.registry.VelocityForwarding;

public class PacketLoginInPluginResponse extends PacketIn {
    private int transaction;
    private boolean successful;
    private byte[] payload;

    @Override
    public void read(final PlayerConnection connection, final PacketBuffer buffer) {
        transaction = buffer.readVarInt();
        successful = buffer.readBoolean();
        if (buffer.readableBytes() > 32767) throw new IllegalArgumentException("Velocity forwarding payload too large");
        payload = new byte[buffer.readableBytes()];
        buffer.readBytes(payload);
    }

    @Override
    public void handle(final PlayerConnection connection, final LightSpigotServer server) {
        connection.verifyState(ConnectionState.LOGIN);
        if (!connection.isAwaitingVelocityForwarding() || transaction != PacketLoginOutPluginRequest.TRANSACTION_ID) {
            throw new IllegalArgumentException("Unexpected Velocity forwarding response");
        }
        connection.setAwaitingVelocityForwarding(false);
        if (!successful) {
            connection.disconnect("Connect through the Velocity proxy.");
            return;
        }
        final VelocityForwarding.PlayerInfo info = VelocityForwarding.verify(payload, server.getConfig().getVelocitySecret(), connection.getName());
        connection.setGameProfile(info.profile());
        connection.setForwardedIp(info.address());
        PacketLoginInStart.completeLogin(connection, server);
    }

    @Override
    public int getLimit() { return 1; }
}
