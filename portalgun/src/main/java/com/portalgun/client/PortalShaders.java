package com.portalgun.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.portalgun.PortalGunMod;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

public final class PortalShaders {
    @Nullable
    private static ShaderInstance portalViewShader;

    private PortalShaders() {}

    public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(
            new ShaderInstance(
                event.getResourceProvider(),
                new ResourceLocation(PortalGunMod.MOD_ID, "portal_view"),
                DefaultVertexFormat.POSITION_COLOR_TEX
            ),
            shader -> portalViewShader = shader
        );
    }

    @Nullable
    public static ShaderInstance getPortalViewShader() {
        return portalViewShader;
    }
}
