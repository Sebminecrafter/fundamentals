package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

import java.lang.management.ManagementFactory;
import java.text.DecimalFormat;
import java.util.List;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static io.github.sebminecrafter.fundamentals.Main.lang;

/// Handles the Fundamentals `/serverstat` command.
public class ServerStat implements FundamentalCommand {

    /// Creates a new `/serverstat` command handler.
    public ServerStat() {
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        PlaceholderHelper helper = new PlaceholderHelper();

        helper.add("online", Integer.toString(Bukkit.getOnlinePlayers().size()));
        helper.add("max", Integer.toString(Bukkit.getMaxPlayers()));
        helper.add("version", Bukkit.getVersion());
        helper.add("memtotal", bytesToMbString(Runtime.getRuntime().totalMemory()));
        helper.add("memfree", bytesToMbString(Runtime.getRuntime().freeMemory()));
        helper.add("memused", bytesToMbString(Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()));
        helper.add("memmax", bytesToMbString(Runtime.getRuntime().maxMemory()));
        helper.add("worlds", Integer.toString(Bukkit.getWorlds().size()));
        helper.add("uptime", Integer.toString(
                (int) ((System.currentTimeMillis() - ManagementFactory.getRuntimeMXBean().getStartTime()) / 1000)));
        helper.add("tps1m", tpsString(0));
        helper.add("tps5m", tpsString(1));
        helper.add("tps15m", tpsString(2));

        Commands.safeSend(sender, lang.getKey("staffcmds.serverstat", helper.getReplace()));

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }

    /// Formats a server TPS value, or returns {@code "?"} when it is unavailable.
    ///
    /// @param i the TPS interval index
    /// @return the formatted TPS value or a question mark
    private static String tpsString(int i) {
        double[] tps = getTPS();

        if (tps != null && tps.length > i) {
            DecimalFormat format = new DecimalFormat("#.0");
            return format.format(tps[i]);
        } else {
            return "?";
        }
    }

    /// Converts a byte count to a whole-number megabyte string.
    ///
    /// @param bytes the number of bytes
    /// @return the whole megabyte count as text
    private static String bytesToMbString(long bytes) {
        return Integer.toString((int) (bytes / 1_048_576));
    }

    /// Reads TPS values from the server implementation when available.
    ///
    /// @return the server TPS values, or {@code null} when they cannot be read
    private static double[] getTPS() {
        try {
            // getTPS() sometimes exists, only on certain software though
            try {
                Method method = Bukkit.getServer().getClass().getMethod("getTPS");
                return (double[]) method.invoke(Bukkit.getServer());
            } catch (NoSuchMethodException ignored) {
                // No getTPS() method
            }

            // Try to use spigots' recentTps
            String packageName = Bukkit.getServer().getClass().getPackage().getName();
            String version = packageName.substring(packageName.lastIndexOf('.') + 1);

            Class<?> minecraftServerClass = Class.forName(
                    "net.minecraft.server." + version + ".MinecraftServer");

            Method getServer = minecraftServerClass.getMethod("getServer");
            Object server = getServer.invoke(null);

            Field recentTps = minecraftServerClass.getField("recentTps");
            return (double[]) recentTps.get(server);
        } catch (ReflectiveOperationException | ClassCastException | SecurityException e) {
            return null;
        }
    }
}
