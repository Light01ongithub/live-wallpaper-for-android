package studio.stillwater.app;

/** Material confidence per mesh vertex, bounded by the learned subject mask. */
final class Field {
    static final int N = 40, COUNT = (N + 1) * (N + 1);
    static final int WATER = 1, LEAVES = 2, AIR = 4;
    static float unit(float x) { return Math.max(0, Math.min(1, x)); }

    static int material(int rgb, float y) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        if (g > r * 1.10 && g > b * 1.15) return LEAVES;
        if (b > r * 1.1 && b >= g * .96 && g > r) return y > .54f ? WATER : AIR;
        return 0;
    }

    static double wave(int kind, double t, double x, double y) {
        switch (kind) {
            case WATER: return .65 * Math.sin(29*y + 4*x + t) + .35 * Math.sin(47*y - .71*t);
            case LEAVES: return .62 * Math.sin(12*x + 8*y + .74*t) + .38 * Math.sin(16*y - 1.13*t);
            case AIR: return .68 * Math.sin(4*y + .23*t) + .32 * Math.sin(6*x - .31*t);
            default: return 0;
        }
    }
}
