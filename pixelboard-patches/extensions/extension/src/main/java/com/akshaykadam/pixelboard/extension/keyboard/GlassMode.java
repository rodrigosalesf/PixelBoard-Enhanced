package com.akshaykadam.pixelboard.extension.keyboard;

/** Stable persisted values; unknown or old preferences always select the original appearance. */
public enum GlassMode {
    OFF("off"), FROSTED("frosted"), LENS("lens"), AURORA("aurora");

    public static final String PREF = "experimental_glass_mode";
    public final String value;

    GlassMode(String value) { this.value = value; }

    public static GlassMode parse(String value) {
        if (FROSTED.value.equals(value)) return FROSTED;
        if (LENS.value.equals(value)) return LENS;
        if (AURORA.value.equals(value)) return AURORA;
        return OFF;
    }

    public static GlassMode effective(GlassMode requested, int sdk, boolean hardware,
            boolean powerSaver) {
        if (requested == LENS && (sdk < 33 || !hardware || powerSaver)) return FROSTED;
        return requested;
    }
}
