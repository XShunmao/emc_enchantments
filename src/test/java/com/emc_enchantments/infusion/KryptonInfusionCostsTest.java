package com.emc_enchantments.infusion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KryptonInfusionCostsTest {
    @Test
    void solarCostsAreTheFiveRequestedLevels() {
        assertEquals(5, KryptonInfusionCosts.levelCost("krypton_solar", 1));
        assertEquals(10, KryptonInfusionCosts.levelCost("krypton_solar", 2));
        assertEquals(15, KryptonInfusionCosts.levelCost("krypton_solar", 3));
        assertEquals(20, KryptonInfusionCosts.levelCost("krypton_solar", 4));
        assertEquals(25, KryptonInfusionCosts.levelCost("krypton_solar", 5));
        assertEquals(-1, KryptonInfusionCosts.levelCost("krypton_solar", 6));
    }

    @Test
    void highDimensionalCostsAreNotMultiplesOfTheFirstLevel() {
        assertEquals(50, KryptonInfusionCosts.levelCost("krypton_high_dimensional", 1));
        assertEquals(60, KryptonInfusionCosts.levelCost("krypton_high_dimensional", 2));
        assertEquals(70, KryptonInfusionCosts.levelCost("krypton_high_dimensional", 3));
        assertEquals(80, KryptonInfusionCosts.levelCost("krypton_high_dimensional", 4));
        assertEquals(90, KryptonInfusionCosts.levelCost("krypton_high_dimensional", 5));
        assertEquals(-1, KryptonInfusionCosts.levelCost("krypton_high_dimensional", 6));
    }

    @Test
    void everyOneLevelEnchantCostsOneLevel() {
        for (String path : new String[]{"krypton_shield", "krypton_buffer", "krypton_respiration", "krypton_flight",
                "krypton_damage", "krypton_harvest_crop", "krypton_harvest_mineral"}) {
            assertEquals(1, KryptonInfusionCosts.levelCost(path, 1));
            assertEquals(-1, KryptonInfusionCosts.levelCost(path, 2));
        }
    }
}
