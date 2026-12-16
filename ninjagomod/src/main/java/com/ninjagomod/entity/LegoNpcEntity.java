package com.ninjagomod.entity;

import com.ninjagomod.data.NinjagoCapability;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.data.QuestStage;
import com.ninjagomod.network.ModNetwork;
import com.ninjagomod.network.S2CStartCutscenePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class LegoNpcEntity extends PathfinderMob implements GeoEntity {
    public enum NpcRole {
        MASTER_WU("wu", "Master Wu", 0xFFFACC15),
        KAI_CAPTIVE("kai", "Kai — Ninja of Fire", 0xFFFF5A1F),
        JAY_CAPTIVE("jay", "Jay — Ninja of Lightning", 0xFF38BDF8),
        COLE_CAPTIVE("cole", "Cole — Ninja of Earth", 0xFFD97706),
        ZANE_CAPTIVE("zane", "Zane — Ninja of Ice", 0xFF67E8F9),
        TRAINING_DUMMY("dummy", "Training Dummy", 0xFFCBD5E1);

        private final String texKey;
        private final String title;
        private final int accent;

        NpcRole(String texKey, String title, int accent) {
            this.texKey = texKey;
            this.title = title;
            this.accent = accent;
        }

        public String getTexKey() { return texKey; }
        public String getTitle() { return title; }
        public int getAccent() { return accent; }

        public static NpcRole byName(String name) {
            for (NpcRole r : values()) {
                if (r.name().equalsIgnoreCase(name)) return r;
            }
            return MASTER_WU;
        }
    }

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WAVE_ANIM = RawAnimation.begin().thenLoop("wave");
    private static final EntityDataAccessor<String> ROLE_NAME =
            SynchedEntityData.defineId(LegoNpcEntity.class, EntityDataSerializers.STRING);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public LegoNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0F));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ROLE_NAME, NpcRole.MASTER_WU.name());
    }

    public NpcRole getRole() {
        return NpcRole.byName(this.entityData.get(ROLE_NAME));
    }

    public void setRole(NpcRole role) {
        this.entityData.set(ROLE_NAME, role.name());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (getRole() == NpcRole.TRAINING_DUMMY) {
            if (!level().isClientSide && source.getEntity() instanceof ServerPlayer sp) {
                PlayerNinjagoData data = NinjagoCapability.get(sp);
                boolean leveled = data.addMasteryXp(15);
                if (data.getSpinjitzuTicks() > 0 && data.getQuestStage() == QuestStage.TRAIN_SPINJITZU) {
                    data.advanceQuestTo(QuestStage.RESCUE_KAI_COLE);
                    data.addMasteryPoints(1);
                    sp.sendSystemMessage(Component.literal("Master Wu: Magnificent Spinjitzu! Take the Underworld Key in your Quest menu or inventory!").withStyle(ChatFormatting.GOLD));
                } else if (leveled) {
                    sp.sendSystemMessage(Component.literal("+1 Mastery Point earned from training!").withStyle(ChatFormatting.YELLOW));
                }
                ModNetwork.syncPlayerData(sp);
            }
            this.hurtTime = 10;
            return false;
        }
        return false; // Friendly story NPCs cannot be killed accidentally
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide && player instanceof ServerPlayer sp) {
            openDialogueFor(sp);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void openDialogueFor(ServerPlayer sp) {
        PlayerNinjagoData data = NinjagoCapability.get(sp);
        NpcRole role = getRole();

        S2CStartCutscenePacket packet = switch (role) {
            case MASTER_WU -> {
                if (data.getQuestStage() == QuestStage.TALK_TO_WU) {
                    yield new S2CStartCutscenePacket(getId(), role.getTitle(),
                            "Long before time had a name... Lord Garmadon forged an evil Mega-Weapon and trapped Kai, Jay, Cole, and Zane across the realms! Open your Book of Spinjitzu, choose an Element, and master Spinjitzu [C].",
                            "Begin Training (+Underworld Key)", "wu_accept_quest",
                            "Tell me about Four Arms", "wu_lore",
                            180, role.getAccent());
                }
                yield new S2CStartCutscenePacket(getId(), role.getTitle(),
                        "Remember, Ninja: press [R], [Z], [G] for Elemental Arts, [C] for Spinjitzu, and unlock Four-Arm Technique or Weapon Fusion in your Book of Spinjitzu before facing Garmadon!",
                        "Claim Missing Realm Keys", "wu_keys",
                        "Continue Journey", "close",
                        140, role.getAccent());
            }
            case KAI_CAPTIVE -> new S2CStartCutscenePacket(getId(), role.getTitle(),
                    data.isRescuedKai()
                            ? "My Sword of Fire burns bright with you, Ninja! Rescue Zane in the Never-Realm next!"
                            : "Garmadon's Skulkin ambushed me in the Underworld! Break me free and take my Sword of Fire!",
                    data.isRescuedKai() ? "Got it!" : "Free Kai & Claim Sword of Fire", "rescue_kai",
                    "Close", "close",
                    150, role.getAccent());
            case COLE_CAPTIVE -> new S2CStartCutscenePacket(getId(), role.getTitle(),
                    data.isRescuedCole()
                            ? "Shake the earth with the Scythe of Quakes! Together we can stop Garmadon!"
                            : "These obsidian chains are tough, even for Earth! Free me and take the Scythe of Quakes!",
                    data.isRescuedCole() ? "Awesome!" : "Free Cole & Claim Scythe of Quakes", "rescue_cole",
                    "Close", "close",
                    150, role.getAccent());
            case ZANE_CAPTIVE -> new S2CStartCutscenePacket(getId(), role.getTitle(),
                    data.isRescuedZane()
                            ? "My sensors confirm you carry the Shurikens of Ice. Next awaits Jay on the Dark Island."
                            : "I protected the Shurikens of Ice in this Frost Citadel. Free me and wield their freezing whirlwind!",
                    data.isRescuedZane() ? "Stay frosty!" : "Free Zane & Claim Shurikens of Ice", "rescue_zane",
                    "Never-Realm Key Check", "close",
                    150, role.getAccent());
            case JAY_CAPTIVE -> new S2CStartCutscenePacket(getId(), role.getTitle(),
                    data.isRescuedJay()
                            ? "Garmadon is right over on the Dark Throne! Merge the 4 weapons or grow Four Arms and shock him!"
                            : "Whoa, am I glad to see a friendly face! Grab the Nunchucks of Lightning before Garmadon notices!",
                    data.isRescuedJay() ? "Let's finish this!" : "Free Jay & Claim Nunchucks of Lightning", "rescue_jay",
                    "Close", "close",
                    150, role.getAccent());
            case TRAINING_DUMMY -> new S2CStartCutscenePacket(getId(), role.getTitle(),
                    "Strike this Spinjitzu Training Dummy with [C] Spinjitzu or Elemental Abilities to earn Mastery XP and unlock your Skill Tree!",
                    "Understood", "close", "", "", 100, role.getAccent());
        };

        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), packet);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Role", getRole().name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Role")) setRole(NpcRole.byName(tag.getString("Role")));
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "npc_ctrl", 4, state -> {
            if (getRole() == NpcRole.KAI_CAPTIVE || getRole() == NpcRole.JAY_CAPTIVE
                    || getRole() == NpcRole.COLE_CAPTIVE || getRole() == NpcRole.ZANE_CAPTIVE) {
                state.getController().setAnimation(WAVE_ANIM);
            } else {
                state.getController().setAnimation(IDLE_ANIM);
            }
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
