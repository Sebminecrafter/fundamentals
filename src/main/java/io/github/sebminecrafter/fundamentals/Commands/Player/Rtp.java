package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.Cooldowns;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import io.github.sebminecrafter.fundamentals.IO.TeleportCountdown;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;

import static io.github.sebminecrafter.fundamentals.Main.*;

/// Handles the Fundamentals `/rtp` command.
public class Rtp implements FundamentalCommand {
    /// Plugin instance used to schedule the location search and teleport countdown.
    private final JavaPlugin plugin;
    /// Aliases for the built-in dimension names.
    private static final Map<String, String> DIMENSION_ALIASES = new LinkedHashMap<>();

    static {
        DIMENSION_ALIASES.put("overworld", "world");
        DIMENSION_ALIASES.put("nether", "world_nether");
        DIMENSION_ALIASES.put("end", "world_the_end");
    }

    /// Dimension names offered during tab completion.
    private static final List<String> TAB_SUGGESTIONS;

    static {
        List<String> suggestions = new ArrayList<>(DIMENSION_ALIASES.keySet());
        suggestions.addAll(Arrays.asList("world", "world_nether", "world_the_end"));
        TAB_SUGGESTIONS = Collections.unmodifiableList(suggestions);
    }

    /// How long to wait for the main thread to check one candidate location
    private static final long CANDIDATE_TIMEOUT_SECONDS = 10;

    /// Blocks that are never a safe place to land on
    private static final Set<Material> UNSAFE_FLOORS = EnumSet.of(
            Material.AIR, Material.CAVE_AIR, Material.VOID_AIR,
            Material.WATER, Material.LAVA, Material.BUBBLE_COLUMN,
            Material.FIRE, Material.SOUL_FIRE, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.MAGMA_BLOCK, Material.CACTUS, Material.POWDER_SNOW,
            Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE, Material.POINTED_DRIPSTONE);

    /// Creates a new `/rtp` command handler.
    ///
    /// @param plugin the plugin instance
    ///
    public Rtp(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        int cooldown = config.getInt("rtp.cooldown");
        long remaining = Cooldowns.remainingSeconds("rtp", player.getUniqueId(), cooldown);
        if (remaining > 0) {
            PlaceholderHelper cooldownHelper = new PlaceholderHelper();
            cooldownHelper.add("secs", Long.toString(remaining));
            Commands.safeSend(player, lang.getKey("msgs.cooldown", cooldownHelper.getReplace()));
            return true;
        }

        int countdownTime = config.getInt("rtp.delay");

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getName());
        helper.add("secs", Integer.toString(countdownTime));

        World targetWorld;
        if (args.length > 1) {
            return false;
        } else if (args.length == 1) {
            if (!config.getBoolean("rtp.allow-others")) {
                Commands.safeSend(sender, lang.getKey("cmds.rtp.in-world-not-allowed", helper.getReplace()));
                return true;
            }
            String input = args[0].toLowerCase(Locale.ROOT);
            String canonical = DIMENSION_ALIASES.getOrDefault(input, input);
            targetWorld = Bukkit.getWorld(canonical);
            if (targetWorld == null) {
                Commands.safeSend(sender, lang.getKey("msgs.invalid", helper.getReplace()));
                return true;
            } else if (isWorldDisallowed(targetWorld)) {
                Commands.safeSend(sender, lang.getKey("cmds.rtp.other-world-not-allowed", helper.getReplace()));
                return true;
            }
        } else {
            targetWorld = player.getWorld();
            if (isWorldDisallowed(targetWorld)) {
                Commands.safeSend(sender, lang.getKey("cmds.rtp.in-world-not-allowed", helper.getReplace()));
                return true;
            }
        }

        int max = config.getInt("rtp.max");
        WorldBorder border = targetWorld.getWorldBorder();

        // With max -1 the whole world border is searched, around its center. Otherwise
        // around 0, 0.
        int originX = (max == -1) ? border.getCenter().getBlockX() : 0;
        int originZ = (max == -1) ? border.getCenter().getBlockZ() : 0;
        int range = (max == -1)
                ? (int) border.getSize() / 2
                : max;
        int noGo = Math.max(0, config.getInt("rtp.no-go"));
        int maxAttempts = config.getInt("rtp.max-attempts");

        if (range <= noGo) {
            logger.log(Level.WARNING, "/rtp: the search range (" + range + ") must be larger than rtp.no-go ("
                    + noGo + "). Check rtp.max, rtp.no-go and the world border of '" + targetWorld.getName() + "'.");
            Commands.safeSend(sender, lang.getKey("cmds.rtp.no-safe-location", helper.getReplace()));
            return true;
        }

