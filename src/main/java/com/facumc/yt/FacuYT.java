package com.facumc.yt;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class FacuYT extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private final Set<UUID> reachActivo = new HashSet<>();
    private final Set<UUID> comboLevitarActivo = new HashSet<>();
    private final Set<UUID> explosionActivo = new HashSet<>();
    private final Set<UUID> godSpeedActivo = new HashSet<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);

        PluginCommand cmd = getCommand("cheating");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }

        getLogger().info("FacuYT (/cheating) activado correctamente!");
    }

    @Override
    public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            apagarTodo(p);
        }
    }

    private Component color(String texto) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(texto);
    }

    private void apagarTodo(Player p) {
        UUID id = p.getUniqueId();
        reachActivo.remove(id);
        comboLevitarActivo.remove(id);
        explosionActivo.remove(id);
        godSpeedActivo.remove(id);

        AttributeInstance alcanceEntidad = p.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
        if (alcanceEntidad != null) alcanceEntidad.setBaseValue(3.0);

        AttributeInstance alcanceBloque = p.getAttribute(Attribute.BLOCK_INTERACTION_RANGE);
        if (alcanceBloque != null) alcanceBloque.setBaseValue(4.5);

        p.setAllowFlight(false);
        p.setFlying(false);
        p.setWalkSpeed(0.2f);
        p.setFlySpeed(0.1f);
    }

      @EventHandler
    public void alGolpear(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player atacante)) return;
        UUID id = atacante.getUniqueId();

        if (comboLevitarActivo.contains(id) && event.getEntity() instanceof LivingEntity victima) {
            Bukkit.getScheduler().runTask(this, () -> {
                victima.setNoDamageTicks(0);
                Vector impulso = atacante.getLocation().getDirection().multiply(0.35).setY(0.48);
                victima.setVelocity(impulso);
            });
        }

        if (explosionActivo.contains(id)) {
            detonarEn(event.getEntity().getLocation());
        }
    }

    @EventHandler
    public void alHacerClic(PlayerInteractEvent event) {
        Player p = event.getPlayer();
        if (!explosionActivo.contains(p.getUniqueId())) return;

        if (event.getAction() == Action.LEFT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_BLOCK) {
            RayTraceResult rayo = p.rayTraceBlocks(40.0);
            Location destino = (rayo != null && rayo.getHitPosition() != null)
                    ? rayo.getHitPosition().toLocation(p.getWorld())
                    : p.getTargetBlockExact(40) != null
                    ? p.getTargetBlockExact(40).getLocation()
                    : p.getLocation().add(p.getLocation().getDirection().multiply(15));

            detonarEn(destino);
        }
    }

    private void detonarEn(Location loc) {
        float potencia = (float) getConfig().getDouble("explosion.potencia", 4.0);
        boolean romperBloques = getConfig().getBoolean("explosion.romper-bloques", false);

        loc.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, loc, 1);
        loc.getWorld().playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 1.0f);
        loc.getWorld().createExplosion(loc, potencia, false, romperBloques);
    }

    @EventHandler
    public void alRecibirDano(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player p && godSpeedActivo.contains(p.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void alSalir(PlayerQuitEvent event) {
        apagarTodo(event.getPlayer());
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("facuyt.admin")) {
            sender.sendMessage(Component.text("No tienes permiso para usar este comando.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            sender.sendMessage(Component.text("Configuracion de FacuYT recargada!", NamedTextColor.GREEN));
            return true;
        }

        if (args.length != 2) {
            sender.sendMessage(color("&cUso: /" + label + " <jugador> <reach|combo|explosion|god|off>"));
            return true;
        }

        Player objetivo = Bukkit.getPlayerExact(args[0]);
        if (objetivo == null) {
            sender.sendMessage(color("&cEse jugador no está conectado."));
            return true;
        }

        UUID id = objetivo.getUniqueId();
        String hack = args[1].toLowerCase();

        switch (hack) {
            case "reach" -> {
                if (reachActivo.remove(id)) {
                    AttributeInstance a1 = objetivo.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
                    if (a1 != null) a1.setBaseValue(3.0);
                    AttributeInstance a2 = objetivo.getAttribute(Attribute.BLOCK_INTERACTION_RANGE);
                    if (a2 != null) a2.setBaseValue(4.5);
                    sender.sendMessage(color("&cReach desactivado para &f" + objetivo.getName() + "&c."));
                } else {
                    reachActivo.add(id);
                    double dist = getConfig().getDouble("reach-bloques", 15.0);
                    AttributeInstance a1 = objetivo.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
                    if (a1 != null) a1.setBaseValue(dist);
                    AttributeInstance a2 = objetivo.getAttribute(Attribute.BLOCK_INTERACTION_RANGE);
                    if (a2 != null) a2.setBaseValue(dist);
                    sender.sendMessage(color("&aReach (" + (int) dist + " bloques) activado para &f" + objetivo.getName() + "&a."));
                }
            }
            case "combo", "levitar" -> {
                if (comboLevitarActivo.remove(id)) {
                    sender.sendMessage(color("&cCombo Levitación desactivado para &f" + objetivo.getName() + "&c."));
                } else {
                    comboLevitarActivo.add(id);
                    sender.sendMessage(color("&aCombo Levitación activado para &f" + objetivo.getName() + "&a."));
                }
            }
            case "explosion", "tnt" -> {
                if (explosionActivo.remove(id)) {
                    sender.sendMessage(color("&cModo Explosión desactivado para &f" + objetivo.getName() + "&c."));
                } else {
                    explosionActivo.add(id);
                    sender.sendMessage(color("&aModo Explosión activado para &f" + objetivo.getName() + "&a."));
                }
            }
            case "god", "speed", "fly" -> {
                if (godSpeedActivo.remove(id)) {
                    objetivo.setAllowFlight(false);
                    objetivo.setFlying(false);
                    objetivo.setWalkSpeed(0.2f);
                    objetivo.setFlySpeed(0.1f);
                    sender.sendMessage(color("&cModo Dios + Fly + Speed desactivado para &f" + objetivo.getName() + "&c."));
                } else {
                    godSpeedActivo.add(id);
                    objetivo.setAllowFlight(true);
                    objetivo.setWalkSpeed(0.45f);
                    objetivo.setFlySpeed(0.25f);
                    sender.sendMessage(color("&aModo Dios + Fly + Speed activado para &f" + objetivo.getName() + "&a."));
                }
            }
            case "off", "apagar" -> {
                apagarTodo(objetivo);
                sender.sendMessage(color("&cTodos los poderes apagados para &f" + objetivo.getName() + "&c."));
            }
            default -> sender.sendMessage(color("&cHack no válido. Usa: &ereach, combo, explosion, god, off"));
        }

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("facuyt.admin")) return List.of();

        if (args.length == 1) {
            List<String> nombres = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[0].toLowerCase())) {
                    nombres.add(p.getName());
                }
            }
            return nombres;
        }

        if (args.length == 2) {
            List<String> opciones = Arrays.asList("reach", "combo", "explosion", "god", "off");
            List<String> filtradas = new ArrayList<>();
            for (String op : opciones) {
                if (op.startsWith(args[1].toLowerCase())) {
                    filtradas.add(op);
                }
            }
            return filtradas;
        }

        return List.of();
    }
}
