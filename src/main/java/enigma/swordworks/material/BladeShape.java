package enigma.swordworks.material;

public record BladeShape(int cells, double span, double imbalance, int joints) {
    public static final int ROOT = 59;
    private static final long LEFT = 0x0101010101010101L;
    private static final long RIGHT = 0x8080808080808080L;

    public static BladeShape measure(long mask) {
        long reached = (1L << ROOT) & mask;
        if (reached == 0 || Long.bitCount(mask) < 2) return null;
        long previous;
        do {
            previous = reached;
            reached |= mask & (((previous & ~LEFT) >>> 1) | ((previous & ~RIGHT) << 1)
                    | (previous >>> 8) | (previous << 8));
        } while (reached != previous);
        if (reached != mask) return null;

        int count = Long.bitCount(mask);
        double farthest = 0;
        int lateral = 0;
        for (int i = 0; i < 64; i++) {
            if ((mask & (1L << i)) == 0) continue;
            int x = i % 8 - ROOT % 8;
            lateral += x;
            farthest = Math.max(farthest, Math.hypot(x, 7 - (double) i / 8));
        }
        int links = Long.bitCount(mask & ((mask & ~RIGHT) << 1))
                + Long.bitCount(mask & (mask << 8));
        return new BladeShape(count, farthest, Math.abs(lateral) / (double) count, links);
    }
}