        Cooldowns.start("rtp", player.getUniqueId(), cooldown);
        findSafeLocationAsync(targetWorld, originX, originZ, range, noGo, maxAttempts)
                .exceptionally(error -> {
                    logger.log(Level.SEVERE, "/rtp search failed: " + error);
                    return null;
                })
                .thenAccept(randomLocation -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (randomLocation == null) {
                        Commands.safeSend(sender, lang.getKey("cmds.rtp.no-safe-location", helper.getReplace()));
                        return;
                    }
                    Commands.safeSend(sender, lang.getKey("cmds.rtp.teleporting", helper.getReplace()));
                    TeleportCountdown teleportCountdown = new TeleportCountdown(player, randomLocation, countdownTime);
                    teleportCountdown.start(
                            seconds -> sendCountdownActionBar(player, seconds),
                            () -> Commands.safeSend(player, lang.getKey("msgs.tpcancelled")));
                }));
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length != 1)
            return Collections.emptyList();
        String partial = args[0].toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String suggestion : TAB_SUGGESTIONS) {
            if (suggestion.startsWith(partial))
                matches.add(suggestion);
        }
        return matches;
    }

    /// Looks for a safe location. Config values are passed in so this never reads
    /// the config off the main thread.
    /// Completes with `null` if nothing was found, or exceptionally if the search
    /// itself failed.
    ///
    /// @param world       the world to search
    /// @param originX     the center X coordinate of the search area
    /// @param originZ     the center Z coordinate of the search area
    /// @param range       the maximum distance from the origin
    /// @param noGo        the minimum distance from the origin
    /// @param maxAttempts the maximum number of candidate locations to check
    /// @return a future completed with a safe location, or {@code null} if none
    ///         is found
    private CompletableFuture<Location> findSafeLocationAsync(World world, int originX, int originZ,
            int range, int noGo, int maxAttempts) {
        CompletableFuture<Location> result = new CompletableFuture<>();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                boolean isNether = world.getEnvironment() == World.Environment.NETHER;

                for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                    final int x = originX + randomOffset(range, noGo);
                    final int z = originZ + randomOffset(range, noGo);
                    final int attemptNum = attempt;

                    // Block reads MUST happen on the main thread — use a future to hop there and
                    // back
                    CompletableFuture<Location> candidateFuture = new CompletableFuture<>();
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        // Don't touch (and generate) chunks outside the world border
                        if (!world.getWorldBorder().isInside(new Location(world, x, 0, z))) {
                            candidateFuture.complete(null);
                            return;
                        }

                        int y = isNether
                                ? findNetherY(world, x, z)
                                : world.getHighestBlockYAt(x, z);

                        if (y == -1) {
                            candidateFuture.complete(null);
                            return;
                        }

                        Material floor = world.getBlockAt(x, y, z).getType();
                        if (UNSAFE_FLOORS.contains(floor)) {
                            candidateFuture.complete(null);
                            return;
                        }
                        if (!world.getBlockAt(x, y + 1, z).getType().isAir() ||
                                !world.getBlockAt(x, y + 2, z).getType().isAir()) {
                            candidateFuture.complete(null);
                            return;
                        }

                        PlaceholderHelper helper = new PlaceholderHelper();
                        helper.add("attempts", Integer.toString(attemptNum));
                        logger.log(lang.getKey("cmds.rtp.log.found", helper.getReplace()));
                        candidateFuture.complete(new Location(world, x + 0.5, y + 1, z + 0.5));
                    });

                    // Block the async thread (not the main thread) until this candidate is
                    // evaluated.
                    // The timeout stops it waiting forever if the task is dropped, like on
                    // shutdown.
                    Location candidate;
                    try {
                        candidate = candidateFuture.get(CANDIDATE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        result.complete(null);
                        return;
                    } catch (ExecutionException | TimeoutException e) {
                        result.complete(null);
                        return;
                    }

                    if (candidate != null) {
                        result.complete(candidate);
                        return;
                    }
                }

                PlaceholderHelper helper = new PlaceholderHelper();
                helper.add("attempts", Integer.toString(maxAttempts));
                logger.log(lang.getKey("cmds.rtp.log.failed", helper.getReplace()));
                result.complete(null);
            } catch (RuntimeException e) {
                // For example, the plugin was disabled while searching
                result.completeExceptionally(e);
            }
        });

        return result;
    }

    /// A random distance between `noGo` (inclusive) and `range` (exclusive), in a
    /// random direction.
    ///
    /// @param range the exclusive maximum distance
    /// @param noGo  the inclusive minimum distance
    /// @return a signed random offset within the configured distance bounds
    private int randomOffset(int range, int noGo) {
        // Callers make sure that range > noGo >= 0
        int offset = ThreadLocalRandom.current().nextInt(range - noGo) + noGo;
        return ThreadLocalRandom.current().nextBoolean() ? offset : -offset;
    }

    /// Finds a safe landing height in the Nether at the given horizontal
    /// coordinates.
    ///
    /// @param world the Nether world to inspect
    /// @param x     the block X coordinate
    /// @param z     the block Z coordinate
    /// @return the floor height, or {@code -1} if no safe floor is found
    private int findNetherY(World world, int x, int z) {
        for (int y = 118; y > 4; y--) {
            Material mat = world.getBlockAt(x, y, z).getType();
            if (mat.isSolid()
                    && !UNSAFE_FLOORS.contains(mat)
                    && mat != Material.BEDROCK
                    && world.getBlockAt(x, y + 1, z).getType().isAir()
                    && world.getBlockAt(x, y + 2, z).getType().isAir()) {
                return y;
            }
        }
        return -1;
    }

    /// Checks whether a world is excluded by the configured world list.
    ///
    /// @param world the world to check
    /// @return {@code true} if random teleporting is disallowed in the world
    private boolean isWorldDisallowed(World world) {
        String namespacedKey = world.getKey().toString(); // "minecraft:overworld"
        String plainName = world.getName(); // "world"
        List<String> worlds = config.getStringList("rtp.worlds");
        return !worlds.contains(namespacedKey)
                && !worlds.contains(plainName);
    }

    /// Sends a countdown to the player via the action bar
    ///
    /// @param p       The {@link Player} to send the countdown to
    /// @param seconds The current count of seconds left in the countdown
    ///
    private void sendCountdownActionBar(Player p, int seconds) {
        PlaceholderHelper countdownHelper = new PlaceholderHelper();
        countdownHelper.add("secs", String.valueOf(seconds));
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                TextComponent.fromLegacy(lang.getKey("cmds.rtp.countdown", countdownHelper.getReplace())));
    }
}
