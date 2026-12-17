package com.grandlinefruits.client;

import com.grandlinefruits.GrandLineFruitsMod;
import com.grandlinefruits.item.GumGumFruitItem;
import com.grandlinefruits.item.StrawHatItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoItemRenderer;

import java.util.function.Consumer;

public final class ClientRendererHooks {
    private ClientRendererHooks() {}

    public static boolean isLocalOrHatHolding(AnimationState<?> state) {
        return ClientFruitState.isHatIdleActive();
    }

    public static void initGumGumFruitClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GeoItemRenderer<GumGumFruitItem> renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new GeoItemRenderer<>(new GeoModel<>() {
                        @Override
                        public ResourceLocation getModelResource(GumGumFruitItem animatable) {
                            return new ResourceLocation(GrandLineFruitsMod.MOD_ID, "geo/gum_gum_fruit.geo.json");
                        }

                        @Override
                        public ResourceLocation getTextureResource(GumGumFruitItem animatable) {
                            return new ResourceLocation(GrandLineFruitsMod.MOD_ID, "textures/entity/gum_gum_fruit_3d.png");
                        }

                        @Override
                        public ResourceLocation getAnimationResource(GumGumFruitItem animatable) {
                            return new ResourceLocation(GrandLineFruitsMod.MOD_ID, "animations/gum_gum_fruit.animation.json");
                        }
                    });
                }
                return this.renderer;
            }
        });
    }

    public static void initStrawHatClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GeoArmorRenderer<StrawHatItem> armorRenderer;

            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
                                                                   EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (this.armorRenderer == null) {
                    this.armorRenderer = new GeoArmorRenderer<>(new GeoModel<>() {
                        @Override
                        public ResourceLocation getModelResource(StrawHatItem animatable) {
                            return new ResourceLocation(GrandLineFruitsMod.MOD_ID, "geo/straw_hat.geo.json");
                        }

                        @Override
                        public ResourceLocation getTextureResource(StrawHatItem animatable) {
                            return new ResourceLocation(GrandLineFruitsMod.MOD_ID, "textures/armor/straw_hat.png");
                        }

                        @Override
                        public ResourceLocation getAnimationResource(StrawHatItem animatable) {
                            return new ResourceLocation(GrandLineFruitsMod.MOD_ID, "animations/straw_hat.animation.json");
                        }
                    });
                }
                this.armorRenderer.prepForRender(livingEntity, itemStack, equipmentSlot, original);
                return this.armorRenderer;
            }
        });
    }
}
