package org.moboxmc.MoBoxGame.RPGMonster.Monster;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Platform.LibScheduler;
import org.moboxmc.MoBoxGame.Lib.Platform.LibTask;
import org.moboxmc.MoBoxGame.RPGMonster.API.MonsterSpawnResult;
import org.moboxmc.MoBoxGame.RPGMonster.Config.GeneratedSpawnerStore;
import org.moboxmc.MoBoxGame.RPGMonster.Config.MobDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.Config.RPGMonsterSettings;
import org.moboxmc.MoBoxGame.RPGMonster.Config.SpawnerDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.AbilitySupport;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * 刷怪点运行服务：条件检查、区块安全生成、启停与命令持久化。
 */
public final class SpawnerService {
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");

    private final LibLogger logger;
    private final LibScheduler scheduler;
    private final MonsterManager monsterManager;
    private final GeneratedSpawnerStore store;
    private final ConcurrentMap<String,SpawnerDefinition> spawners =
            new ConcurrentHashMap<String,SpawnerDefinition>();
    private final ConcurrentMap<String,Long> lastAttemptMillis =
            new ConcurrentHashMap<String,Long>();
    private volatile RPGMonsterSettings settings;
    private LibTask task;

    public SpawnerService(LibLogger logger,LibScheduler scheduler,RPGMonsterSettings settings,
                          MonsterManager monsterManager,GeneratedSpawnerStore store,
                          Map<String,SpawnerDefinition> initialSpawners) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.settings = settings;
        this.monsterManager = monsterManager;
        this.store = store;
        if (initialSpawners != null) {
            this.spawners.putAll(initialSpawners);
        }
    }

    public void start() {
        scheduleTick();
    }

    private void scheduleTick() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        long period = settings.getSpawnerTickMillis();
        task = scheduler.runSyncTimer(new Runnable() {
            @Override
            public void run() {
                tick();
            }
        },period,period);
    }

    public void shutdown() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        lastAttemptMillis.clear();
    }

    public void reload(RPGMonsterSettings newSettings,Map<String,SpawnerDefinition> newSpawners) {
        long previousTickMillis = this.settings.getSpawnerTickMillis();
        this.settings = newSettings;
        spawners.clear();
        if (newSpawners != null) {
            spawners.putAll(newSpawners);
        }
        lastAttemptMillis.clear();
        if (previousTickMillis != newSettings.getSpawnerTickMillis()) {
            scheduleTick();
        }
    }

    public List<SpawnerDefinition> list() {
        List<SpawnerDefinition> result = new ArrayList<SpawnerDefinition>(spawners.values());
        Collections.sort(result,new java.util.Comparator<SpawnerDefinition>() {
            @Override
            public int compare(SpawnerDefinition left,SpawnerDefinition right) {
                return left.getId().compareTo(right.getId());
            }
        });
        return result;
    }

    public SpawnerDefinition get(String id) {
        return id == null ? null : spawners.get(id.trim().toLowerCase(Locale.ROOT));
    }

    public boolean exists(String id) {
        return get(id) != null;
    }

    public int getEnabledCount() {
        int count = 0;
        for (SpawnerDefinition definition : spawners.values()) {
            if (definition.isEnabled()) {
                count++;
            }
        }
        return count;
    }

    public SpawnerDefinition createGenerated(String id,String mobId,World world,double x,double y,double z,
                                             double radius,int intervalSeconds,int maxAlive) {
        String normalizedId = id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
        if (!ID_PATTERN.matcher(normalizedId).matches()) {
            throw new IllegalArgumentException("INVALID_ID");
        }
        String normalizedMobId = mobId == null ? "" : mobId.trim().toLowerCase(Locale.ROOT);
        MobDefinition mob = monsterManager.getDefinition(normalizedMobId);
        if (mob == null) {
            throw new IllegalArgumentException("UNKNOWN_MOB");
        }
        if (world == null) {
            throw new IllegalArgumentException("WORLD_UNAVAILABLE");
        }
        if (radius <= 0.0D || radius > 256.0D) {
            throw new IllegalArgumentException("INVALID_RADIUS");
        }
        if (intervalSeconds <= 0 || maxAlive <= 0) {
            throw new IllegalArgumentException("INVALID_INTERVAL_OR_MAX_ALIVE");
        }
        SpawnerDefinition definition = new SpawnerDefinition(normalizedId,normalizedMobId,world.getName(),
                x,y,z,radius,intervalSeconds,maxAlive,settings.getSpawnerDefaultMinPlayers(),
                settings.getSpawnerDefaultPlayerRadius(),0L,24000L,SpawnerDefinition.Weather.ANY,
                SpawnerDefinition.Origin.GENERATED,true);
        spawners.put(normalizedId,definition);
        saveGenerated();
        return definition;
    }

    public SpawnerDefinition setEnabled(String id,boolean enabled) {
        String normalized = id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
        SpawnerDefinition current = spawners.get(normalized);
        if (current == null) {
            return null;
        }
        SpawnerDefinition updated = current.withEnabled(enabled);
        spawners.put(normalized,updated);
        if (updated.getOrigin() == SpawnerDefinition.Origin.GENERATED) {
            saveGenerated();
        }
        return updated;
    }

    public SpawnerDefinition remove(String id) {
        String normalized = id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
        SpawnerDefinition removed = spawners.remove(normalized);
        if (removed != null && removed.getOrigin() == SpawnerDefinition.Origin.GENERATED) {
            saveGenerated();
        }
        lastAttemptMillis.remove(normalized);
        return removed;
    }

    private void saveGenerated() {
        Map<String,SpawnerDefinition> snapshot = new LinkedHashMap<String,SpawnerDefinition>();
        for (SpawnerDefinition definition : spawners.values()) {
            if (definition.getOrigin() == SpawnerDefinition.Origin.GENERATED) {
                snapshot.put(definition.getId(),definition);
            }
        }
        store.save(snapshot);
    }

    private void tick() {
        long now = System.currentTimeMillis();
        List<SpawnerDefinition> snapshot = list();
        for (int i = 0; i < snapshot.size(); i++) {
            SpawnerDefinition definition = snapshot.get(i);
            if (!definition.isEnabled()) {
                continue;
            }
            long intervalMillis = definition.getIntervalSeconds() * 1000L;
            Long last = lastAttemptMillis.get(definition.getId());
            if (last != null && now - last.longValue() < intervalMillis) {
                continue;
            }
            lastAttemptMillis.put(definition.getId(),Long.valueOf(now));
            World world = Bukkit.getWorld(definition.getWorldName());
            if (world == null) {
                continue;
            }
            if (monsterManager.countBySpawner(definition.getId()) >= definition.getMaxAlive()) {
                continue;
            }
            Location center = definition.toLocation(world);
            if (!conditionsMet(definition,world,center)) {
                continue;
            }
            Location spawnLocation = chooseLoadedLocation(definition,world);
            if (spawnLocation == null) {
                logger.debug("刷怪点 " + definition.getId() + " 附近没有已加载区块，跳过本次生成");
                continue;
            }
            MonsterSpawnResult result = monsterManager.spawnFromSpawner(definition,spawnLocation);
            if (!result.isSuccess()) {
                logger.debug("刷怪点 " + definition.getId() + " 生成失败：" + result.getStatus());
            }
        }
    }

    private boolean conditionsMet(SpawnerDefinition definition,World world,Location center) {
        if (!matchesTime(world.getTime(),definition.getTimeMin(),definition.getTimeMax())) {
            return false;
        }
        if (!matchesWeather(world,definition.getWeather())) {
            return false;
        }
        if (definition.getMinPlayers() > 0) {
            int nearby = 0;
            double radiusSquared = definition.getPlayerRadius() * definition.getPlayerRadius();
            List<Player> players = world.getPlayers();
            for (int i = 0; i < players.size(); i++) {
                Player player = players.get(i);
                if (AbilitySupport.isTargetable(player)
                        && player.getLocation().distanceSquared(center) <= radiusSquared) {
                    nearby++;
                }
            }
            return nearby >= definition.getMinPlayers();
        }
        return true;
    }

    private Location chooseLoadedLocation(SpawnerDefinition definition,World world) {
        int attempts = settings.getSpawnerChunkAttempts();
        for (int i = 0; i < attempts; i++) {
            double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0D;
            double distance = Math.sqrt(ThreadLocalRandom.current().nextDouble()) * definition.getRadius();
            double x = definition.getX() + Math.cos(angle) * distance;
            double z = definition.getZ() + Math.sin(angle) * distance;
            int chunkX = ((int) Math.floor(x)) >> 4;
            int chunkZ = ((int) Math.floor(z)) >> 4;
            if (world.isChunkLoaded(chunkX,chunkZ)) {
                return new Location(world,x,definition.getY(),z);
            }
        }
        return null;
    }

    private static boolean matchesTime(long time,long min,long max) {
        long normalized = ((time % 24000L) + 24000L) % 24000L;
        if (min <= max) {
            return normalized >= min && normalized <= max;
        }
        return normalized >= min || normalized <= max;
    }

    private static boolean matchesWeather(World world,SpawnerDefinition.Weather weather) {
        if (weather == SpawnerDefinition.Weather.ANY) {
            return true;
        }
        if (weather == SpawnerDefinition.Weather.THUNDER) {
            return world.isThundering();
        }
        if (weather == SpawnerDefinition.Weather.RAIN) {
            return world.hasStorm();
        }
        return !world.hasStorm() && !world.isThundering();
    }
}