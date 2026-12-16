package com.ninjagomod.ability;

import com.ninjagomod.data.NinjagoCapability;
import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.data.QuestStage;
import com.ninjagomod.network.ModNetwork;
import com.ninjagomod.registry.ModItems;
import com.ninjagomod.world.LandmarkBuilder;
import com.ninjagomod.world.NinjagoDimensions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class DialogueActionHandler {

    public static void handle(ServerPlayer player, int npcEntityId, String choiceId) {
        if ("close".equals(choiceId) || choiceId.isEmpty()) return;
        PlayerNinjagoData data = NinjagoCapability.get(player);

        switch (choiceId) {
            case "wu_accept_quest" -> {
                data.advanceQuestTo(QuestStage.TRAIN_SPINJITZU);
                if (!AbilityManager.hasItem(player, ModItems.UNDERWORLD_KEY.get())) {
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.UNDERWORLD_KEY.get()));
                }
                if (!AbilityManager.hasItem(player, ModItems.NINJAGO_RETURN_SCROLL.get())) {
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.NINJAGO_RETURN_SCROLL.get()));
                }
                data.addMasteryPoints(1);
                player.sendSystemMessage(Component.literal("Quest Started! Choose an Element in your Book of Spinjitzu & train [C] Spinjitzu!").withStyle(ChatFormatting.GOLD));
            }
            case "wu_lore" -> {
                player.sendSystemMessage(Component.literal("Master Wu: Only one who masters Elemental Surge can awaken Four-Arm Technique to wield all 4 Golden Weapons at once, or fuse them into the Golden Mega-Weapon!").withStyle(ChatFormatting.YELLOW));
            }
            case "wu_keys" -> {
                if (!AbilityManager.hasItem(player, ModItems.UNDERWORLD_KEY.get())) {
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.UNDERWORLD_KEY.get()));
                }
                if (data.isRescuedKai() && data.isRescuedCole() && !AbilityManager.hasItem(player, ModItems.NEVER_REALM_KEY.get())) {
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.NEVER_REALM_KEY.get()));
                }
                if (data.isRescuedZane() && !AbilityManager.hasItem(player, ModItems.DARK_ISLAND_KEY.get())) {
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.DARK_ISLAND_KEY.get()));
                }
                player.sendSystemMessage(Component.literal("Master Wu restored your Realm Keys!").withStyle(ChatFormatting.AQUA));
            }
            case "rescue_kai" -> {
                if (!data.isRescuedKai()) {
                    data.setRescuedKai(true);
                    data.unlockElement(NinjagoElement.FIRE);
                    data.addMasteryPoints(1);
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.SWORD_OF_FIRE.get()));
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.FIRE_GI_CHESTPLATE.get()));
                    player.sendSystemMessage(Component.literal("Rescued Kai! Obtained Sword of Fire & Fire Gi Chestplate!").withStyle(ChatFormatting.RED));
                }
                checkUnderworldClear(player, data);
            }
            case "rescue_cole" -> {
                if (!data.isRescuedCole()) {
                    data.setRescuedCole(true);
                    data.unlockElement(NinjagoElement.EARTH);
                    data.addMasteryPoints(1);
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.SCYTHE_OF_QUAKES.get()));
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.EARTH_GI_CHESTPLATE.get()));
                    player.sendSystemMessage(Component.literal("Rescued Cole! Obtained Scythe of Quakes & Earth Gi Chestplate!").withStyle(ChatFormatting.GOLD));
                }
                checkUnderworldClear(player, data);
            }
            case "rescue_zane" -> {
                if (!data.isRescuedZane()) {
                    data.setRescuedZane(true);
                    data.unlockElement(NinjagoElement.ICE);
                    data.addMasteryPoints(1);
                    data.advanceQuestTo(QuestStage.RESCUE_JAY);
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.SHURIKENS_OF_ICE.get()));
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.DARK_ISLAND_KEY.get()));
                    player.sendSystemMessage(Component.literal("Rescued Zane! Obtained Shurikens of Ice & Dark Island Key!").withStyle(ChatFormatting.AQUA));
                }
            }
            case "rescue_jay" -> {
                if (!data.isRescuedJay()) {
                    data.setRescuedJay(true);
                    data.unlockElement(NinjagoElement.LIGHTNING);
                    data.addMasteryPoints(2);
                    data.advanceQuestTo(QuestStage.FORGE_POWER);
                    BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.NUNCHUCKS_OF_LIGHTNING.get()));
                    player.sendSystemMessage(Component.literal("Rescued Jay! Obtained Nunchucks of Lightning! Open your Tome to unlock Four-Arms or Merge Weapons!").withStyle(ChatFormatting.BLUE));
                }
            }
            case "victory_return" -> {
                ServerLevel overworld = player.server.getLevel(NinjagoDimensions.OVERWORLD);
                if (overworld != null) {
                    LandmarkBuilder.teleportToRealm(player, overworld);
                }
            }
            default -> {}
        }

        ModNetwork.syncPlayerData(player);
    }

    private static void checkUnderworldClear(ServerPlayer player, PlayerNinjagoData data) {
        if (data.isRescuedKai() && data.isRescuedCole()) {
            data.advanceQuestTo(QuestStage.RESCUE_ZANE);
            if (!AbilityManager.hasItem(player, ModItems.NEVER_REALM_KEY.get())) {
                BookActionHandler.giveOrDrop(player, new ItemStack(ModItems.NEVER_REALM_KEY.get()));
                player.sendSystemMessage(Component.literal("Both Kai & Cole freed! Obtained the Never-Realm Key!").withStyle(ChatFormatting.AQUA));
            }
        }
    }

    private DialogueActionHandler() {}
}
