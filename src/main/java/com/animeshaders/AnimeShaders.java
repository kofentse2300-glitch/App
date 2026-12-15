package com.animeshaders;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(AnimeShaders.MODID)
public class AnimeShaders {
    public static final String MODID = "animeshaders";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AnimeShaders() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, AnimeConfig.SPEC);
    }
}
