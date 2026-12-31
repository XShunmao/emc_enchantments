package com.emc_enchantments.harvest;

import com.emc_enchantments.combat.DurabilityGuard;
import com.emc_enchantments.emc.EmcWallet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side bridge between OneKeyMiner's pre/post events and the two harvest enchantments.
 * While a chain is open, the normal per-block handler stays out of the way.
 */
public final class HarvestChains {
    private static final Map<UUID, Chain> CHAINS = new HashMap<>();

    private HarvestChains() {
    }

    private enum Kind {CROP, MINERAL}

    private static final class Chain {
        final Kind kind;
        final ItemStack tool;
        final boolean durabilityProtected;
        final long toolToken;
        final long expiresAt;
        final Map<BlockPos, Integer> costs;

        Chain(Kind kind, ItemStack tool, boolean durabilityProtected, long toolToken, long expiresAt, Map<BlockPos, Integer> costs) {
            this.kind = kind;
            this.tool = tool;
            this.durabilityProtected = durabilityProtected;
            this.toolToken = toolToken;
            this.expiresAt = expiresAt;
            this.costs = costs;
        }
    }

    public static boolean inChain(ServerPlayer player) {
        return CHAINS.containsKey(player.getUUID());
    }

    public static void beginCrop(ServerPlayer player, ItemStack tool, Set<BlockPos> eligibleCrops) {
        close(player, false);
        DurabilityGuard.cancelTool(player);
        Map<BlockPos, Integer> costs = new HashMap<>();
        for (BlockPos pos : eligibleCrops) {
            costs.put(pos.immutable(), 1);
        }
        boolean protect = !costs.isEmpty() && EmcWallet.balance(player) >= costs.size();
        long token = protect ? DurabilityGuard.beginTool(player, tool) : 0;
        CHAINS.put(player.getUUID(), new Chain(Kind.CROP, tool, protect, token, player.level().getGameTime() + 40, costs));
    }

    public static void beginMineral(ServerPlayer player, ItemStack tool, Map<BlockPos, Integer> costs) {
        close(player, false);
        DurabilityGuard.cancelTool(player);
        Map<BlockPos, Integer> copy = new HashMap<>();
        costs.forEach((pos, cost) -> copy.put(pos.immutable(), cost));
        long total = copy.values().stream().mapToLong(Integer::longValue).sum();
        boolean protect = total > 0 && EmcWallet.balance(player) >= total;
        long token = protect ? DurabilityGuard.beginTool(player, tool) : 0;
        CHAINS.put(player.getUUID(), new Chain(Kind.MINERAL, tool, protect, token, player.level().getGameTime() + 40, copy));
    }

    public static void endCrop(ServerPlayer player, List<BlockPos> successPositions, List<ItemStack> drops, int durabilityUsed) {
        Chain chain = CHAINS.remove(player.getUUID());
        if (chain == null || chain.kind != Kind.CROP) {
            return;
        }
        Set<BlockPos> success = new HashSet<>(successPositions);
        int actual = 0;
        for (BlockPos pos : chain.costs.keySet()) {
            if (success.contains(pos)) {
                actual++;
            }
        }
        boolean paid = chain.durabilityProtected && actual > 0 && EmcWallet.pay(player, actual);
        if (paid) {
            DurabilityGuard.resolveTool(player, chain.toolToken, true);
            restoreChainTool(player, chain.tool, durabilityUsed);
            giveBonus(player, drops, 1, false);
        } else {
            DurabilityGuard.resolveTool(player, chain.toolToken, false);
        }
    }

    public static void endMineral(ServerPlayer player, List<BlockPos> successPositions, List<ItemStack> drops, int durabilityUsed) {
        Chain chain = CHAINS.remove(player.getUUID());
        if (chain == null || chain.kind != Kind.MINERAL) {
            return;
        }
        long actual = 0;
        for (BlockPos pos : successPositions) {
            actual += chain.costs.getOrDefault(pos, 0);
        }
        boolean paid = chain.durabilityProtected && actual > 0 && EmcWallet.pay(player, actual);
        if (paid) {
            DurabilityGuard.resolveTool(player, chain.toolToken, true);
            restoreChainTool(player, chain.tool, durabilityUsed);
            giveBonus(player, drops, 5, true);
        } else {
            DurabilityGuard.resolveTool(player, chain.toolToken, false);
        }
    }

    public static void tick(ServerPlayer player) {
        Chain chain = CHAINS.get(player.getUUID());
        if (chain != null && player.level().getGameTime() > chain.expiresAt) {
            close(player, false);
        }
    }

    /** Used if a chain is cancelled without a post event. */
    public static void close(ServerPlayer player, boolean paid) {
        Chain old = CHAINS.remove(player.getUUID());
        if (old != null && old.durabilityProtected) {
            DurabilityGuard.resolveTool(player, old.toolToken, paid);
        }
    }

    public static void giveBonus(ServerPlayer player, List<ItemStack> drops, int extraCopies, boolean mineralOnly) {
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            boolean skip = mineralOnly
                    ? !drop.is(KryptonTags.MINERAL_DROPS)
                    : drop.is(KryptonTags.CROP_UNCHANGED);
            if (skip) {
                continue;
            }
            for (int i = 0; i < extraCopies; i++) {
                ItemStack bonus = drop.copy();
                if (!player.getInventory().add(bonus)) {
                    player.drop(bonus, false);
                }
            }
        }
    }

    /**
     * OneKeyMiner applies its chain wear directly with ItemStack#setDamageValue (not hurtAndBreak),
     * so the reported wear is returned after a successful EMC transaction.
     */
    private static void restoreChainTool(ServerPlayer player, ItemStack expected, int durabilityUsed) {
        if (durabilityUsed <= 0) {
            return;
        }
        ItemStack tool = player.getMainHandItem();
        if (!tool.isEmpty() && tool == expected) {
            tool.setDamageValue(Math.max(0, tool.getDamageValue() - durabilityUsed));
        }
    }
}
