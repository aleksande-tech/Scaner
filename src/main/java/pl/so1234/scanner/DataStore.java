package pl.so1234.scanner;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Osobny plik JSON dla każdego serwera. */
public final class DataStore {
    public static final class Data {
        public List<Find> finds = new ArrayList<>();
        public Map<String, List<String>> history = new LinkedHashMap<>();
    }

    private static final Gson GSON = new Gson();

    private static Path file(String server) {
        String safe = server.replaceAll("[^a-zA-Z0-9._-]", "_");
        return FabricLoader.getInstance().getConfigDir().resolve("so1234scanner").resolve(safe + ".json");
    }

    public static Data load(String server) {
        Path path = file(server);
        if (!Files.exists(path)) return new Data();
        try {
            Data data = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), Data.class);
            return data == null || data.finds == null || data.history == null ? new Data() : data;
        } catch (IOException | RuntimeException e) {
            ScannerMod.LOG.error("Nie można odczytać {}", path, e);
            try {
                // Zachowaj uszkodzony plik zamiast go nadpisać.
                Files.move(path, path.resolveSibling(path.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException io) {
                ScannerMod.LOG.error("Nie można zrobić kopii {}", path, io);
            }
            return new Data();
        }
    }

    public static boolean save(String server, Data data) {
        Path path = file(server);
        try {
            Files.createDirectories(path.getParent());
            Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(data), StandardCharsets.UTF_8);
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException | RuntimeException e) {
            ScannerMod.LOG.error("Nie można zapisać {}", path, e);
            return false;
        }
    }
}
