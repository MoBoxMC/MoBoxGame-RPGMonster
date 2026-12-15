package org.moboxmc.MoBoxGame.RPGMonster.Command;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.RPGMonster.Config.RPGMonsterPermissions;
import org.moboxmc.MoBoxGame.RPGMonster.Config.RPGMonsterSettings;
import org.moboxmc.MoBoxGame.RPGMonster.Config.SpawnerDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.MoBoxGameRPGMonster;
import org.moboxmc.MoBoxGame.RPGMonster.Monster.MonsterManager;
import org.moboxmc.MoBoxGame.RPGMonster.Monster.SpawnerService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

/**
 * /rpgmonster 命令执行与 Tab 补全。
 */
public final class RPGMonsterCommand implements CommandExecutor,TabCompleter {
    private static final List<String> ROOT_COMMANDS = Arrays.asList(
            "help","spawn","spawner","killall","reload","status");
    private static final List<String> SPAWNER_COMMANDS = Arrays.asList(
            "create","start","stop","remove","list");

    private final MoBoxGameRPGMonster plugin;

    public RPGMonsterCommand(MoBoxGameRPGMonster plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            if (!has(sender,RPGMonsterPermissions.HELP)) {
                send(sender,"general.no-permission");
                return true;
            }
            sendHelp(sender);
            return true;
        }
        String subcommand = args[0].toLowerCase(Locale.ROOT);
        if ("spawn".equals(subcommand)) {
            handleSpawn(sender,args);
        } else if ("spawner".equals(subcommand)) {
            handleSpawner(sender,args);
        } else if ("killall".equals(subcommand)) {
            handleKillAll(sender,args);
        } else if ("reload".equals(subcommand)) {
            handleReload(sender,args);
        } else if ("status".equals(subcommand)) {
            handleStatus(sender,args);
        } else {
            Map<String,String> placeholders = new LinkedHashMap<String,String>();
            placeholders.put("command",label);
            send(sender,"general.unknown-command",placeholders);
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        send(sender,"command.help-header");
        send(sender,"command.help-spawn");
        send(sender,"command.help-spawner-create");
        send(sender,"command.help-spawner-control");
        send(sender,"command.help-spawner-list");
        send(sender,"command.help-killall");
        send(sender,"command.help-reload");
        send(sender,"command.help-status");
    }

    private void handleSpawn(CommandSender sender, String[] args) {
        if (!has(sender,RPGMonsterPermissions.SPAWN)) {
            send(sender,"general.no-permission");
            return;
        }
        if (args.length != 2 && args.length != 6) {
            sendUsage(sender,"rpgmonster spawn <怪物ID> [世界 x y z]");
            return;
        }
        Location location;
        if (args.length == 2) {
            if (!(sender instanceof Player)) {
                send(sender,"general.player-only");
                return;
            }
            location = ((Player) sender).getLocation().clone();
        } else {
            World world = Bukkit.getWorld(args[2]);
            if (world == null) {
                sendSpawnFailure(sender,args[1],"WORLD_UNAVAILABLE");
                return;
            }
            Double x = parseDouble(args[3]);
            Double y = parseDouble(args[4]);
            Double z = parseDouble(args[5]);
            if (x == null || y == null || z == null) {
                sendUsage(sender,"rpgmonster spawn <怪物ID> [世界 x y z]");
                return;
            }
            location = new Location(world,x.doubleValue(),y.doubleValue(),z.doubleValue());
        }
        String mobId = args[1].trim().toLowerCase(Locale.ROOT);
        MonsterManager manager = plugin.getMonsterManager();
        org.moboxmc.MoBoxGame.RPGMonster.API.MonsterSpawnResult result =
                manager.spawnMonster(mobId,location,"COMMAND",null,null,-1,null,true);
        if (!result.isSuccess()) {
            sendSpawnFailure(sender,mobId,result.getStatus().name().toLowerCase(Locale.ROOT));
            return;
        }
        Entity entity = Bukkit.getEntity(result.getUniqueId());
        Location actual = entity == null ? location : entity.getLocation();
        Map<String,String> placeholders = new LinkedHashMap<String,String>();
        placeholders.put("mob",mobId);
        placeholders.put("uuid",String.valueOf(result.getUniqueId()));
        placeholders.put("world",actual.getWorld().getName());
        placeholders.put("x",format(actual.getX()));
        placeholders.put("y",format(actual.getY()));
        placeholders.put("z",format(actual.getZ()));
        send(sender,"command.spawn-success",placeholders);
    }

