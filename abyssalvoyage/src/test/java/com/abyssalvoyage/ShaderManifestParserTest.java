package com.abyssalvoyage.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShaderManifestParserTest {
    @Test
    void parsesValidManifestAndRejectsTraversal() {
        String ok = """
                {
                  "id": "abyssalvoyage_core",
                  "name": "Abyssal Voyage Ocean Shaders",
                  "vertex": "core/abyssalvoyage_ocean.vsh",
                  "fragment": "core/abyssalvoyage_ocean.fsh",
                  "foamIntensity": 1.35,
                  "waveBrightness": 1.10
                }
                """;
        var parsed = ShaderManifestParser.parse(ok);
        assertTrue(parsed.isValid());
        assertEquals("abyssalvoyage_core", parsed.id);
        assertEquals(1.35, parsed.foamIntensity, 1e-6);

        String bad = """
                { "id": "bad", "name": "Bad", "vertex": "../hack.vsh", "fragment": "ok.fsh" }
                """;
        assertFalse(ShaderManifestParser.parse(bad).isValid());
    }

    @Test
    void validatesBasicGlslStructure() {
        assertTrue(ShaderManifestParser.looksLikeValidGlsl("#version 150\nvoid main(){ gl_Position = vec4(0.0); }", true));
        assertTrue(ShaderManifestParser.looksLikeValidGlsl("#version 150\nout vec4 fragColor;\nvoid main(){ fragColor = vec4(1.0); }", false));
        assertFalse(ShaderManifestParser.looksLikeValidGlsl("not a shader", true));
    }
}
