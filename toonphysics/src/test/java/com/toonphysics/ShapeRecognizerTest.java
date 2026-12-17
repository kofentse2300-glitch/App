package com.toonphysics;

import com.toonphysics.core.DoodleKind;
import com.toonphysics.core.ShapeRecognizer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ShapeRecognizerTest {
    @Test
    void recognizesAllBuiltInStencils() {
        for (DoodleKind kind : DoodleKind.values()) {
            byte[] stencil = ShapeRecognizer.stencil(kind);
            assertEquals(ShapeRecognizer.PIXEL_COUNT, stencil.length);
            assertFalse(ShapeRecognizer.isEmpty(stencil));
            ShapeRecognizer.Detection det = ShapeRecognizer.classify(stencil);
            assertEquals(kind, det.kind(), "Expected " + kind + " but got " + det.kind() + " (" + det.reason() + ")");
        }
    }

    @Test
    void emptyAndTinyDrawingsFallbackToCreature() {
        assertTrue(ShapeRecognizer.isEmpty(new byte[256]));
        assertEquals(DoodleKind.CREATURE, ShapeRecognizer.classify(new byte[256]).kind());
    }

    @Test
    void abgrSwapsRedAndBlueFromArgb() {
        // Red index = 3 -> ARGB 0xFFE03131 -> ABGR 0xFF3131E0
        assertEquals(0xFF3131E0, ShapeRecognizer.abgrFor((byte) 3));
    }
}
