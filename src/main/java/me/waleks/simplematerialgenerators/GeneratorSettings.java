package me.waleks.simplematerialgenerators;

import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.ConfigurationSection;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.logging.Logger;

/** Reads the {@code generators} section, replacing any value a generator cannot run with and reporting what it ignores. */
final class GeneratorSettings {

    static final int MIN_RATE = 2;
    static final int MIN_AMOUNT = 1;

    /**
     * @implNote A generator runs as soon as its chest has one free slot, so a cycle may produce no more than one
     *           slot holds: anything above it would vanish.
     */
    static final int MAX_AMOUNT = 64;

    private final Configuration config;
    private final Logger logger;

    GeneratorSettings(@Nonnull Configuration config, @Nonnull Logger logger) {
        this.config = config;
        this.logger = logger;
    }

    /** Warns of everything in config.yml that the bundled one has no place for, since a typo would otherwise do nothing in silence. */
    void reportIgnored() {
        Configuration defaults = config.getDefaults();

        if (defaults != null) {
            reportIgnored(config, defaults);
        }
    }

    private void reportIgnored(@Nonnull ConfigurationSection configured, @Nonnull ConfigurationSection defaults) {
        String parent = configured.getCurrentPath().isEmpty() ? "" : configured.getCurrentPath() + ".";

        for (String key : configured.getKeys(false)) {
            ConfigurationSection expected = defaults.getConfigurationSection(key);
            Object value = configured.get(key);

            if (!defaults.contains(key)) {
                logger.warning(parent + key + " in config.yml is not a known setting and is ignored. Known here: "
                    + String.join(", ", defaults.getKeys(false)) + ".");
            } else if (expected != null && value instanceof ConfigurationSection) {
                reportIgnored((ConfigurationSection) value, expected);
            } else if (expected != null) {
                logger.warning(parent + key + " in config.yml is '" + value + "', but must be a section with "
                    + String.join(", ", expected.getKeys(false)) + ". Using the defaults.");
            }
        }
    }

    int rate(@Nonnull String generator, int defaultRate) {
        return wholeNumber("generators." + generator + ".rate-in-ticks", defaultRate, MIN_RATE, Integer.MAX_VALUE);
    }

    int amount(@Nonnull String generator) {
        return wholeNumber("generators." + generator + ".output-amount", 1, MIN_AMOUNT, MAX_AMOUNT);
    }

    /**
     * @implNote Not {@code getInt}: it ignores a word without telling anyone, and wraps a number too large for an int
     *           into a small one.
     */
    private int wholeNumber(@Nonnull String path, int defaultValue, int min, int max) {
        Object configured = unquoted(config.get(path));

        if (configured == null) {
            return defaultValue;
        }

        int used = configured instanceof Integer ? Math.max(min, Math.min(max, (Integer) configured)) : defaultValue;

        if (!configured.equals(used)) {
            logger.warning(path + " in config.yml is " + described(configured) + ", but must be a whole number from " + min
                + " to " + max + ". Using " + used + ".");
        }

        return used;
    }

    /** A whole number in quotes means the same to its author as one without, so it is taken as that number. */
    @Nullable
    private static Object unquoted(@Nullable Object configured) {
        if (!(configured instanceof String)) {
            return configured;
        }

        try {
            return Integer.valueOf(((String) configured).trim());
        } catch (NumberFormatException notAWholeNumber) {
            return configured;
        }
    }

    @Nonnull
    private static String described(@Nonnull Object configured) {
        return configured instanceof ConfigurationSection ? "a section" : "'" + configured + "'";
    }
}
