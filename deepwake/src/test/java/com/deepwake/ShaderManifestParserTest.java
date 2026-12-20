package com.deepwake.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShaderManifestParserTest {
    @Test
    void parsesValidManifestAndRejectsTraversal() {
        String ok = """
                {
                  "id": "deepwake_core",
                  "name": "Deepwake Ocean Shaders",
                  "vertex": "core/deepwake_ocean.vsh",
                  "fragment": "core/deepwake_ocean.fsh",
                  "foamIntensity": 1.35,
                  "waveBrightness": 1.10
                }
                """;
        var parsed = ShaderManifestParser.parse(ok);
        assertTrue(parsed.isValid());
        assertEquals("deepwake_core", parsed.id);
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
