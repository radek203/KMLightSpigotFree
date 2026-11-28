package pl.kwadratowamasakra.lightspigot.connection.packets.out.status;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import pl.kwadratowamasakra.lightspigot.connection.registry.PacketBuffer;
import pl.kwadratowamasakra.lightspigot.connection.registry.PacketOut;
import pl.kwadratowamasakra.lightspigot.connection.user.PlayerConnection;
import pl.kwadratowamasakra.lightspigot.utils.ChatUtil;

@AllArgsConstructor
@NoArgsConstructor
public class PacketStatusOutServerInfo extends PacketOut {

    private static final String TEMPLATE = "{ \"version\": { \"name\": \"%s\", \"protocol\": %d }, \"players\": { \"max\": %d, \"online\": %d, \"sample\": [] }, \"description\": %s }";

    private String version;
    private int protocol;
    private int maxPlayers;
    private int onlinePlayers;
    private String description;

    @Override
    public final void write(final PlayerConnection connection, final PacketBuffer packetBuffer) {
        packetBuffer.writeString(String.format(TEMPLATE, escapeJson(version), protocol, maxPlayers, onlinePlayers, "{\"text\": \"" + escapeJson(ChatUtil.fixColor(description)) + "\"}"));
    }

    private static String escapeJson(final String value) {
        final StringBuilder escaped = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            final char character = value.charAt(i);
            if (character == '"' || character == '\\') {
                escaped.append('\\').append(character);
            } else if (character < 0x20) {
                escaped.append(String.format(java.util.Locale.ROOT, "\\u%04x", (int) character));
            } else {
                escaped.append(character);
            }
        }
        return escaped.toString();
    }

}
