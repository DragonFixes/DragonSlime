package io.github.thebusybiscuit.slimefun5.implementation.guide;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.bukkit.ChatColor;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.Mockito;

import io.github.thebusybiscuit.slimefun5.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun5.api.player.PlayerProfile;
import io.github.thebusybiscuit.slimefun5.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun5.core.guide.GuideHistory;
import io.github.thebusybiscuit.slimefun5.core.guide.SlimefunGuideMode;
import io.github.thebusybiscuit.slimefun5.core.services.LocalizationService;
import io.github.thebusybiscuit.slimefun5.core.services.localization.HiddenLore;
import io.github.thebusybiscuit.slimefun5.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun5.implementation.SlimefunItems;
import io.github.thebusybiscuit.slimefun5.implementation.setup.SlimefunItemSetup;
import io.github.thebusybiscuit.slimefun5.libraries.keys.NamespacedKey;

import me.mrCookieSlime.CSCoreLibPlugin.general.Inventory.MenuListener;

/**
 * Guide icons built from a Slimefun item but with lore of their own must reach the player with that lore.
 */
class GuideIconLoreTest {

    private static final int FIRST_DISPLAY_RECIPE_SLOT = 36;

    private static ServerMock server;

    @BeforeAll
    static void setUp() throws ReflectiveOperationException {
        server = MockBukkit.mock();
        Slimefun plugin = MockBukkit.load(Slimefun.class);
        // A unit test boot loads no languages and registers no menu listener.
        Field localization = Slimefun.class.getDeclaredField("local");
        localization.setAccessible(true);
        localization.set(plugin, new LocalizationService(plugin, "", "en"));
        Slimefun.getItemTranslationService().loadBundled();
        new MenuListener(plugin);
        SlimefunItemSetup.setup(plugin);
    }

    @AfterAll
    static void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aRecipeTypeIconShowsItsOwnLore() {
        PlayerMock player = server.addPlayer();

        for (RecipeType type : Arrays.asList(RecipeType.COMPRESSOR, RecipeType.ANCIENT_ALTAR, RecipeType.ARMOR_FORGE, RecipeType.PRESSURE_CHAMBER)) {
            ItemStack icon = type.getItem(player);

            Assertions.assertTrue(plainLore(icon).contains("Craft this Item as shown"), type.getKey().toString());
            assertNothingHidden(icon);
        }
    }

    @Test
    void anAddonRecipeTypeWithoutATranslationIsNamedAfterItsMachine() {
        PlayerMock player = server.addPlayer();
        RecipeType type = new RecipeType(new NamespacedKey("someaddon", "press"), SlimefunItems.COMPRESSOR, "", "&7Used to press");

        ItemStack icon = type.getItem(player);

        String machineName = Slimefun.getItemTranslationService().getName(player, SlimefunItem.getById("COMPRESSOR"));
        Assertions.assertEquals(machineName, icon.getItemMeta().getDisplayName());
        Assertions.assertTrue(plainLore(icon).contains("Used to press"));
        assertNothingHidden(icon);
    }

    @Test
    void aRecipeTypeIconWithoutLoreKeepsItsMachinesDescription() {
        RecipeType type = new RecipeType(new NamespacedKey("someaddon", "plain"), SlimefunItems.COMPRESSOR);

        ItemStack icon = type.getItem(server.addPlayer());

        Assertions.assertEquals("COMPRESSOR", Slimefun.getItemDataService().getItemData(icon).orElse(null));
    }

    @Test
    void aFuelShowsHowLongItLastsAndStillOpensItsPage() {
        PlayerMock player = server.addPlayer();
        GuideHistory history = Mockito.mock(GuideHistory.class);
        PlayerProfile profile = Mockito.mock(PlayerProfile.class);
        Mockito.when(profile.getPlayer()).thenReturn(player);
        Mockito.when(profile.getGuideHistory()).thenReturn(history);

        Slimefun.getRegistry().getSlimefunGuide(SlimefunGuideMode.SURVIVAL_MODE)
            .displayItem(profile, SlimefunItem.getById("MAGNESIUM_GENERATOR"), true);

        ItemStack fuel = player.getOpenInventory().getTopInventory().getItem(FIRST_DISPLAY_RECIPE_SLOT);
        Assertions.assertTrue(plainLore(fuel).stream().anyMatch(line -> line.contains("Lasts")));
        assertNothingHidden(fuel);

        player.simulateInventoryClick(FIRST_DISPLAY_RECIPE_SLOT);
        Mockito.verify(history).add(SlimefunItem.getById("MAGNESIUM_SALT"));
    }

    private static void assertNothingHidden(ItemStack icon) {
        List<String> hidden = Slimefun.getItemDataService().getItemData(icon)
            .map(id -> HiddenLore.of(icon, id))
            .orElse(Collections.emptyList());

        Assertions.assertEquals(Collections.emptyList(), hidden);
    }

    private static List<String> plainLore(ItemStack icon) {
        List<String> lore = icon.getItemMeta().getLore();
        Assertions.assertNotNull(lore);
        lore.replaceAll(line -> ChatColor.stripColor(line).trim());
        return lore;
    }
}
