package com.emc_enchantments.mixin;

import com.emc_enchantments.infusion.KryptonInfusionCosts;
import fuzs.enchantinginfuser.world.inventory.InfuserMenu;
import fuzs.enchantinginfuser.util.ModEnchantmentHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

@Mixin(InfuserMenu.class)
public abstract class InfuserMenuMixin {
    @Shadow
    private ItemEnchantments getOriginalEnchantments() {
        throw new AssertionError();
    }

    /**
     * The Infuser's default target predicate rejects non-damageable items such as Krypton stars,
     * and its book option is disabled by default. Krypton stars and books are handled by this mod.
     */
    @Inject(method = "mayEnchantStack", at = @At("HEAD"), cancellable = true)
    private void emcEnchantments$allowSupportedTargets(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (KryptonInfusionCosts.needsTargetAllowance(stack)) {
            cir.setReturnValue(true);
        }
    }

    /**
     * If Infuser books are disabled in its config, open only the Krypton subset for book targets.
     * With Infuser books enabled, its full book list stays available and the Krypton entries are
     * simply included among them.
     */
    @Redirect(
            method = "initializeEnchantmentMaps",
            at = @At(
                    value = "INVOKE",
                    target = "Lfuzs/enchantinginfuser/util/ModEnchantmentHelper;getEnchantmentsForItem(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/tags/TagKey;Z)Ljava/util/Collection;"
            )
    )
    private Collection<Holder<Enchantment>> emcEnchantments$bookEnchantments(
            RegistryAccess registries, ItemStack target, TagKey<Enchantment> tag, boolean allowAnvilEnchantments) {
        Collection<Holder<Enchantment>> available =
                ModEnchantmentHelper.getEnchantmentsForItem(registries, target, tag, allowAnvilEnchantments);
        InfuserMenu self = (InfuserMenu) (Object) this;
        if (KryptonInfusionCosts.isBookTarget(target) && !self.getConfig().allowBooks) {
            return available.stream().filter(KryptonInfusionCosts::isKrypton).toList();
        }
        return available;
    }

    @Inject(method = "calculateEnchantingCost", at = @At("RETURN"), cancellable = true)
    private void emcEnchantments$exactCost(CallbackInfoReturnable<Integer> cir) {
        InfuserMenu self = (InfuserMenu) (Object) this;
        ItemEnchantments pending = self.getItemEnchantments();
        ItemEnchantments original = this.getOriginalEnchantments();
        int exact = KryptonInfusionCosts.exactCost(pending, original);
        if (exact >= 0) {
            cir.setReturnValue(exact);
        }
    }

    @Inject(method = "clickEnchantButton", at = @At("HEAD"), cancellable = true)
    private void emcEnchantments$validate(net.minecraft.world.entity.player.Player player, CallbackInfoReturnable<Boolean> cir) {
        InfuserMenu self = (InfuserMenu) (Object) this;
        if (!KryptonInfusionCosts.validOperation(self.getItemEnchantments(), this.getOriginalEnchantments())) {
            cir.setReturnValue(false);
            cir.cancel();
        }
    }
}
