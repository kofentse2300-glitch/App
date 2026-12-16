package dev.saint;

import dev.saint.entity.Ents;
import dev.saint.entity.Kind;
import dev.saint.entity.SfMonster;
import dev.saint.entity.SfNpc;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SaintFrontier.ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Events {
    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(Ents.NPC.get(), SfNpc.attributes().build());
        for (Kind k : Kind.values()) e.put(Ents.MON.get(k).get(), SfMonster.attributes(k).build());
    }

    private Events() {
    }
}
