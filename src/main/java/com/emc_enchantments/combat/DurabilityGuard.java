package com.emc_enchantments.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Small, server-thread-only transaction coordinator for vanilla durability calls that happen
 * before our EMC decision. A suppressed call is either discarded after payment or replayed if
 * the ability did not activate. This also keeps an item from breaking prematurely.
 */
public final class DurabilityGuard {
    private static final Map<UUID, ArmorTxn> ARMOR = new HashMap<>();
    private static final Map<UUID, ToolTxn> TOOLS = new HashMap<>();
    private static long nextToolToken;

    private DurabilityGuard() {
    }

    private record HeldCall(ItemStack stack, int amount, LivingEntity entity, EquipmentSlot slot) {
    }

    private static final class ArmorTxn {
        final List<ItemStack> candidates;
        final List<HeldCall> held = new ArrayList<>();
        final long expiresAt;

        ArmorTxn(List<ItemStack> candidates, long expiresAt) {
            this.candidates = candidates;
            this.expiresAt = expiresAt;
        }
    }

    private static final class ToolTxn {
        final long token;
        final ItemStack tool;
        final List<HeldCall> held = new ArrayList<>();

        ToolTxn(long token, ItemStack tool) {
            this.token = token;
            this.tool = tool;
        }
    }

    public static void beginArmor(Player player, List<ItemStack> candidates) {
        resolveArmor(player, java.util.Set.of());
        if (!candidates.isEmpty()) {
            ARMOR.put(player.getUUID(), new ArmorTxn(new ArrayList<>(candidates), player.level().getGameTime() + 2));
        }
    }

    public static void resolveArmor(Player player, java.util.Set<ItemStack> protectedStacks) {
        ArmorTxn txn = ARMOR.remove(player.getUUID());
        if (txn == null) {
            return;
        }
        Map<ItemStack, Boolean> keep = new IdentityHashMap<>();
        for (ItemStack stack : protectedStacks) {
            keep.put(stack, Boolean.TRUE);
        }
        for (HeldCall call : txn.held) {
            if (!keep.containsKey(call.stack)) {
                replay(call);
            }
        }
    }

    /**
     * Starts a tool payment window before the tool's durability is processed. Any wear is held
     * until the matching harvest event either pays for the bonus or asks for the wear to be replayed.
     */
    public static long beginTool(Player player, ItemStack tool) {
        cancelTool(player);
        long token = ++nextToolToken;
        TOOLS.put(player.getUUID(), new ToolTxn(token, tool));
        return token;
    }

    /** Settles only the transaction identified by the token; a newer chain transaction is left alone. */
    public static void resolveTool(Player player, long token, boolean keepTool) {
        ToolTxn txn = TOOLS.get(player.getUUID());
        if (txn == null || txn.token != token) {
            return;
        }
        TOOLS.remove(player.getUUID());
        if (!keepTool) {
            replayHeld(txn);
        }
    }

    /** Replays and closes whichever tool transaction is active, e.g. before a chain replaces it. */
    public static void cancelTool(Player player) {
        ToolTxn txn = TOOLS.remove(player.getUUID());
        if (txn != null) {
            replayHeld(txn);
        }
    }

    /**
     * Called from the ItemStack durability mixin. Returns true when vanilla must not perform the
     * durability change right now.
     */
    public static boolean intercept(ItemStack stack, LivingEntity entity, EquipmentSlot slot, int amount) {
        if (!(entity instanceof Player player) || player.level().isClientSide()) {
            return false;
        }
        UUID id = player.getUUID();
        ToolTxn tool = TOOLS.get(id);
        if (tool != null && tool.tool == stack) {
            tool.held.add(new HeldCall(stack, amount, entity, slot));
            return true;
        }
        ArmorTxn armor = ARMOR.get(id);
        if (armor != null) {
            for (ItemStack candidate : armor.candidates) {
                if (candidate == stack) {
                    armor.held.add(new HeldCall(stack, amount, entity, armorSlot(player, stack)));
                    return true;
                }
            }
        }
        return false;
    }

    public static void onPlayerTick(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        long now = player.level().getGameTime();
        ArmorTxn armor = ARMOR.get(player.getUUID());
        if (armor != null && now > armor.expiresAt) {
            resolveArmor(player, java.util.Set.of());
        }
    }

    private static void replayHeld(ToolTxn txn) {
        for (HeldCall call : txn.held) {
            replay(call);
        }
    }

    private static void replay(HeldCall call) {
        call.stack.hurtAndBreak(call.amount, call.entity, call.slot);
    }

    private static EquipmentSlot armorSlot(Player player, ItemStack stack) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && player.getItemBySlot(slot) == stack) {
                return slot;
            }
        }
        return EquipmentSlot.CHEST;
    }
}
