package com.emc_enchantments.emc;

import org.junit.jupiter.api.Test;
import top.theillusivec4.curios.api.CuriosTags;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StarCompatibilityResourceTest {
    private static String resource(String path) throws IOException {
        try (InputStream stream = StarCompatibilityResourceTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, "Missing test resource " + path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void walletAcceptsProjectEAndProjectEXStarsThroughTheCuriosSlotTag() {
        assertEquals(CuriosTags.createItemTag("klein_star"), EmcWallet.KLEIN_STAR);
    }

    @Test
    void bothEnergyEnchantmentsUseTheSharedStarTargetTag() throws IOException {
        for (String name : new String[]{"krypton_solar", "krypton_high_dimensional"}) {
            String json = resource("/data/emc_enchantments/enchantment/" + name + ".json");
            assertTrue(json.contains("\"supported_items\": \"#emc_enchantments:enchantable/klein_stars\""), name);
            assertTrue(json.contains("\"primary_items\": \"#emc_enchantments:enchantable/klein_stars\""), name);
        }
    }

    @Test
    void starTargetTagIncludesTheProjectEXTieredStarsExceptFinalStar() throws IOException {
        String json = resource("/data/emc_enchantments/tags/item/enchantable/klein_stars.json");
        assertTrue(json.contains("\"#projecte:klein_stars\""), "ProjectE stars must remain supported");
        for (String prefix : new String[]{"magnum", "colossal", "gargantuan"}) {
            for (String tier : new String[]{"ein", "zwei", "drei", "vier", "sphere", "omega"}) {
                assertTrue(json.contains("\"projectexa:" + prefix + "_star_" + tier + "\""),
                        prefix + " star " + tier + " must be enchantable");
            }
        }
        assertTrue(!json.contains("projectexa:final_star"),
                "Final Star is deliberately excluded from the enchantable target range");
    }
}
