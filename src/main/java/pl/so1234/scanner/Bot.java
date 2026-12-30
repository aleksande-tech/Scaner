package pl.so1234.scanner;

import java.util.ArrayList;
import java.util.List;

/**
 * Niezależny moduł skanujący (nie jest postacią na serwerze).
 * Obszar: pasy chunków wzdłuż osi X o szerokości STRIPE, przydzielane na zmianę.
 */
public final class Bot {
    public static final String[] NAMES = {"SO1234", "SO12345", "SO123456", "SO1234567", "SO12345678", "SO123456789"};
    public static final int STRIPE = 4;
    private static final int HISTORY_LIMIT = 100;

    public final int index;
    public String status = "STOP";
    public final List<String> history = new ArrayList<>();

    public Bot(int index) { this.index = index; }

    public String name() { return NAMES[index]; }

    public static int ownerOfChunk(int chunkX) {
        return Math.floorMod(Math.floorDiv(chunkX, STRIPE), NAMES.length);
    }

    public void log(String entry) {
        history.addFirst(entry);
        while (history.size() > HISTORY_LIMIT) history.removeLast();
    }
}
