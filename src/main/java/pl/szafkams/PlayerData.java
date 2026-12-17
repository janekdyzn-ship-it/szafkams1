package pl.szafkams;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Dane garderoby jednego gracza. Czas ważności = bezwzględny timestamp (ms), więc płynie także offline. */
public final class PlayerData {
    public final UUID uuid;
    public final Map<String, Long> costumes = new LinkedHashMap<>();
    public String active;

    public PlayerData(UUID uuid) {
        this.uuid = uuid;
    }
}
