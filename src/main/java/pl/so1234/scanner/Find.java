package pl.so1234.scanner;

/** Jeden znaleziony shulker. Pola publiczne, bo serializuje je Gson. */
public final class Find {
    public enum Rating { UNKNOWN, FULL, EMPTY }

    public int x, y, z;
    public String block;
    public Rating rating = Rating.UNKNOWN;
    public long checkedAt;

    public Find() {}

    public Find(int x, int y, int z, String block) {
        this.x = x; this.y = y; this.z = z; this.block = block;
    }

    public String coords() {
        return "X " + x + "  Y " + y + "  Z " + z;
    }
}
