package dev.j3fftw.litexpansion.machine;

import dev.j3fftw.litexpansion.Items;
import dev.j3fftw.litexpansion.machine.api.PoweredMachine;
import io.github.thebusybiscuit.slimefun5.api.MinecraftVersion;
import io.github.thebusybiscuit.slimefun5.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun5.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun5.implementation.SlimefunItems;
import dev.j3fftw.litexpansion.compat.MaterialCompat;
import dev.j3fftw.litexpansion.compat.TagCompat;
import io.github.thebusybiscuit.slimefun5.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun5.libraries.xseries.XMaterial;
import me.mrCookieSlime.Slimefun.Objects.SlimefunItem.abstractItems.AContainer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;

/**
 * Represents the {@link Macerator} class.
 *
 * @author j3fftw
 */
public class Macerator extends AContainer implements PoweredMachine {

    public static final int TIME = 5;

    public Macerator() {
        super(Items.LITEXPANSION, Items.MACERATOR, RecipeType.ENHANCED_CRAFTING_TABLE,
            new ItemStack[] {
                MaterialCompat.stack(XMaterial.FLINT), MaterialCompat.stack(XMaterial.FLINT), MaterialCompat.stack(XMaterial.FLINT),
                MaterialCompat.stack(XMaterial.COBBLESTONE), Items.MACHINE_BLOCK.item(), MaterialCompat.stack(XMaterial.COBBLESTONE),
                null, Items.ELECTRONIC_CIRCUIT.item(), null
            });
    }

    @Override
    protected void registerDefaultRecipes() {
        addRecipe(MaterialCompat.stack(XMaterial.BLAZE_ROD), MaterialCompat.stack(XMaterial.BLAZE_POWDER, 5));
        addRecipe(MaterialCompat.stack(XMaterial.COAL_BLOCK), Items.COAL_DUST.asQuantity(9));
        addRecipe(MaterialCompat.stack(XMaterial.REDSTONE_BLOCK), MaterialCompat.stack(XMaterial.REDSTONE, 9));
        addRecipe(MaterialCompat.stack(XMaterial.QUARTZ_BLOCK), MaterialCompat.stack(XMaterial.QUARTZ, 4));
        addRecipe(MaterialCompat.stack(XMaterial.BONE_BLOCK), MaterialCompat.stack(XMaterial.BONE_MEAL, 9));
        addRecipe(MaterialCompat.stack(XMaterial.BONE), MaterialCompat.stack(XMaterial.BONE_MEAL, 4));
        addRecipe(MaterialCompat.stack(XMaterial.CLAY), MaterialCompat.stack(XMaterial.CLAY_BALL, 4));
        addRecipe(MaterialCompat.stack(XMaterial.COAL), Items.COAL_DUST.asQuantity(1));
        addRecipe(MaterialCompat.stack(XMaterial.COBBLESTONE), MaterialCompat.stack(XMaterial.SAND));
        addRecipe(MaterialCompat.stack(XMaterial.GLOWSTONE), MaterialCompat.stack(XMaterial.GLOWSTONE_DUST, 4));
        addRecipe(MaterialCompat.stack(XMaterial.GRAVEL), MaterialCompat.stack(XMaterial.FLINT, 2));
        addRecipe(MaterialCompat.stack(XMaterial.ICE), MaterialCompat.stack(XMaterial.SNOWBALL, 4));
        addRecipe(MaterialCompat.stack(XMaterial.QUARTZ_STAIRS), MaterialCompat.stack(XMaterial.QUARTZ, 4));
        addRecipe(MaterialCompat.stack(XMaterial.SANDSTONE), MaterialCompat.stack(XMaterial.SAND, 4));
        addRecipe(MaterialCompat.stack(XMaterial.STONE), MaterialCompat.stack(XMaterial.COBBLESTONE));
        addRecipe(MaterialCompat.stack(XMaterial.GRANITE), MaterialCompat.stack(XMaterial.GRAVEL));
        addRecipe(MaterialCompat.stack(XMaterial.ANDESITE), MaterialCompat.stack(XMaterial.GRAVEL));
        addRecipe(MaterialCompat.stack(XMaterial.DIORITE), MaterialCompat.stack(XMaterial.GRAVEL));
        addRecipe(MaterialCompat.stack(XMaterial.IRON_ORE), SlimefunItems.IRON_DUST.asQuantity(2));
        addRecipe(MaterialCompat.stack(XMaterial.COAL_ORE), CustomItemStack.create(Items.COAL_DUST.item(), 2));
        addRecipe(MaterialCompat.stack(XMaterial.LAPIS_ORE), Items.LAPIS_DUST.asQuantity(2));
        addRecipe(MaterialCompat.stack(XMaterial.GOLD_ORE), SlimefunItems.GOLD_DUST.asQuantity(2));
        addRecipe(MaterialCompat.stack(XMaterial.REDSTONE_ORE), Items.REDSTONE_DUST.asQuantity(2));
        addRecipe(MaterialCompat.stack(XMaterial.DIAMOND_ORE), Items.DIAMOND_DUST.asQuantity(2));
        addRecipe(MaterialCompat.stack(XMaterial.EMERALD_ORE), Items.EMERALD_DUST.asQuantity(2));
        addRecipe(MaterialCompat.stack(XMaterial.NETHER_QUARTZ_ORE), Items.QUARTZ_DUST.asQuantity(2));

        if (Slimefun.getMinecraftVersion().isAtLeast(MinecraftVersion.MINECRAFT_1_16)) {
            addRecipe(MaterialCompat.stack(XMaterial.NETHER_GOLD_ORE), SlimefunItems.GOLD_DUST.asQuantity(2));
            addRecipe(MaterialCompat.stack(XMaterial.ANCIENT_DEBRIS), Items.ANCIENT_DEBRIS_DUST.asQuantity(2));
        }

        for (Material mat : TagCompat.values("WOOL")) {
            addRecipe(new ItemStack(mat), MaterialCompat.stack(XMaterial.STRING, 4));
        }
    }

    private void addRecipe(ItemStack input, ItemStack output) {
        registerRecipe(Macerator.TIME, new ItemStack[] {input}, new ItemStack[] {output});
    }

    @Override
    public ItemStack getProgressBar() {
        return MaterialCompat.stack(XMaterial.FIRE_CHARGE);
    }

    @Nonnull
    @Override
    public String getInventoryTitle() {
        return "\u00a76Macerator";
    }

    @Nonnull
    @Override
    public String getMachineIdentifier() {
        return "MACERATOR";
    }

    @Override
    public int getCapacity() {
        return getDefaultEnergyConsumption() * 5;
    }

    @Override
    public int getDefaultEnergyConsumption() {
        return 20_000 / 26;
    }

    @Override
    public int getEnergyConsumption() {
        return this.getFinalEnergyConsumption();
    }

    @Override
    public int getSpeed() {
        return 1;
    }
}

