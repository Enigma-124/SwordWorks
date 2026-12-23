package enigma.swordworks.material;

public record BladeShape(int cells, double span, double imbalance, int joints, int tips) {
    public static final int ROOT = 59;
    private static final long LEFT = 0x0101010101010101L;
    private static final long RIGHT = 0x8080808080808080L;

    public static BladeShape measure(long mask) {
        long reached = (1L << ROOT) & mask;
        int count = Long.bitCount(mask);
        if (reached == 0 || count < 2){
            return null;
        }
        long previous;
        do {
            previous = reached;
            reached |= mask & (((previous & ~LEFT) >>> 1) | ((previous & ~RIGHT) << 1) | (previous >>> 8) | (previous << 8));
        } while (reached != previous);
        if (reached != mask){
            return null;
        }
        double farthest = 0;
        int lateral = 0;
        int tips = 0;
        int joints = 0;
        for (int i = 0; i < 64; i++) {
            if ((mask & (1L << i)) == 0){
                continue;
            }
            int column = i%8;
            int row = i/8;
            int x = column - ROOT % 8;
            int y = ROOT/8 - row;
            lateral += x;
            farthest = Math.max(farthest, Math.hypot(x, y));
            int neighbours = 0;
            if(column > 0 && (mask & (1L << (i-1))) != 0){
                neighbours++;
            }
            if(column < 7 && (mask & (1L << (i+1))) != 0){
                neighbours++;
            }
            if(row > 0 && (mask & (1L << (i-8))) != 0){
                neighbours++;
            }
            if(row < 7 && (mask & (1L << (i+8))) != 0){
                neighbours++;
            }
            if(neighbours == 1 && i!= ROOT){
                tips++;
            }
            joints += neighbours;
        }
        return new BladeShape(count, farthest, Math.abs(lateral) / (double) count, joints/2, tips);
    }
}
