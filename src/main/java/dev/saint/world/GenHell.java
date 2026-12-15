package dev.saint.world;

/** helper so Surface and the generator agree on where the hell lands are. */
final class GenHell {
    private GenHell() {
    }

    static boolean is(int x, int z) {
        return SaintGenerator.isHell(x, z);
    }
}
