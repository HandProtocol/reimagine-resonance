package net.kohsi.app;

/** Minimal Android binding for the Reimagine Resonance engine. */
public final class Resonance {
    static { System.loadLibrary("resonance"); }
    public static native byte[] decode(String file, short[] pcm);
    private Resonance() {}
}
