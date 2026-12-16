package dev.frosthaven.havencompat.styles;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ldtteam.structurize.storage.StructurePackMeta;
import com.ldtteam.structurize.storage.StructurePacks;
import cpw.mods.niofs.union.UnionFileSystem;
import cpw.mods.niofs.union.UnionFileSystemProvider;
import dev.frosthaven.havencompat.Log;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.spi.FileSystemProvider;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.neoforged.fml.ModList;

/**
 * Overlay packs: extra blueprints for another mod's MineColonies style pack, read in place. When Structurize registers
 * a pack that an overlay names, the pack is registered again on a read-only union file system: the upstream pack's
 * folder (in its own jar, untouched) with our overlay folder on top (ours win on the same path; folder listings are
 * merged). Nothing is copied to disk. The union's pack.json is the upstream's, so the name and version stay theirs and
 * client and server agree.
 *
 * Layout in this jar: blueprints/haven_compat/overlays/&lt;any folder&gt;/haven-overlay.json ({"pack": "&lt;pack name&gt;"})
 * and the blueprint folders. Structurize itself never registers "overlays" (no pack.json). Our blueprint file names
 * start with "haven"; {@link #isOurs} tells the Build Tool's hover which ones are ours.
 *
 * The union is built with UnionFileSystem's constructor, never with the provider's newFileSystem: that inserts into the
 * provider's shared HashMap, which every class load in every mod reads without a lock (getFileSystem). An insert that
 * resizes the table while another thread loads a class makes that load miss its jar's file system
 * (FileSystemNotFoundException, a start-up crash; 0.50.0 to 0.55.3). Our unions are in no shared map, so a
 * union:/ URI of an overlay path does not resolve back to a Path; nothing in Structurize, MineColonies or BlockUI does that.
 */
public final class PackOverlays {
    private PackOverlays() {}

    private static final String MOD = "haven_compat";
    private static final Log LOG = new Log("[style overlays] ");
    private static final ThreadLocal<Boolean> MERGING = ThreadLocal.withInitial(() -> false);
    /** pack name -> our overlay folder */
    private static Map<String, Path> overlays;
    /** pack name -> file names (no extension) of our blueprints in it */
    private static final Map<String, Set<String>> OURS = new ConcurrentHashMap<>();
    /** upstream pack folder (uri) -> the union's pack folder */
    private static final Map<String, Path> UNIONS = new ConcurrentHashMap<>();

    public static boolean isMerging() { return MERGING.get(); }

    /** true when the blueprint fileName (with or without ".blueprint") in pack packName comes from our overlay */
    public static boolean isOurs(String packName, String fileName) {
        if (packName == null || fileName == null) return false;
        Set<String> names = OURS.get(packName);
        return names != null && names.contains(stripExt(fileName));
    }

    private static String stripExt(String name) {
        return name.endsWith(".blueprint") ? name.substring(0, name.length() - ".blueprint".length()) : name;
    }

    private static JsonObject read(Path json) {
        try (Reader r = Files.newBufferedReader(json)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (IOException | RuntimeException x) {
            return null;
        }
    }

    private static synchronized Map<String, Path> overlays() {
        if (overlays != null) return overlays;
        overlays = new HashMap<>();
        Path root = ModList.get().getModFileById(MOD).getFile().findResource("blueprints", MOD, "overlays");
        if (!Files.isDirectory(root)) return overlays;
        try (Stream<Path> s = Files.list(root)) {
            for (Path dir : s.filter(Files::isDirectory).toList()) {
                JsonObject j = read(dir.resolve("haven-overlay.json"));
                if (j == null || !j.has("pack")) {
                    LOG.warnOnce("json:" + dir, "{} has no haven-overlay.json with \"pack\": skipped", dir.toUri());
                    continue;
                }
                String pack = j.get("pack").getAsString();
                overlays.put(pack, dir);
                Set<String> names = new HashSet<>();
                try (Stream<Path> w = Files.walk(dir)) {
                    w.map(f -> f.getFileName() == null ? "" : f.getFileName().toString())
                        .filter(n -> n.endsWith(".blueprint")).forEach(n -> names.add(stripExt(n)));
                }
                OURS.put(pack, Set.copyOf(names));
            }
        } catch (IOException x) {
            LOG.error("list", "cannot list " + root, x);
        }
        return overlays;
    }

    private static UnionFileSystemProvider provider() {
        for (FileSystemProvider p : FileSystemProvider.installedProviders())
            if (p instanceof UnionFileSystemProvider u) return u;
        throw new IllegalStateException("no union file system provider");
    }

    /**
     * The pack's own folder with ours on top (the last base wins on the same path; listings merged), as the provider's
     * newFileSystem(path, {"additional": [ours]}) makes it (absolute, normalized bases; null filter) but not registered
     * with the provider. The key
     * only names the URIs; provider keys always end in "#&lt;number&gt;", so ours never equals one.
     */
    private static Path union(UnionFileSystemProvider provider, String packName, Path element, Path ours) {
        String key = "/haven_compat/overlay/" + packName.replaceAll("[^A-Za-z0-9_.-]", "_");
        Path base = element.toAbsolutePath().normalize(), top = ours.toAbsolutePath().normalize();
        return new UnionFileSystem(provider, null, key, base, top).getPath("/");
    }

    /** After Structurize registered a pack at element: when an overlay names it, register it again on the union. */
    public static void afterRegister(Path element, List<String> modList, boolean clientPack, String owner) {
        try {
            JsonObject json = read(element.resolve("pack.json"));
            if (json == null || !json.has("name")) return;
            String name = json.get("name").getAsString();
            Path ours = overlays().get(name);
            if (ours == null) return;
            StructurePackMeta up = StructurePacks.getStructurePack(name);
            if (up == null || !up.getPath().toUri().equals(element.toUri())) return;  // not registered (missing mods, format)
            Path packRoot = UNIONS.computeIfAbsent(element.toUri().toString(), k -> union(provider(), name, element, ours));
            MERGING.set(true);
            try {
                StructurePacks.discoverPackAtPath(packRoot, up.isImmutable(), modList, clientPack, owner);
            } finally {
                MERGING.set(false);
            }
            StructurePackMeta now = StructurePacks.getStructurePack(name);
            LOG.info("\"{}\" {} from {}: {} blueprints of ours merged in place -> {}", name, up.getVersion(), owner,
                OURS.getOrDefault(name, Set.of()).size(), now == null ? "NOT REGISTERED" : now.getPath().toUri());
        } catch (RuntimeException | LinkageError x) {
            LOG.error("merge:" + element.toUri(), "overlay for " + element.toUri() + " failed; the pack stays as it was", x);
        }
    }
}
