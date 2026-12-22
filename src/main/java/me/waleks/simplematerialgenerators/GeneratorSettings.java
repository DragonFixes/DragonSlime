package me.waleks.simplematerialgenerators;

import org.bukkit.configuration.ConfigurationSection;

import javax.annotation.Nonnull;
import java.util.logging.Logger;

/** Reads the {@code generators} section, replacing any value a generator cannot run with. */
final class GeneratorSettings {

    static final int MIN_RATE = 2;
    static final int MIN_AMOUNT = 1;

    /**
     * @implNote A generator runs as soon as its chest has one free slot, so a cycle may produce no more than one
     *           slot holds: anything above it would vanish.
     */
    static final int MAX_AMOUNT = 64;

    private final ConfigurationSection config;
    private final Logger logger;

    GeneratorSettings(@Nonnull ConfigurationSection config, @Nonnull Logger logger) {
        this.config = config;
        this.logger = logger;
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
        Object configured = config.get(path);

        if (configured == null) {
            return defaultValue;
        }

        int used = configured instanceof Integer ? Math.max(min, Math.min(max, (Integer) configured)) : defaultValue;

        if (!configured.equals(used)) {
            logger.warning(path + " in config.yml is '" + configured + "', but must be a whole number from " + min
                + " to " + max + ". Using " + used + ".");
        }

        return used;
    }
}
