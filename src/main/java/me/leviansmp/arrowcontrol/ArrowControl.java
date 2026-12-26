package me.leviansmp.arrowcontrol;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ArrowControl extends JavaPlugin implements Listener {

    private NamespacedKey marker;
    private final Map<UUID, BukkitTask> tasks = new HashMap<>();

    @Override
    public void onEnable() {
        marker = new NamespacedKey(this, "managed_projectile");
        getServer().getPluginManager().registerEvents(this, this);

        for (World world : Bukkit.getWorlds()) {
            for (var entity : world.getEntities()) {
                if (entity instanceof Arrow arrow && isMarked(arrow)) {
                    startTimer(arrow);
                }
            }
        }

        getLogger().info("ArrowControl enabled!");
    }

    @EventHandler
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        if (!(event.getProjectile() instanceof Arrow arrow)) return;

        mark(arrow);
        startTimer(arrow);
    }

    @EventHandler
    public void onWindCharge(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof WindCharge charge)) return;
        if (!(charge.getShooter() instanceof Player)) return;

        mark(charge);
        startTimer(charge);
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        for (var entity : event.getChunk().getEntities()) {
            if (entity instanceof Arrow arrow && isMarked(arrow)) {
                startTimer(arrow);
            }
        }
    }

    private void mark(org.bukkit.entity.Entity entity) {
        entity.getPersistentDataContainer().set(
            marker, PersistentDataType.BYTE, (byte) 1
        );
    }

    private boolean isMarked(org.bukkit.entity.Entity entity) {
        return entity.getPersistentDataContainer().has(
            marker, PersistentDataType.BYTE
        );
    }

    private void startTimer(org.bukkit.entity.Entity entity) {
        UUID id = entity.getUniqueId();
        if (tasks.containsKey(id)) return;

        final int[] age = {0};

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!entity.isValid() || entity.isDead()) {
                tasks.remove(id);
                return;
            }

            age[0] += 20;
            entity.setTicksLived(0);

            if (age[0] >= 36000) {
                entity.remove();
                tasks.remove(id);
            }
        }, 20L, 20L);

        tasks.put(id, task);
    }

    @Override
    public void onDisable() {
        for (BukkitTask task : tasks.values()) {
            task.cancel();
        }
        tasks.clear();
    }
}
