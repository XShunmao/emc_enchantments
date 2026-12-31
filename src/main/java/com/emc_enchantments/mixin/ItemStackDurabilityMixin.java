package com.emc_enchantments.mixin;

import com.emc_enchantments.combat.DurabilityGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
public abstract class ItemStackDurabilityMixin {
    @Inject(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), cancellable = true)
    private void emcEnchantments$guardDurability(int amount, ServerLevel level, LivingEntity entity, java.util.function.Consumer<Item> onBreak, CallbackInfo ci) {
        if (DurabilityGuard.intercept((ItemStack) (Object) this, entity, net.minecraft.world.entity.EquipmentSlot.MAINHAND, amount)) {
            ci.cancel();
        }
    }
}
