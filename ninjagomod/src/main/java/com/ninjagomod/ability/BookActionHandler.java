package com.ninjagomod.ability;

import com.ninjagomod.config.NinjagoConfig;
import com.ninjagomod.data.NinjagoCapability;
import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.data.NinjagoSkill;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.data.QuestStage;
import com.ninjagomod.entity.LegoNpcEntity;
import com.ninjagomod.network.C2SBookActionPacket;
import com.ninjagomod.network.ModNetwork;
import com.ninjagomod.registry.ModItems;
import com.ninjagomod.world.LandmarkBuilder;
import com.ninjagomod.world.NinjagoDimensions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class BookActionHandler {

    public static void handle(ServerPlayer player, C2SBookActionPacket.Action action, String payload) {
        PlayerNinjagoData data = NinjagoCapability.get(player);

        switch (action) {
            case SELECT_ELEMENT -> {
                NinjagoElement elem = NinjagoElement.byId(payload);
                if (elem == NinjagoElement.NONE) return;
                if (elem == NinjagoElement.GOLDEN) {
                    if (!data.hasAllBaseElements()) {
                        player.sendSystemMessage(Component.literal("Unlock Fire, Lightning, Earth, and Ice first to become Ninjutsu Master!").withStyle(ChatFormatting.RED));
                        return;
                    }
                    data.unlockElement(NinjagoElement.GOLDEN);
                    data.setActiveElement(NinjagoElement.GOLDEN);
                    player.sendSystemMessage(Component.literal("You have awakened GOLDEN POWER — Ninjutsu Master!").withStyle(ChatFormatting.GOLD));
                } else {
                    data.unlockElement(elem);
                    data.setActiveElement(elem);
                    player.sendSystemMessage(Component.literal("Element attuned: " + elem.getDisplayName()).withStyle(ChatFormatting.AQUA));
                }
                if (data.getQuestStage() == QuestStage.TALK_TO_WU) {
                    data.advanceQuestTo(QuestStage.TRAIN_SPINJITZU);
                }
            }
            case UNLOCK_SKILL -> {
                NinjagoSkill skill = NinjagoSkill.byId(payload);
                if (skill == null || data.hasSkill(skill)) return;
                if (skill.getParent() != null && !data.hasSkill(skill.getParent())) {
                    player.sendSystemMessage(Component.literal("Unlock prerequisite first: " + skill.getParent().getDisplayName()).withStyle(ChatFormatting.RED));
                    return;
                }
                if (skill == NinjagoSkill.NINJUTSU_MASTER && !data.hasAllBaseElements()) {
                    player.sendSystemMessage(Component.literal("Unlock all 4 base elements (Fire, Lightning, Earth, Ice) first!").withStyle(ChatFormatting.RED));
                    return;
                }
                if (data.getMasteryPoints() < skill.getCost()) {
                    player.sendSystemMessage(Component.literal("Need " + skill.getCost() + " Mastery Points!").withStyle(ChatFormatting.RED));
                    return;
                }
                data.addMasteryPoints(-skill.getCost());
                data.unlockSkill(skill);
                if (skill == NinjagoSkill.NINJUTSU_MASTER) {
                    data.unlockElement(NinjagoElement.GOLDEN);
                    data.setActiveElement(NinjagoElement.GOLDEN);
                }
                if (skill == NinjagoSkill.FOUR_ARM_TECHNIQUE || skill == NinjagoSkill.WEAPON_FUSION) {
                    if (data.getQuestStage() == QuestStage.FORGE_POWER) {
                        data.advanceQuestTo(QuestStage.DEFEAT_GARMADON);
                    }
                }
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9F, 1.2F);
                player.sendSystemMessage(Component.literal("Skill Unlocked: " + skill.getDisplayName()).withStyle(ChatFormatting.GREEN));
            }
            case TOGGLE_FOUR_ARMS -> {
                if (!NinjagoConfig.SERVER.allowFourArmsMode.get()) {
                    player.sendSystemMessage(Component.literal("Four-Arms Mode is disabled by server admin.").withStyle(ChatFormatting.RED));
                    return;
                }
                if (!data.hasSkill(NinjagoSkill.FOUR_ARM_TECHNIQUE)) {
                    player.sendSystemMessage(Component.literal("Unlock 'Four-Arm Technique' in the Skill Tree first!").withStyle(ChatFormatting.YELLOW));
                    return;
                }
                data.setFourArmsActive(!data.isFourArmsActive());
                if (data.isFourArmsActive() && data.getQuestStage() == QuestStage.FORGE_POWER) {
                    data.advanceQuestTo(QuestStage.DEFEAT_GARMADON);
                }
                ModNetwork.syncPlayerDataToTracking(player);
                player.sendSystemMessage(Component.literal("Four-Arms Technique: " + (data.isFourArmsActive() ? "ACTIVATED" : "Deactivated")).withStyle(ChatFormatting.GOLD));
            }
            case MERGE_WEAPONS -> {
                if (!data.hasSkill(NinjagoSkill.WEAPON_FUSION)) {
                    player.sendSystemMessage(Component.literal("Unlock 'Golden Weapon Fusion' in the Skill Tree first!").withStyle(ChatFormatting.YELLOW));
                    return;
                }
                if (!AbilityManager.hasAllFourGoldenWeapons(player)) {
                    player.sendSystemMessage(Component.literal("Carry all 4 Golden Weapons in your inventory to merge them!").withStyle(ChatFormatting.RED));
                    return;
                }
                removeOne(player, ModItems.SWORD_OF_FIRE.get());
                removeOne(player, ModItems.NUNCHUCKS_OF_LIGHTNING.get());
                removeOne(player, ModItems.SCYTHE_OF_QUAKES.get());
                removeOne(player, ModItems.SHURIKENS_OF_ICE.get());
                giveOrDrop(player, new ItemStack(ModItems.GOLDEN_MEGA_WEAPON.get()));
                if (data.getQuestStage() == QuestStage.FORGE_POWER) {
                    data.advanceQuestTo(QuestStage.DEFEAT_GARMADON);
                }
                player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 1.0F, 1.2F);
                player.sendSystemMessage(Component.literal("Merged the 4 Golden Weapons into the GOLDEN MEGA-WEAPON!").withStyle(ChatFormatting.GOLD));
            }
            case SPLIT_MEGA_WEAPON -> {
                if (!AbilityManager.hasItem(player, ModItems.GOLDEN_MEGA_WEAPON.get())) {
                    player.sendSystemMessage(Component.literal("You need the Golden Mega-Weapon in your inventory to split it.").withStyle(ChatFormatting.RED));
                    return;
                }
                removeOne(player, ModItems.GOLDEN_MEGA_WEAPON.get());
                giveOrDrop(player, new ItemStack(ModItems.SWORD_OF_FIRE.get()));
                giveOrDrop(player, new ItemStack(ModItems.NUNCHUCKS_OF_LIGHTNING.get()));
                giveOrDrop(player, new ItemStack(ModItems.SCYTHE_OF_QUAKES.get()));
                giveOrDrop(player, new ItemStack(ModItems.SHURIKENS_OF_ICE.get()));
                player.sendSystemMessage(Component.literal("Split Golden Mega-Weapon back into the 4 Golden Weapons.").withStyle(ChatFormatting.YELLOW));
            }
            case TRAVEL_DIMENSION -> {
                ServerLevel target = switch (payload) {
                    case "underworld" -> player.server.getLevel(NinjagoDimensions.UNDERWORLD);
                    case "never_realm" -> player.server.getLevel(NinjagoDimensions.NEVER_REALM);
                    case "dark_island" -> player.server.getLevel(NinjagoDimensions.DARK_ISLAND);
                    default -> player.server.getLevel(NinjagoDimensions.OVERWORLD);
                };
                if (target != null) {
                    LandmarkBuilder.teleportToRealm(player, target);
                }
            }
            case SUMMON_WU -> {
                ServerLevel sl = player.serverLevel();
                LandmarkBuilder.spawnNpc(sl, player.blockPosition().relative(player.getDirection(), 2),
                        LegoNpcEntity.NpcRole.MASTER_WU, "Master Wu");
                player.sendSystemMessage(Component.literal("Master Wu has arrived before you.").withStyle(ChatFormatting.GOLD));
            }
        }

        ModNetwork.syncPlayerData(player);
    }

    private static void removeOne(ServerPlayer player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) {
                st.shrink(1);
                return;
            }
        }
    }

    public static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private BookActionHandler() {}
}
