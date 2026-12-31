package com.emc_enchantments.harvest;

import com.emc_enchantments.enchant.KryptonEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.xiyu.onekeyminer.api.event.ChainEvents;
import org.xiyu.onekeyminer.api.event.PostActionEvent;
import org.xiyu.onekeyminer.api.event.PreActionEvent;
import org.xiyu.onekeyminer.chain.ChainActionType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** This class is loaded only when OneKeyMiner is present. */
public final class OneKeyMinerCompat {
    private OneKeyMinerCompat() {
    }

    public static void register() {
        ChainEvents.registerPreActionListener(OneKeyMinerCompat::pre);
        ChainEvents.registerPostActionListener(OneKeyMinerCompat::post);
    }

    private static void pre(PreActionEvent event) {
        ServerPlayer player = event.getPlayer();
        if (player == null || player.level().isClientSide()) {
            return;
        }
        var tool = player.getMainHandItem();
        if (event.getActionType() == ChainActionType.HARVESTING
                && KryptonEnchantments.has(player.level(), tool, KryptonEnchantments.HARVEST_CROP)) {
            Set<BlockPos> eligible = new HashSet<>();
            for (BlockPos pos : event.getTargetPositions()) {
                if (HarvestHandler.isMatureCrop(event.getLevel().getBlockState(pos))) {
                    eligible.add(pos);
                }
            }
            HarvestChains.beginCrop(player, tool, eligible);
        } else if (event.getActionType() == ChainActionType.MINING
                && KryptonEnchantments.has(player.level(), tool, KryptonEnchantments.HARVEST_MINERAL)) {
            Map<BlockPos, Integer> costs = new HashMap<>();
            for (BlockPos pos : event.getTargetPositions()) {
                var state = event.getLevel().getBlockState(pos);
                costs.put(pos, state.is(KryptonTags.MINERAL_ORES) ? 5 : 1);
            }
            HarvestChains.beginMineral(player, tool, costs);
        }
    }

    private static void post(PostActionEvent event) {
        ServerPlayer player = event.getPlayer();
        if (player == null || player.level().isClientSide()) {
            return;
        }
        if (event.getActionType() == ChainActionType.HARVESTING) {
            HarvestChains.endCrop(player, event.getSuccessPositions(), event.getCollectedDrops(), event.getDurabilityUsed());
        } else if (event.getActionType() == ChainActionType.MINING) {
            HarvestChains.endMineral(player, event.getSuccessPositions(), event.getCollectedDrops(), event.getDurabilityUsed());
        }
    }
}
