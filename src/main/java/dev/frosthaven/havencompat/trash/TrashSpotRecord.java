package dev.frosthaven.havencompat.trash;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.frosthaven.havencompat.Log;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * {@code haven/trashslot-spots.json} in the game folder: per TrashSlot screen id, the spot TrashSlot saved and the
 * flush spot ({@link TrashPlacement}'s ref) that was current then. Written when TrashSlot writes its own
 * {@code TrashSlotSaveState.json}, so both files describe the same moment; a ref is used only while TrashSlot's saved
 * spot still equals the one recorded with it (else TrashSlot's file changed without us and the entry is stale).
 */
final class TrashSpotRecord {
    static final String FILE = "haven/trashslot-spots.json";
    private static final Log LOG = new Log("[trash slot] ");
    private static Map<String, int[][]> entries;

    private TrashSpotRecord() {
    }

    /** The recorded ref for {@code id}, or null when there is none or TrashSlot's saved spot is no longer the recorded one. */
    static synchronized int[] ref(String id, int[] saved) {
        int[][] entry = entries().get(id);
        return entry != null && entry[0][0] == saved[0] && entry[0][1] == saved[1] ? entry[1].clone() : null;
    }

    static synchronized void put(String id, int[] saved, int[] ref) {
        entries().put(id, new int[][] {saved.clone(), ref.clone()});
    }

    static synchronized void write() {
        JsonObject spots = new JsonObject();
        for (Map.Entry<String, int[][]> entry : entries().entrySet()) {
            JsonObject spot = new JsonObject();
            spot.add("saved", pair(entry.getValue()[0]));
            spot.add("ref", pair(entry.getValue()[1]));
            spots.add(entry.getKey(), spot);
        }
        JsonObject root = new JsonObject();
        root.add("spots", spots);
        Path file = path();
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, root.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            LOG.error("record-write", "could not write " + FILE + "; slots on resized screens may sit off after a restart", e);
        }
    }

    private static Map<String, int[][]> entries() {
        if (entries == null) {
            Map<String, int[][]> map = new LinkedHashMap<>();
            Path file = path();
            if (Files.exists(file)) {
                try {
                    JsonObject spots = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("spots");
                    for (Map.Entry<String, JsonElement> entry : spots.entrySet()) {
                        JsonObject spot = entry.getValue().getAsJsonObject();
                        map.put(entry.getKey(), new int[][] {xy(spot.getAsJsonArray("saved")), xy(spot.getAsJsonArray("ref"))});
                    }
                } catch (IOException | RuntimeException e) {
                    LOG.error("record-read", FILE + " unreadable; saved spots are judged without it", e);
                    map.clear();
                }
            }
            entries = map;
        }
        return entries;
    }

    private static Path path() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve(FILE);
    }

    private static JsonArray pair(int[] xy) {
        JsonArray array = new JsonArray();
        array.add(xy[0]);
        array.add(xy[1]);
        return array;
    }

    private static int[] xy(JsonArray array) {
        return new int[] {array.get(0).getAsInt(), array.get(1).getAsInt()};
    }
}
