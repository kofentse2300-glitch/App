package dev.saint.item;

import dev.saint.story.Story;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Read to jump to the last waypoint you touched. */
public class WaypointScroll extends Item {
    public WaypointScroll(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (!level.isClientSide && p instanceof ServerPlayer sp) {
            Story.recall(sp);
            return InteractionResultHolder.consume(s);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }
}
