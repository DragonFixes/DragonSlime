package me.waleks.simplematerialgenerators;

import io.github.thebusybiscuit.slimefun5.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun5.core.services.localization.ItemTextBlocks;
import io.github.thebusybiscuit.slimefun5.core.services.localization.ItemTextResolver;
import io.github.thebusybiscuit.slimefun5.core.services.localization.Language;
import io.github.thebusybiscuit.slimefun5.implementation.Slimefun;
import me.waleks.simplematerialgenerators.items.MaterialGenerator;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Shows the configured rate and amount of a generator in place of the default its {@code items.yml} states.
 *
 * @implNote Everything is read at enable, because a resolver is called on the network thread.
 */
final class GeneratorStatsResolver implements ItemTextResolver {

    private static final String FALLBACK_LANGUAGE = "en";
    private static final Pattern STATED_RATE = Pattern.compile("&e\\d+");

    private final Map<String, Map<String, List<String>>> changedStats = new HashMap<>();

    GeneratorStatsResolver(@Nonnull JavaPlugin plugin) {
        loadLanguage(plugin, FALLBACK_LANGUAGE);

        for (Language language : Slimefun.getLocalization().getLanguages()) {
            loadLanguage(plugin, language.getId());
        }
    }

    @Nullable
    @Override
    public ItemTextBlocks resolve(@Nullable ItemStack item, @Nonnull String itemId, @Nullable String languageId) {
        Map<String, List<String>> translated = changedStats.get(languageId);
        List<String> stats = translated == null ? null : translated.get(itemId);

        if (stats == null) {
            stats = changedStats.get(FALLBACK_LANGUAGE).get(itemId);
        }

        return stats == null ? null : ItemTextBlocks.of(null, null, null, stats, null);
    }

    private void loadLanguage(@Nonnull JavaPlugin plugin, @Nonnull String languageId) {
        Map<String, List<String>> changed = new HashMap<>();
        changedStats.put(languageId, changed);
        InputStream stream = plugin.getResource("languages/" + languageId + "/items.yml");

        if (stream == null) {
            return;
        }

        YamlConfiguration items = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));

        for (SlimefunItem item : Slimefun.getRegistry().getAllSlimefunItems()) {
            if (item instanceof MaterialGenerator) {
                MaterialGenerator generator = (MaterialGenerator) item;
                List<String> stated = items.getStringList(item.getId() + ".stats");
                List<String> actual = withActualValues(stated, generator.getRate(), generator.getOutputItem().getAmount());

                if (!actual.equals(stated)) {
                    changed.put(item.getId(), actual);
                }
            }
        }
    }

    @Nonnull
    static List<String> withActualValues(@Nonnull List<String> stated, int rate, int amount) {
        String amountSuffix = amount == 1 ? "" : " &7(x" + amount + ")";
        List<String> actual = new ArrayList<>();

        for (String line : stated) {
            boolean statesRate = STATED_RATE.matcher(line).find();
            actual.add(statesRate ? STATED_RATE.matcher(line).replaceFirst("&e" + rate) + amountSuffix : line);
        }

        return actual;
    }
}
