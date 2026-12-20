package com.abyssalvoyage;

import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(AbyssalVoyage.MOD_ID)
public class AbyssalVoyage {
    public static final String MOD_ID = "abyssalvoyage";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public AbyssalVoyage() {
        LOGGER.info("Abyssal Voyage skeleton loaded");
    }
}
