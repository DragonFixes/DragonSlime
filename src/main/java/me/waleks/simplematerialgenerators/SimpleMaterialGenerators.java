package me.waleks.simplematerialgenerators;

import io.github.thebusybiscuit.slimefun5.api.SlimefunAddon;
import io.github.thebusybiscuit.slimefun5.implementation.Slimefun;
import org.bukkit.plugin.java.JavaPlugin;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class SimpleMaterialGenerators extends JavaPlugin implements SlimefunAddon {

    private static SimpleMaterialGenerators instance;

    @Override
    public void onEnable() {
        if (!RequiredSlimefun.isPresent()) {
            RequiredSlimefun.disable(this);
            return;
        }

        setInstance(this);

        saveDefaultConfig();

        SMGItemSetup.setup(this);

        Slimefun.getItemTranslationService().registerTranslations(this);
        Slimefun.getItemTranslationService().registerResolver(new GeneratorStatsResolver(this));
        Slimefun.getLocalization().registerItemGroupTranslations(this);
    }

    @Override
    public void onDisable() {
        setInstance(null);
    }

    @Nonnull
    @Override
    public String getBugTrackerURL() {
        return "https://github.com/waleks647/SMG/issues";
    }

    @Nonnull
    @Override
    public JavaPlugin getJavaPlugin() {
        return this;
    }

    @Nonnull
    public static SimpleMaterialGenerators getInstance() {
        return instance;
    }

    private static void setInstance(@Nullable SimpleMaterialGenerators instance) {
        SimpleMaterialGenerators.instance = instance;
    }
}
