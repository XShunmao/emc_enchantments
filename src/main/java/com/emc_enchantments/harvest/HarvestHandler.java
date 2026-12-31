package com.emc_enchantments.harvest;

import com.emc_enchantments.combat.DurabilityGuard;
import com.emc_enchantments.emc.EmcWallet;
import com.emc_enchantments.enchant.KryptonEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HarvestHandler {
    private static final Map<UUID, PendingBlock> PENDING = new HashMap<>();

    private HarvestHandler() {
    }

    private record PendingBlock(BlockPos pos, ItemStack tool, long toolToken, long expiresAt) {
    }

    public static boolean isMatureCrop(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        if (state.getBlock() instanceof NetherWartBlock) {
            return state.getValue(NetherWartBlock.AGE) >= 3;
        }
        if (state.getBlock() instanceof CocoaBlock) {
            return state.getValue(CocoaBlock.AGE) >= CocoaBlock.MAX_AGE;
        }
        if (state.getBlock() instanceof SweetBerryBushBlock) {
            return state.getValue(SweetBerryBushBlock.AGE) >= SweetBerryBushBlock.MAX_AGE;
        }
        return CaveVines.hasGlowBerries(state);
    }

    /**
     * Vanilla calls mineBlock (and therefore hurtAndBreak) after BreakEvent but before BlockDropsEvent.
     * Open the tool transaction here so a successful EMC payment can discard this block's wear instead
     * of trying to protect a later, unrelated durability call.
     */
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.level().isClientSide() || player.isCreative()) {
            return;
        }
        if (HarvestChains.inChain(player)) {
            PENDING.remove(player.getUUID());
            return;
        }
        ItemStack tool = player.getMainHandItem();
        BlockState state = event.getState();
        boolean crop = isMatureCrop(state) && KryptonEnchantments.has(player.level(), tool, KryptonEnchantments.HARVEST_CROP);
        boolean mineral = KryptonEnchantments.has(player.level(), tool, KryptonEnchantments.HARVEST_MINERAL);
        if ((!crop && !mineral) || EmcWallet.balance(player) < 1) {
            return;
        }
        long token = DurabilityGuard.beginTool(player, tool);
        PENDING.put(player.getUUID(), new PendingBlock(event.getPos().immutable(), tool, token,
                player.level().getGameTime() + 2));
    }

    public static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        // OneKeyMiner owns the whole chain transaction. Never double-process its blocks here.
        if (HarvestChains.inChain(player)) {
            PENDING.remove(player.getUUID());
            return;
        }
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = event.getState();
        ItemStack tool = player.getMainHandItem();
        PendingBlock pending = PENDING.get(player.getUUID());
        boolean toolWindow = pending != null && pending.pos.equals(pos) && pending.tool == tool;
        if (pending != null && pending.pos.equals(pos)) {
            PENDING.remove(player.getUUID());
        }
        boolean paid = false;

        if (HarvestHandler.isMatureCrop(state)
                && KryptonEnchantments.has(level, tool, KryptonEnchantments.HARVEST_CROP)) {
            if (EmcWallet.pay(player, 1)) {
                addCopies(event.getDrops(), level, pos, stack -> !stack.is(KryptonTags.CROP_UNCHANGED), 1);
                paid = true;
            }
        } else if (KryptonEnchantments.has(level, tool, KryptonEnchantments.HARVEST_MINERAL)) {
            boolean ore = state.is(KryptonTags.MINERAL_ORES);
            long cost = ore ? 5 : 1;
            if (EmcWallet.pay(player, cost)) {
                if (ore) {
                    addCopies(event.getDrops(), level, pos, stack -> stack.is(KryptonTags.MINERAL_DROPS), 5);
                }
                paid = true;
            }
        }

        if (toolWindow) {
            DurabilityGuard.resolveTool(player, pending.toolToken, paid);
        }
    }

    public static void tick(ServerPlayer player) {
        if (HarvestChains.inChain(player)) {
            return;
        }
        PendingBlock pending = PENDING.get(player.getUUID());
        if (pending != null && player.level().getGameTime() > pending.expiresAt) {
            PENDING.remove(player.getUUID());
            DurabilityGuard.resolveTool(player, pending.toolToken, false);
        }
    }

    private static void addCopies(List<ItemEntity> drops, ServerLevel level, BlockPos pos, java.util.function.Predicate<ItemStack> filter, int copies) {
        List<ItemStack> additions = new ArrayList<>();
        for (ItemEntity drop : drops) {
            ItemStack stack = drop.getItem();
            if (!stack.isEmpty() && filter.test(stack)) {
                for (int i = 0; i < copies; i++) {
                    additions.add(stack.copy());
                }
            }
        }
        for (ItemStack stack : additions) {
            ItemEntity extra = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
            extra.setDefaultPickUpDelay();
            drops.add(extra);
        }
    }
}
