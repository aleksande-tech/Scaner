package pl.so1234.scanner;

import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pasywny skan: czyta tylko dane, które serwer sam wysłał do klienta.
 * Nie wysyła pakietów i nie porusza graczem.
 */
public final class ScanManager {
    public static final int ROOF_Y = 128;          // bedrock sufitu kończy się na Y=127
    private static final int RESCAN_TICKS = 200;   // ten sam chunk najwyżej co 10 s
    private static final int CHUNKS_PER_BOT = 4;   // limit na tick
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public final Bot[] bots = new Bot[Bot.NAMES.length];
    public final Map<BlockPos, Find> finds = new LinkedHashMap<>();
    public boolean running;

    private final Map<Long, Long> scannedAt = new HashMap<>();
    private String server;
    private ClientWorld lastWorld;
    private long ticks;
    private boolean dirty;

    public ScanManager() {
        for (int i = 0; i < bots.length; i++) bots[i] = new Bot(i);
    }

    public void start() { running = true; scannedAt.clear(); }

    public void stop() {
        running = false;
        for (Bot bot : bots) bot.status = "STOP";
        save();
    }

    public void reset() {
        finds.clear();
        scannedAt.clear();
        for (Bot bot : bots) bot.history.clear();
        dirty = true;
        save();
    }

    public void tick(MinecraftClient client) {
        ticks++;
        ClientWorld world = client.world;
        if (world == null || client.player == null) return;
        if (world != lastWorld) {
            lastWorld = world;
            scannedAt.clear();
            switchServer(client);
        }
        if (running) {
            try {
                if (world.getRegistryKey() == World.NETHER) scan(client, world);
                else for (Bot bot : bots) bot.status = "NIE NETHER";
            } catch (RuntimeException e) {
                ScannerMod.LOG.error("Błąd skanowania", e);
                stop();
                for (Bot bot : bots) bot.status = "BŁĄD (log)";
            }
        }
        if (dirty && ticks % 100 == 0) save();
    }

    private void scan(MinecraftClient client, ClientWorld world) {
        int radius = client.options.getViewDistance().getValue() + 1;
        int cx = client.player.getBlockPos().getX() >> 4;
        int cz = client.player.getBlockPos().getZ() >> 4;
        int[] done = new int[bots.length];
        boolean[] hasArea = new boolean[bots.length];

        for (int x = cx - radius; x <= cx + radius; x++) {
            int owner = Bot.ownerOfChunk(x);
            for (int z = cz - radius; z <= cz + radius; z++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk(x, z);
                long key = ((long) x << 32) | (z & 0xffffffffL);
                if (chunk == null || chunk.isEmpty()) {
                    scannedAt.remove(key); // po ponownym załadowaniu skanuj od razu
                    continue;
                }
                hasArea[owner] = true;
                Long last = scannedAt.get(key);
                if (done[owner] >= CHUNKS_PER_BOT || (last != null && ticks - last < RESCAN_TICKS)) continue;
                done[owner]++;
                scannedAt.put(key, ticks);
                scanChunk(client, bots[owner], chunk);
            }
        }
        for (Bot bot : bots) bot.status = hasArea[bot.index] ? "SKANUJE" : "CZEKA";
    }

    private void scanChunk(MinecraftClient client, Bot bot, WorldChunk chunk) {
        // Tylko block entity, bez przeglądania wszystkich bloków.
        for (BlockEntity entity : chunk.getBlockEntities().values()) {
            if (entity instanceof ShulkerBoxBlockEntity && entity.getPos().getY() >= ROOF_Y) {
                Find find = register(entity.getPos(), blockId(entity));
                if (find != null) {
                    bot.log(now() + " wykryto " + find.coords());
                    client.inGameHud.getChatHud().addMessage(Text.literal("[" + bot.name() + "] Shulker: " + find.coords()));
                }
            }
        }
        // Usuń wpisy, których shulker zniknął z tego załadowanego chunka.
        List<BlockPos> gone = new ArrayList<>();
        for (BlockPos pos : finds.keySet()) {
            if ((pos.getX() >> 4) == chunk.getPos().x && (pos.getZ() >> 4) == chunk.getPos().z
                    && !(chunk.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock)) {
                gone.add(pos);
            }
        }
        for (BlockPos pos : gone) {
            bot.log(now() + " zniknął " + finds.remove(pos).coords());
            dirty = true;
        }
    }

    private static String blockId(BlockEntity entity) {
        return Registries.BLOCK.getId(entity.getCachedState().getBlock()).toString();
    }

    /** Zwraca wpis tylko, gdy jest nowy (lub podmieniono shulkera na inny kolor). */
    private Find register(BlockPos pos, String block) {
        Find old = finds.get(pos);
        if (old != null && old.block.equals(block)) return null;
        Find find = new Find(pos.getX(), pos.getY(), pos.getZ(), block);
        finds.put(pos.toImmutable(), find);
        dirty = true;
        return find;
    }

    /** Wynik z otwartego przez gracza shulkera. */
    public void rate(BlockPos pos, String block, boolean empty) {
        register(pos, block);
        Find find = finds.get(pos);
        Find.Rating rating = empty ? Find.Rating.EMPTY : Find.Rating.FULL;
        if (find.rating != rating) {
            bots[botOf(find)].log(now() + (empty ? " PUSTY " : " PEŁNY ") + find.coords());
        }
        find.rating = rating;
        find.checkedAt = System.currentTimeMillis();
        dirty = true;
    }

    public static int botOf(Find find) { return Bot.ownerOfChunk(find.x >> 4); }

    public int count(int bot, Find.Rating rating) {
        int n = 0;
        for (Find f : finds.values()) {
            if (botOf(f) == bot && (rating == null || f.rating == rating)) n++;
        }
        return n;
    }

    private static String now() { return LocalDateTime.now().format(TIME); }

    private void switchServer(MinecraftClient client) {
        String id = client.getCurrentServerEntry() != null ? client.getCurrentServerEntry().address : "singleplayer";
        if (id.equals(server)) return;
        save();
        server = id;
        finds.clear();
        DataStore.Data data = DataStore.load(id);
        for (Find f : data.finds) {
            if (f.block == null) continue;
            if (f.rating == null) f.rating = Find.Rating.UNKNOWN;
            finds.put(new BlockPos(f.x, f.y, f.z), f);
        }
        for (Bot bot : bots) {
            bot.history.clear();
            bot.history.addAll(data.history.getOrDefault(bot.name(), List.of()));
        }
        dirty = false;
    }

    public void save() {
        if (server == null || !dirty) return;
        DataStore.Data data = new DataStore.Data();
        data.finds.addAll(finds.values());
        for (Bot bot : bots) data.history.put(bot.name(), bot.history);
        if (DataStore.save(server, data)) dirty = false;
    }
}
