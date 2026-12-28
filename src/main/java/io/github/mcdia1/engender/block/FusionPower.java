package io.github.mcdia1.engender.block;

/** One server-side input budget shared by all sides and both energy capabilities. */
final class FusionPower {
    static final int CAPACITY = 1_000_000;
    static final int INPUT_LIMIT = 8_192;
    private int stored;
    private int received;
    private long transferTick = Long.MIN_VALUE;

    int stored() { return stored; }

    void load(int value) {
        stored = Math.clamp(value, 0, CAPACITY);
        received = 0;
        transferTick = Long.MIN_VALUE;
    }

    long receive(long offered, boolean simulate, long tick) {
        if (offered <= 0) return 0;
        int used = tick == transferTick ? received : 0;
        int accepted = (int) Math.min(offered, Math.min(CAPACITY - stored, INPUT_LIMIT - used));
        if (!simulate && accepted > 0) {
            transferTick = tick;
            received = used + accepted;
            stored += accepted;
        }
        return accepted;
    }

    // Called once, only after verifying the input, output and both original costs.
    int advance(int remaining, int cost) {
        if (remaining < 2 || cost <= 0 || stored < cost) return 1;
        stored -= cost;
        return 2;
    }
}
