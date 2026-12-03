package dev.sefiraat.cultivation.implementation.utils;

import dev.sefiraat.cultivation.Cultivation;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import java.io.File;
import javax.annotation.Nonnull;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The machine speeds of Cultivation. The speed of a machine is set by the mybezo Slimefun edition
 * ({@code machine-speed.yml} or {@code /sf tick speed}), see {@link SpeedHook}: a multiplier where 1 is the base time,
 * 2 is twice as fast and 0.5 half as fast. The base times never change the items: the lore always shows them.
 */
public final class MachineSpeed {

    public static final String GARDEN_CLOCHE = "CLT_GARDEN_CLOCHE";
    public static final String GENETIC_RECOMBINATOR = "CLT_GENETIC_RECOMBINATOR";
    public static final String PROPAGATION = "CLT_PROPAGATION";

    private static final String OLD_FILE_NAME = "speed.yml";

    private static double tickSeconds = 0.5;

    private MachineSpeed() {
        throw new IllegalStateException("Utility class");
    }

    @Nonnull
    private static String[] getIds() {
        return new String[] {GARDEN_CLOCHE, GENETIC_RECOMBINATOR, PROPAGATION};
    }

    /**
     * @return The length of one Slimefun tick in real seconds
     */
    public static double getTickSeconds() {
        return tickSeconds;
    }

    /**
     * Converts a base time into Slimefun ticks at the speed of the machine (speed multiplier and the automatic factor),
     * rounded to the nearest tick and never less than one tick. Call it when an operation starts.
     */
    public static int toTicks(@Nonnull String id, double baseSeconds) {
        long base = Math.max(1, Math.round(baseSeconds / tickSeconds));
        return Math.max(1, SpeedHook.ticks(id, (int) Math.min(base, Integer.MAX_VALUE)));
    }

    /**
     * @return The speed of the machine, 1 when it is not changed
     */
    public static double getSpeed(@Nonnull String id) {
        return SpeedHook.speed(id);
    }

    /**
     * Registers the machines in machine-speed.yml of the Slimefun fork and moves the speeds of the old
     * {@code speed.yml} there (once). Must be called before the machines are created.
     */
    public static void load(@Nonnull Cultivation plugin) {
        tickSeconds = Math.max(1, Slimefun.getTickerTask().getTickRate()) / 20.0;

        for (String id : getIds()) {
            SpeedHook.register(id);
        }

        File old = new File(plugin.getDataFolder(), OLD_FILE_NAME);
        if (!old.exists()) {
            return;
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(old);
        int moved = 0;
        for (String id : getIds()) {
            Object raw = config.get(id);
            double speed = raw instanceof Number number ? number.doubleValue() : parse(raw);
            // keep a value which was already set in machine-speed.yml
            if (speed > 0 && !Double.isInfinite(speed) && speed != 1.0
                && SpeedHook.multiplier(id) == 1.0 && SpeedHook.set(id, speed)) {
                moved++;
            }
        }
        if (old.renameTo(new File(plugin.getDataFolder(), OLD_FILE_NAME + ".old"))) {
            Cultivation.logWarning(OLD_FILE_NAME + " is replaced by machine-speed.yml of Slimefun (" + moved
                + " speeds moved, the old file was renamed to " + OLD_FILE_NAME + ".old). Use /sf tick speed to change the speed.");
        }
    }

    private static double parse(Object raw) {
        if (raw == null) {
            return -1;
        }
        try {
            return Double.parseDouble(raw.toString().trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
