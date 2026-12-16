package dev.saint.story;

import dev.saint.Reg;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the merchants sell, in gold coins. */
public final class Shop {
    public record Ware(String item, int price) {
    }

    public static final Map<String, List<Ware>> STOCK = new LinkedHashMap<>();

    static {
        STOCK.put("bo", List.of(new Ware("saintfrontier:waypoint_scroll", 6), new Ware("saintfrontier:wind_glider", 40), new Ware("saintfrontier:dockside_grill", 4),
                new Ware("saintfrontier:oni_bun", 4), new Ware("saintfrontier:elf_stew", 5), new Ware("saintfrontier:dragon_jerky", 4)));
        STOCK.put("selka", List.of(new Ware("saintfrontier:dockside_grill", 3), new Ware("saintfrontier:fish_scale", 8), new Ware("saintfrontier:waypoint_scroll", 7)));
        STOCK.put("skarn", List.of(new Ware("saintfrontier:dragon_jerky", 3), new Ware("saintfrontier:dragon_scale_item", 10), new Ware("minecraft:iron_sword", 25)));
        STOCK.put("mei", List.of(new Ware("saintfrontier:oni_bun", 3), new Ware("saintfrontier:oni_coal", 8), new Ware("minecraft:torch", 1)));
    }

    public static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
    }

    public static int coins(ServerPlayer p) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(Reg.GOLD_COIN.get())) n += s.getCount();
        return n;
    }

    public static boolean pay(ServerPlayer p, int amount) {
        if (coins(p) < amount) return false;
        int left = amount;
        for (ItemStack s : p.getInventory().items) {
            if (left <= 0) break;
            if (s.is(Reg.GOLD_COIN.get())) {
                int t = Math.min(left, s.getCount());
                s.shrink(t);
                left -= t;
            }
        }
        return true;
    }

    public static void give(ServerPlayer p, String id, int n) {
        Item it = item(id);
        if (it == null) return;
        ItemStack st = new ItemStack(it, n);
        if (!p.getInventory().add(st)) p.drop(st, false);
    }

    public static String name(String id) {
        Item it = item(id);
        return it == null ? id : new ItemStack(it).getHoverName().getString();
    }

    private Shop() {
    }
}
