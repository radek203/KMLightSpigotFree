package pl.kwadratowamasakra.lightspigot.connection.registry;

import pl.kwadratowamasakra.lightspigot.connection.user.GameProfile;
import pl.kwadratowamasakra.lightspigot.connection.user.Property;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;

/** Verifies Velocity modern forwarding v1 before accepting the proxied identity. */
public final class VelocityForwarding {
    private VelocityForwarding() {}

    public record PlayerInfo(String address, GameProfile profile) {}

    public static PlayerInfo verify(final byte[] payload, final String secret, final String expectedName) {
        if (secret.isEmpty() || payload.length <= 32) throw new IllegalArgumentException("Missing Velocity forwarding data");
        try {
            final Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update(payload, 32, payload.length - 32);
            if (!MessageDigest.isEqual(Arrays.copyOf(payload, 32), mac.doFinal())) {
                throw new IllegalArgumentException("Invalid Velocity forwarding signature");
            }
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot authenticate Velocity forwarding", e);
        }
        final PacketBuffer data = new PacketBuffer();
        try {
            data.writeBytes(payload, 32, payload.length - 32);
            if (data.readVarInt() != 1) throw new IllegalArgumentException("Unsupported Velocity forwarding version");
            final String address = data.readString();
            final GameProfile profile = new GameProfile(data.readUUID(), data.readString());
            if (!profile.getName().equals(expectedName)) throw new IllegalArgumentException("Velocity profile name mismatch");
            final int properties = data.readVarInt();
            if (properties < 0 || properties > 64) throw new IllegalArgumentException("Invalid Velocity properties count");
            for (int i = 0; i < properties; i++) {
                final String name = data.readString();
                final String value = data.readString();
                final String signature = data.readBoolean() ? data.readString() : null;
                profile.addProperty(name, new Property(name, value, signature));
            }
            if (data.isReadable()) throw new IllegalArgumentException("Trailing Velocity forwarding data");
            return new PlayerInfo(address, profile);
        } finally {
            data.release();
        }
    }
}
