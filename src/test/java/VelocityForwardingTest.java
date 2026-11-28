import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import pl.kwadratowamasakra.lightspigot.connection.registry.PacketBuffer;
import pl.kwadratowamasakra.lightspigot.connection.registry.VelocityForwarding;
import pl.kwadratowamasakra.lightspigot.connection.packets.in.login.PacketLoginInAcknowledged;
import pl.kwadratowamasakra.lightspigot.connection.user.PlayerConnection;
import pl.kwadratowamasakra.lightspigot.connection.ConnectionState;
import io.netty.channel.embedded.EmbeddedChannel;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

class VelocityForwardingTest {
    private static final String SECRET = "local-test-forwarding-secret";
    private static final UUID UUID_VALUE = UUID.fromString("12345678-1234-5678-9abc-def012345678");

    private static byte[] signed(final int version, final String name) throws Exception {
        final PacketBuffer data = new PacketBuffer();
        try {
            data.writeVarInt(version);
            data.writeString("203.0.113.42");
            data.writeUUID(UUID_VALUE);
            data.writeString(name);
            data.writeVarInt(1);
            data.writeString("textures");
            data.writeString("texture-value");
            data.writeBoolean(true);
            data.writeString("texture-signature");
            final byte[] body = new byte[data.readableBytes()];
            data.readBytes(body);
            final Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            final byte[] payload = new byte[32 + body.length];
            System.arraycopy(mac.doFinal(body), 0, payload, 0, 32);
            System.arraycopy(body, 0, payload, 32, body.length);
            return payload;
        } finally { data.release(); }
    }

    @Test
    void shouldAcceptSignedIdentityAndSkin() throws Exception {
        final var info = VelocityForwarding.verify(signed(1, "Player"), SECRET, "Player");
        Assertions.assertEquals("203.0.113.42", info.address());
        Assertions.assertEquals(UUID_VALUE, info.profile().getUUID());
        Assertions.assertEquals("texture-signature", info.profile().getProperty("textures").signature());
    }

    @Test
    void shouldRejectTamperedIdentityAndWrongSecret() throws Exception {
        final byte[] data = signed(1, "Player");
        Assertions.assertThrows(IllegalArgumentException.class, () -> VelocityForwarding.verify(data, "wrong", "Player"));
        data[data.length - 1] ^= 1;
        Assertions.assertThrows(IllegalArgumentException.class, () -> VelocityForwarding.verify(data, SECRET, "Player"));
    }

    @Test
    void shouldRejectMismatchedNamesVersionsAndMissingData() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> VelocityForwarding.verify(signed(1, "Another"), SECRET, "Player"));
        Assertions.assertThrows(IllegalArgumentException.class, () -> VelocityForwarding.verify(signed(4, "Player"), SECRET, "Player"));
        Assertions.assertThrows(IllegalArgumentException.class, () -> VelocityForwarding.verify(new byte[0], SECRET, "Player"));
    }

    @Test
    void shouldNotEnterConfigurationBeforeLoginIsAccepted() {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final PlayerConnection connection = new PlayerConnection(channel, null);
        connection.setConnectionState(ConnectionState.LOGIN);
        Assertions.assertThrows(IllegalArgumentException.class, () -> new PacketLoginInAcknowledged().handle(connection, null));
        Assertions.assertEquals(ConnectionState.LOGIN, connection.getConnectionState());
        channel.close();
    }
}
