package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// `/god` toggles god mode (no damage/hunger).
/// It is removed when the player leaves or the server restarts.
///
public class God implements FundamentalCommand, Listener {
    /// A {@link Set} of players (UUIDs) who are currently in god mode
    private final Set<UUID> godPlayers = new HashSet<>();

    /// Creates a new `/god` command handler.
    /// @param plugin the plugin instance
    ///
    public God(JavaPlugin plugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player p)) {
                Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
                return true;
            }
            target = p;
        } else if (args.length == 1) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                Commands.safeSend(sender, lang.getKey("msgs.offline"));
                return true;
            }
        } else {
            return false;
        }

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("victim", target.getName());

        // The key of the lang section to use, depending on the new state
        String state;
        if (godPlayers.remove(target.getUniqueId())) {
            state = "disable";
        } else {
            godPlayers.add(target.getUniqueId());
            state = "enable";
        }

        logger.log(lang.getKey("staffcmds.god.log." + state, helper.getReplace()));
        Commands.safeSend(target, lang.getKey("staffcmds.god.player." + state, helper.getReplace()));
        // Don't tell the sender twice when they toggled it on themselves
        if (target != sender) {
            Commands.safeSend(sender, lang.getKey("staffcmds.god.staff." + state, helper.getReplace()));
        }
        return true;
    }

    /// Prevents damage to players in god mode
    /// @param event The {@link EntityDamageEvent}
    ///
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && godPlayers.contains(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    /// Prevent hunger to players in god mode
    /// @param event The {@link FoodLevelChangeEvent}
    ///
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFoodChange(FoodLevelChangeEvent event) {
        // Eating is still allowed, only a drop in food level is blocked
        if (event.getEntity() instanceof Player player && godPlayers.contains(player.getUniqueId())
                && event.getFoodLevel() < player.getFoodLevel()) {
            event.setCancelled(true);
        }
    }

    /// Clears god mode on player leave
    /// @param event The {@link PlayerQuitEvent}
    ///
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        godPlayers.remove(event.getPlayer().getUniqueId());
    }
}
