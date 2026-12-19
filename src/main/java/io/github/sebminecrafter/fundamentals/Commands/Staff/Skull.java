package io.github.sebminecrafter.fundamentals.Commands.Staff;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import io.github.sebminecrafter.fundamentals.Main;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Handles the Fundamentals `/skull` command.
public class Skull implements FundamentalCommand {

    /// Creates a new `/skull` command handler.
    public Skull() {
    }

    /// Maximum duration allowed for a profile lookup.
    private static final Duration LOOKUP_TIMEOUT = Duration.ofSeconds(10);

    /// HTTP client used to request player profiles.
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /// Fetches and updates a profile from Mojang's public profile endpoint.
    ///
    /// @param name the Minecraft username to look up
    /// @return a future containing the updated profile, or {@code null} for a
    ///         missing profile
    private CompletableFuture<PlayerProfile> fetchProfile(String name) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(
                "https://api.mojang.com/users/profiles/minecraft/"
                        + URLEncoder.encode(name, StandardCharsets.UTF_8)))
                .timeout(LOOKUP_TIMEOUT).build();

        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenCompose(res -> {
            if (res.statusCode() != 200) {
                return CompletableFuture.completedFuture(null);
            }
            JsonObject obj = JsonParser.parseString(res.body()).getAsJsonObject();
            UUID uuid = UUID.fromString(obj.get("id").getAsString().replaceFirst(
                    "(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)",
                    "$1-$2-$3-$4-$5"));
            String realName = obj.get("name").getAsString();
            return Bukkit.createPlayerProfile(uuid, realName).update();
        }).orTimeout(LOOKUP_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
    }

    /// Stops any lookups that are still running.
    public void cleanup() {
        http.shutdownNow();
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        if (args.length != 1)
            return false;

        Main plugin = Main.getPlugin(Main.class);

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getName());
        helper.addLiteral("target", args[0]);

        fetchProfile(args[0]).thenAccept(updated -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (updated == null || updated.getTextures().isEmpty()) {
                Commands.safeSend(player, lang.getKey("staffcmds.skull.fail", helper));
                return;
            }
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta == null)
                return;
            meta.setNoteBlockSound(NamespacedKey.minecraft("entity.villager.celebrate"));
            meta.setOwnerProfile(updated);
            head.setItemMeta(meta);
            // drop head if full like /give
            player.getInventory().addItem(head).values()
                    .forEach(leftover -> player.getWorld().dropItem(player.getLocation(), leftover));
            Commands.safeSend(player, lang.getKey("staffcmds.skull.staff", helper));
            logger.log(lang.getKey("staffcmds.skull.log", helper));
        })).exceptionally(ex -> {
            logger.log(Level.WARNING, "Profile lookup exception looking up player '" + args[0] + "' for player "
                    + player.getName() + "\n" + ex.toString());
            Bukkit.getScheduler().runTask(plugin,
                    () -> Commands.safeSend(player, lang.getKey("staffcmds.skull.fail", helper)));
            return null;
        });
        return true;
    }
}
