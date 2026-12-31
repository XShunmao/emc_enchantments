package com.emc_enchantments.combat;

import com.emc_enchantments.effect.ModEffects;
import com.emc_enchantments.emc.EmcWallet;
import com.emc_enchantments.enchant.KryptonEnchantments;
import com.emc_enchantments.harvest.KryptonTags;
import com.emc_enchantments.network.NetworkHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class CombatHandler {
    private static final Map<UUID, AttackCache> ATTACKS = new HashMap<>();

    private CombatHandler() {
    }

    private record AttackCache(long gameTime, int stacks) {
    }

    public static void tickOffence(Player player) {
        if (player.level().isClientSide() || player.tickCount == 0 || player.tickCount % 100 != 0) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (!KryptonEnchantments.has(player.level(), weapon, KryptonEnchantments.DAMAGE)) {
            return;
        }
        MobEffectInstance effect = player.getEffect(ModEffects.KRYPTON_SHARPNESS);
        int stacks = effect == null ? 0 : effect.getAmplifier() + 1;
        if (stacks >= 10 || !EmcWallet.pay(player, 10)) {
            return;
        }
        player.removeEffect(ModEffects.KRYPTON_SHARPNESS);
        player.addEffect(new MobEffectInstance(ModEffects.KRYPTON_SHARPNESS, -1, stacks, false, false, true));
    }

    private static boolean shieldEligible(DamageSource source) {
        return !source.is(KryptonTags.SHIELD_EXCLUDED) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || !shieldEligible(event.getSource())) {
            return;
        }
        float raw = event.getAmount();
        if (raw <= 0) {
            return;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
        boolean shield = KryptonEnchantments.has(player.level(), chest, KryptonEnchantments.SHIELD);
        boolean buffer = KryptonEnchantments.has(player.level(), feet, KryptonEnchantments.BUFFER);
        if (shield || buffer) {
            // Vanilla damages every worn armor piece. Hold all four until the final, reduced EMC cost
            // is known; if the ability cannot pay, onDamagePre (or the tick fallback) replays the wear.
            List<ItemStack> candidates = new ArrayList<>();
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                    ItemStack armor = player.getItemBySlot(slot);
                    if (!armor.isEmpty()) {
                        candidates.add(armor);
                    }
                }
            }
            DurabilityGuard.beginArmor(player, candidates);
        }
    }

    public static void onDamagePre(LivingDamageEvent.Pre event) {
        // Offence first so the defensive cost is based on the damage that would really be dealt.
        applyKryptonDamage(event);

        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();
        if (!shieldEligible(source)) {
            DurabilityGuard.resolveArmor(player, Set.of());
            return;
        }
        float damage = event.getNewDamage();
        if (damage <= 0) {
            DurabilityGuard.resolveArmor(player, Set.of());
            return;
        }
        long cost = (long) Math.ceil(damage);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
        boolean fall = source.is(DamageTypeTags.IS_FALL);
        boolean buffer = fall && KryptonEnchantments.has(player.level(), feet, KryptonEnchantments.BUFFER);
        boolean shield = KryptonEnchantments.has(player.level(), chest, KryptonEnchantments.SHIELD);
        if (EmcWallet.balance(player) < cost) {
            DurabilityGuard.resolveArmor(player, Set.of());
            return;
        }
        if (buffer && EmcWallet.pay(player, cost)) {
            event.setNewDamage(0);
            DurabilityGuard.resolveArmor(player, equippedArmor(player, EquipmentSlot.LEGS, EquipmentSlot.FEET));
            NetworkHandler.sendHalo((net.minecraft.server.level.ServerPlayer) player);
        } else if (shield && EmcWallet.pay(player, cost)) {
            event.setNewDamage(0);
            DurabilityGuard.resolveArmor(player,
                    equippedArmor(player, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET));
            NetworkHandler.sendHalo((net.minecraft.server.level.ServerPlayer) player);
        } else {
            DurabilityGuard.resolveArmor(player, Set.of());
        }
    }

    private static void applyKryptonDamage(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getDirectEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        if (event.getEntity() == player || event.getNewDamage() <= 0) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (!KryptonEnchantments.has(player.level(), weapon, KryptonEnchantments.DAMAGE)) {
            return;
        }
        MobEffectInstance effect = player.getEffect(ModEffects.KRYPTON_SHARPNESS);
        if (effect == null) {
            return;
        }
        long now = player.level().getGameTime();
        AttackCache cache = ATTACKS.get(player.getUUID());
        int stacks;
        if (cache != null && cache.gameTime == now) {
            stacks = cache.stacks;
        } else {
            stacks = Math.min(10, effect.getAmplifier() + 1);
            player.removeEffect(ModEffects.KRYPTON_SHARPNESS);
            if (stacks > 1) {
                player.addEffect(new MobEffectInstance(ModEffects.KRYPTON_SHARPNESS, -1, stacks - 2, false, false, true));
            }
            ATTACKS.put(player.getUUID(), new AttackCache(now, stacks));
        }
        event.setNewDamage(event.getNewDamage() * (1.0f + stacks));
    }

    private static Set<ItemStack> equippedArmor(Player player, EquipmentSlot... slots) {
        Set<ItemStack> result = Collections.newSetFromMap(new IdentityHashMap<>());
        for (EquipmentSlot slot : slots) {
            ItemStack armor = player.getItemBySlot(slot);
            if (!armor.isEmpty()) {
                result.add(armor);
            }
        }
        return result;
    }
}