    private void sendSpawnFailure(CommandSender sender,String mobId,String reason) {
        Map<String,String> placeholders = new LinkedHashMap<String,String>();
        placeholders.put("mob",mobId);
        placeholders.put("reason",reason);
        send(sender,"command.spawn-failed",placeholders);
    }

    private void handleSpawner(CommandSender sender,String[] args) {
        if (args.length < 2) {
            sendUsage(sender,"rpgmonster spawner <create|start|stop|remove|list>");
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if ("create".equals(action)) {
            handleSpawnerCreate(sender,args);
        } else if ("start".equals(action) || "stop".equals(action)) {
            handleSpawnerToggle(sender,args,"start".equals(action));
        } else if ("remove".equals(action)) {
            handleSpawnerRemove(sender,args);
        } else if ("list".equals(action)) {
            handleSpawnerList(sender,args);
        } else {
            sendUsage(sender,"rpgmonster spawner <create|start|stop|remove|list>");
        }
    }

    private void handleSpawnerCreate(CommandSender sender,String[] args) {
        if (!has(sender,RPGMonsterPermissions.SPAWNER_CREATE)) {
            send(sender,"general.no-permission");
            return;
        }
        if (args.length != 4 && (args.length < 8 || args.length > 11)) {
            sendUsage(sender,"rpgmonster spawner create <刷怪点ID> <怪物ID> [世界 x y z] [半径 间隔 上限]");
            return;
        }
        String id = args[2].trim().toLowerCase(Locale.ROOT);
        String mobId = args[3].trim().toLowerCase(Locale.ROOT);
        SpawnerService spawnerService = plugin.getSpawnerService();
        if (spawnerService.exists(id)) {
            Map<String,String> exists = new LinkedHashMap<String,String>();
            exists.put("id",id);
            send(sender,"command.spawner-exists",exists);
            return;
        }
        if (plugin.getMonsterManager().getDefinition(mobId) == null) {
            Map<String,String> missing = new LinkedHashMap<String,String>();
            missing.put("mob",mobId);
            send(sender,"command.spawner-mob-missing",missing);
            return;
        }
        RPGMonsterSettings settings = plugin.getRpgMonsterSettings();
        World world;
        double x;
        double y;
        double z;
        double radius = settings.getSpawnerDefaultRadius();
        int interval = settings.getSpawnerDefaultIntervalSeconds();
        int maxAlive = settings.getSpawnerDefaultMaxAlive();
        if (args.length == 4) {
            if (!(sender instanceof Player)) {
                send(sender,"general.player-only");
                return;
            }
            Location location = ((Player) sender).getLocation();
            world = location.getWorld();
            x = location.getX();
            y = location.getY();
            z = location.getZ();
        } else {
            world = Bukkit.getWorld(args[4]);
            if (world == null) {
                sendSpawnerInvalid(sender,"WORLD_UNAVAILABLE");
                return;
            }
            Double px = parseDouble(args[5]);
            Double py = parseDouble(args[6]);
            Double pz = parseDouble(args[7]);
            if (px == null || py == null || pz == null) {
                sendSpawnerInvalid(sender,"INVALID_COORDINATES");
                return;
            }
            x = px.doubleValue();
            y = py.doubleValue();
            z = pz.doubleValue();
            if (args.length >= 9) {
                Double pr = parseDouble(args[8]);
                if (pr == null) {
                    sendSpawnerInvalid(sender,"INVALID_RADIUS");
                    return;
                }
                radius = pr.doubleValue();
            }
            if (args.length >= 10) {
                Integer pi = parseInt(args[9]);
                if (pi == null) {
                    sendSpawnerInvalid(sender,"INVALID_INTERVAL");
                    return;
                }
                interval = pi.intValue();
            }
            if (args.length >= 11) {
                Integer pm = parseInt(args[10]);
                if (pm == null) {
                    sendSpawnerInvalid(sender,"INVALID_MAX_ALIVE");
                    return;
                }
                maxAlive = pm.intValue();
            }
        }
        try {
            spawnerService.createGenerated(id,mobId,world,x,y,z,radius,interval,maxAlive);
        } catch (IllegalArgumentException exception) {
            sendSpawnerInvalid(sender,exception.getMessage() == null ? "INVALID" : exception.getMessage());
            return;
        } catch (RuntimeException exception) {
            plugin.getLogger().log(Level.SEVERE,"保存命令刷怪点失败",exception);
            send(sender,"general.internal-error");
            return;
        }
        Map<String,String> placeholders = new LinkedHashMap<String,String>();
        placeholders.put("id",id);
        placeholders.put("mob",mobId);
        send(sender,"command.spawner-created",placeholders);
    }

    private void handleSpawnerToggle(CommandSender sender,String[] args,boolean start) {
        String permission = start ? RPGMonsterPermissions.SPAWNER_START : RPGMonsterPermissions.SPAWNER_STOP;
        if (!has(sender,permission)) {
            send(sender,"general.no-permission");
            return;
        }
        if (args.length != 3) {
            sendUsage(sender,"rpgmonster spawner " + (start ? "start" : "stop") + " <刷怪点ID>");
            return;
        }
        String id = args[2].trim().toLowerCase(Locale.ROOT);
        SpawnerService spawnerService = plugin.getSpawnerService();
        SpawnerDefinition updated;
        try {
            updated = spawnerService.setEnabled(id,start);
        } catch (RuntimeException exception) {
            plugin.getLogger().log(Level.SEVERE,"保存刷怪点启停状态失败",exception);
            send(sender,"general.internal-error");
            return;
        }
        if (updated == null) {
            Map<String,String> missing = new LinkedHashMap<String,String>();
            missing.put("id",id);
            send(sender,"command.spawner-not-found",missing);
            return;
        }
        Map<String,String> placeholders = new LinkedHashMap<String,String>();
        placeholders.put("id",id);
        send(sender,start ? "command.spawner-started" : "command.spawner-stopped",placeholders);
        if (updated.getOrigin() == SpawnerDefinition.Origin.CONFIG) {
            send(sender,"command.spawner-config-note");
        }
    }

    private void handleSpawnerRemove(CommandSender sender,String[] args) {
        if (!has(sender,RPGMonsterPermissions.SPAWNER_REMOVE)) {
            send(sender,"general.no-permission");
            return;
        }
        if (args.length != 3) {
            sendUsage(sender,"rpgmonster spawner remove <刷怪点ID>");
            return;
        }
        String id = args[2].trim().toLowerCase(Locale.ROOT);
        SpawnerService spawnerService = plugin.getSpawnerService();
        SpawnerDefinition removed;
        try {
            removed = spawnerService.remove(id);
        } catch (RuntimeException exception) {
            plugin.getLogger().log(Level.SEVERE,"保存刷怪点移除状态失败",exception);
            send(sender,"general.internal-error");
            return;
        }
        if (removed == null) {
            Map<String,String> missing = new LinkedHashMap<String,String>();
            missing.put("id",id);
            send(sender,"command.spawner-not-found",missing);
            return;
        }
        Map<String,String> placeholders = new LinkedHashMap<String,String>();
        placeholders.put("id",id);
        send(sender,"command.spawner-removed",placeholders);
        if (removed.getOrigin() == SpawnerDefinition.Origin.CONFIG) {
            send(sender,"command.spawner-config-note");
        }
    }

    private void handleSpawnerList(CommandSender sender,String[] args) {
        if (!has(sender,RPGMonsterPermissions.SPAWNER_LIST)) {
            send(sender,"general.no-permission");
            return;
        }
        if (args.length != 2) {
            sendUsage(sender,"rpgmonster spawner list");
            return;
        }
        send(sender,"command.spawner-list-header");
        List<SpawnerDefinition> spawners = plugin.getSpawnerService().list();
        if (spawners.isEmpty()) {
            send(sender,"command.spawner-list-empty");
            return;
        }
        for (int i = 0; i < spawners.size(); i++) {
            SpawnerDefinition spawner = spawners.get(i);
            Map<String,String> placeholders = new LinkedHashMap<String,String>();
            placeholders.put("id",spawner.getId());
            placeholders.put("mob",spawner.getMobId());
            placeholders.put("world",spawner.getWorldName());
            placeholders.put("x",format(spawner.getX()));
            placeholders.put("y",format(spawner.getY()));
            placeholders.put("z",format(spawner.getZ()));
            placeholders.put("state",plugin.getMessages().raw(spawner.isEnabled()
                    ? "command.spawner-state-enabled" : "command.spawner-state-disabled"));
            placeholders.put("alive",String.valueOf(
                    plugin.getMonsterManager().countBySpawner(spawner.getId())));
            placeholders.put("max",String.valueOf(spawner.getMaxAlive()));
            placeholders.put("origin",plugin.getMessages().raw(spawner.getOrigin() == SpawnerDefinition.Origin.CONFIG
                    ? "command.spawner-origin-config" : "command.spawner-origin-generated"));
            send(sender,"command.spawner-list-entry",placeholders);
        }
    }

    private void handleKillAll(CommandSender sender,String[] args) {
        if (!has(sender,RPGMonsterPermissions.KILL_ALL)) {
            send(sender,"general.no-permission");
            return;
        }
        if (args.length > 2) {
            sendUsage(sender,"rpgmonster killall [怪物ID]");
            return;
        }
        String filter = args.length == 2 ? args[1].trim().toLowerCase(Locale.ROOT) : null;
        int count = plugin.getMonsterManager().removeAll(filter);
        if (count <= 0) {
            send(sender,"command.killall-none");
            return;
        }
        Map<String,String> placeholders = new LinkedHashMap<String,String>();
        placeholders.put("count",String.valueOf(count));
        send(sender,"command.killall-done",placeholders);
    }

    private void handleReload(CommandSender sender,String[] args) {
        if (!has(sender,RPGMonsterPermissions.RELOAD)) {
            send(sender,"general.no-permission");
            return;
        }
        if (args.length != 1) {
            sendUsage(sender,"rpgmonster reload");
            return;
        }
        boolean success = plugin.reloadPluginConfig();
        send(sender,success ? "general.reload-success" : "general.reload-failed");
    }

    private void handleStatus(CommandSender sender,String[] args) {
        if (!has(sender,RPGMonsterPermissions.STATUS)) {
            send(sender,"general.no-permission");
            return;
        }
        if (args.length != 1) {
            sendUsage(sender,"rpgmonster status");
            return;
        }
        send(sender,"command.status-header");
        Set<String> ids = plugin.getMonsterManager().getDefinitionIds();
        Map<String,String> definitions = new LinkedHashMap<String,String>();
        definitions.put("count",String.valueOf(ids.size()));
        definitions.put("mobs",ids.isEmpty() ? "-" : join(ids));
        send(sender,"command.status-definitions",definitions);
        Map<String,String> active = new LinkedHashMap<String,String>();
        active.put("count",String.valueOf(plugin.getMonsterManager().getActiveCount()));
        send(sender,"command.status-active",active);
        SpawnerService spawnerService = plugin.getSpawnerService();
        Map<String,String> spawners = new LinkedHashMap<String,String>();
        spawners.put("total",String.valueOf(spawnerService.list().size()));
        spawners.put("enabled",String.valueOf(spawnerService.getEnabledCount()));
        send(sender,"command.status-spawners",spawners);
        send(sender,plugin.getLevelPointService().isAvailable()
                ? "command.status-level-enabled" : "command.status-level-disabled");
    }

    private void sendUsage(CommandSender sender,String usage) {
        Map<String,String> placeholders = new LinkedHashMap<String,String>();
        placeholders.put("usage",usage);
        send(sender,"command.usage",placeholders);
    }

    private void sendSpawnerInvalid(CommandSender sender,String reason) {
        Map<String,String> placeholders = new LinkedHashMap<String,String>();
        placeholders.put("reason",reason);
        send(sender,"command.spawner-invalid",placeholders);
    }

    private void send(CommandSender sender,String key) {
        sender.sendMessage(plugin.getMessages().getWithPrefix(key));
    }

    private void send(CommandSender sender,String key,Map<String,?> placeholders) {
        sender.sendMessage(plugin.getMessages().getWithPrefix(key,placeholders));
    }

    private boolean has(CommandSender sender,String permission) {
        return sender.hasPermission(RPGMonsterPermissions.ADMIN) || sender.hasPermission(permission);
    }

    private static Double parseDouble(String value) {
        try {
            double parsed = Double.parseDouble(value);
            return Double.isNaN(parsed) || Double.isInfinite(parsed) ? null : Double.valueOf(parsed);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseInt(String value) {
        try {
            return Integer.valueOf(Integer.parseInt(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String format(double value) {
        return String.format(Locale.ROOT,"%.1f",value);
    }

    private static String join(Set<String> values) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(value);
        }
        return builder.toString();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args) {
        if (args.length == 0) {
            return filter(ROOT_COMMANDS,"");
        }
        if (args.length == 1) {
            return filter(ROOT_COMMANDS,args[0]);
        }
        String subcommand = args[0].toLowerCase(Locale.ROOT);
        if ("spawn".equals(subcommand)) {
            if (args.length == 2) {
                return filter(plugin.getMonsterManager().getDefinitionIds(),args[1]);
            }
            if (args.length == 3) {
                return filter(worldNames(),args[2]);
            }
            return Collections.emptyList();
        }
        if ("killall".equals(subcommand)) {
            return args.length == 2
                    ? filter(plugin.getMonsterManager().getDefinitionIds(),args[1])
                    : Collections.emptyList();
        }
        if (!"spawner".equals(subcommand)) {
            return Collections.emptyList();
        }
        if (args.length == 2) {
            return filter(SPAWNER_COMMANDS,args[1]);
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if ("create".equals(action)) {
            if (args.length == 4) {
                return filter(plugin.getMonsterManager().getDefinitionIds(),args[3]);
            }
            if (args.length == 5) {
                return filter(worldNames(),args[4]);
            }
            return Collections.emptyList();
        }
        if (("start".equals(action) || "stop".equals(action) || "remove".equals(action))
                && args.length == 3) {
            return filter(spawnerIds(),args[2]);
        }
        return Collections.emptyList();
    }

    private List<String> spawnerIds() {
        List<String> ids = new ArrayList<String>();
        List<SpawnerDefinition> spawners = plugin.getSpawnerService().list();
        for (int i = 0; i < spawners.size(); i++) {
            ids.add(spawners.get(i).getId());
        }
        return ids;
    }

    private List<String> worldNames() {
        List<World> worlds = Bukkit.getWorlds();
        List<String> names = new ArrayList<String>(worlds.size());
        for (int i = 0; i < worlds.size(); i++) {
            names.add(worlds.get(i).getName());
        }
        return names;
    }

    private static List<String> filter(Iterable<String> values,String prefix) {
        String lower = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<String>();
        for (String value : values) {
            if (value != null && value.toLowerCase(Locale.ROOT).startsWith(lower)) {
                result.add(value);
            }
        }
        Collections.sort(result);
        return result;
    }
}