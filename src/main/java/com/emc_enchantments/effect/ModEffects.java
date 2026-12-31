package com.emc_enchantments.effect;

import com.emc_enchantments.EmcEnchantmentsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, EmcEnchantmentsMod.MOD_ID);

    /** A display-only buff: all damage math is performed in OffenseHandler. */
    public static final DeferredHolder<MobEffect, MobEffect> KRYPTON_SHARPNESS =
            EFFECTS.register("krypton_sharpness", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x9AD0BC) {
            });
}
