package com.shangrilafrontier.item;

import com.shangrilafrontier.client.SLFWeaponItemRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

public class SLFArmorItem extends ArmorItem {
    public final boolean isVorpalMask;
    private final String loreLine;

    public SLFArmorItem(ArmorMaterial mat, Type type, boolean isVorpalMask, String loreLine) {
        super(mat, type, new Properties().stacksTo(1));
        this.isVorpalMask = isVorpalMask;
        this.loreLine = loreLine;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("\u00a77" + loreLine));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (isVorpalMask) {
            consumer.accept(new IClientItemExtensions() {
                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return SLFWeaponItemRenderer.getInstance();
                }
            });
        }
    }
}
