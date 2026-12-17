package com.akshaykadam.pixelboard.extension.keyboard;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class GlassModeTest {
    @Test public void stableValuesRoundTrip() {
        for (GlassMode mode : GlassMode.values()) {
            assertEquals(mode, GlassMode.parse(mode.value));
        }
    }

    @Test public void unknownValuesFailClosed() {
        assertEquals(GlassMode.OFF, GlassMode.parse(null));
        assertEquals(GlassMode.OFF, GlassMode.parse(""));
        assertEquals(GlassMode.OFF, GlassMode.parse("invalid"));
    }

    @Test public void lensRequiresApi33HardwareAndNormalPower() {
        assertEquals(GlassMode.LENS, GlassMode.effective(GlassMode.LENS, 33, true, false));
        assertEquals(GlassMode.FROSTED, GlassMode.effective(GlassMode.LENS, 32, true, false));
        assertEquals(GlassMode.FROSTED, GlassMode.effective(GlassMode.LENS, 36, false, false));
        assertEquals(GlassMode.FROSTED, GlassMode.effective(GlassMode.LENS, 36, true, true));
    }

    @Test public void otherMaterialsRemainSelectable() {
        assertEquals(GlassMode.OFF, GlassMode.effective(GlassMode.OFF, 29, false, true));
        assertEquals(GlassMode.FROSTED, GlassMode.effective(GlassMode.FROSTED, 29, false, true));
        assertEquals(GlassMode.AURORA, GlassMode.effective(GlassMode.AURORA, 29, false, true));
    }
}
