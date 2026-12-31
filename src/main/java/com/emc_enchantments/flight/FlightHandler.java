package com.emc_enchantments.flight;

import com.emc_enchantments.EmcEnchantmentsMod;
import com.emc_enchantments.emc.EmcWallet;
import com.emc_enchantments.enchant.KryptonEnchantments;
import com.emc_enchantments.harvest.KryptonTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

public final class FlightHandler {
    private static final ResourceLocation SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(EmcEnchantmentsMod.MOD_ID, "elytra_flight_bonus");
    private static final String GRANTED = "emc_enchantments.flight_granted";
    private static final String METER = "emc_enchantments.flight_meter";
    private static final String SLOW_FALL = "emc_enchantments.penalty_slow_fall";
    private static final String LANDED = "emc_enchantments.penalty_landed_ticks";

    private FlightHandler() {
    }

    public static void tick(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        ItemStack leggings = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS);
        boolean magic = KryptonEnchantments.has(player.level(), leggings, KryptonEnchantments.FLIGHT);
        boolean hasEnergy = magic && EmcWallet.balance(player) >= 1;
        boolean bypassMode = player.isCreative() || player.isSpectator();
        boolean granted = data.getBoolean(GRANTED);
        boolean abilitiesChanged = false;

        if (!bypassMode) {
            // If the star merely reached zero during an accepted second, keep the active flight until
            // the next one-second charge fails. That failure, while airborne, is what triggers the penalty.
            if (magic && hasEnergy) {
                if (!player.getAbilities().mayfly) {
                    player.getAbilities().mayfly = true;
                    granted = true;
                    abilitiesChanged = true;
                } else if (data.getBoolean(GRANTED)) {
                    granted = true;
                }
            } else if (granted && (!magic || !player.getAbilities().flying)) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                granted = false;
                abilitiesChanged = true;
                data.putInt(METER, 0);
            }
        } else if (!player.getAbilities().mayfly) {
            // A persisted grant can be lost across a game-mode change; never claim flight we did not grant.
            granted = false;
        }
        data.putBoolean(GRANTED, granted);

        if (granted && !bypassMode && player.getAbilities().flying) {
            int meter = data.getInt(METER) + 1;
            if (meter >= 20) {
                meter = 0;
                if (!EmcWallet.pay(player, 1)) {
                    exhaust(player);
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                    data.putBoolean(GRANTED, false);
                    abilitiesChanged = true;
                }
            }
            data.putInt(METER, meter);
        } else {
            data.putInt(METER, 0);
        }

        applySlowFallLifetime(player, data);
        applyElytraSpeed(player, hasEnergy);
        if (abilitiesChanged) {
            player.onUpdateAbilities();
        }
    }

    private static void exhaust(Player player) {
        player.getFoodData().setFoodLevel(Math.max(0, player.getFoodData().getFoodLevel() - 10));
        player.getFoodData().setSaturation(Math.min(player.getFoodData().getSaturationLevel(), player.getFoodData().getFoodLevel()));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 60 * 60, 0, false, true, true));
        CompoundTag data = player.getPersistentData();
        data.putBoolean(SLOW_FALL, true);
        data.putInt(LANDED, 0);
        if (player.isAlive()) {
            player.hurt(player.damageSources().source(KryptonTags.FLIGHT_EXHAUSTION), 10.0f);
        }
    }

    private static void applySlowFallLifetime(Player player, CompoundTag data) {
        if (!data.getBoolean(SLOW_FALL)) {
            return;
        }
        if (player.onGround()) {
            int landed = data.getInt(LANDED) + 1;
            if (landed >= 10) {
                player.removeEffect(MobEffects.SLOW_FALLING);
                data.putBoolean(SLOW_FALL, false);
                data.putInt(LANDED, 0);
            } else {
                data.putInt(LANDED, landed);
            }
        } else {
            data.putInt(LANDED, 0);
        }
    }

    private static void applyElytraSpeed(Player player, boolean hasEnergy) {
        AttributeInstance attribute = player.getAttribute(Attributes.FLYING_SPEED);
        if (attribute == null) {
            return;
        }
        attribute.removeModifier(SPEED_ID);
        if (hasEnergy && hasElytra(player)) {
            attribute.addTransientModifier(new AttributeModifier(SPEED_ID, 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private static boolean hasElytra(Player player) {
        if (player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(KryptonTags.ELYTRAS)) {
            return true;
        }
        boolean[] found = {false};
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            var equipped = handler.getEquippedCurios();
            for (int i = 0; i < equipped.getSlots(); i++) {
                if (equipped.getStackInSlot(i).is(KryptonTags.ELYTRAS)) {
                    found[0] = true;
                    return;
                }
            }
        });
        return found[0];
    }
}
