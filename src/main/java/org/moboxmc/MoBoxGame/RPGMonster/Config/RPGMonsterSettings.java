package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.ConfigException;

/**
 * 全局配置快照。热重载时整体替换，不修改静态状态。
 */
public final class RPGMonsterSettings {
    private final int configVersion;
    private final String serverId;
    private final int maxActiveMonsters;
    private final long monsterTickMillis;
    private final long monsterAiRefreshMillis;
    private final long monsterNameRefreshMillis;
    private final double monsterNameVisibilityRadius;
    private final long spawnerTickMillis;
    private final int spawnerChunkAttempts;
    private final double spawnerDefaultRadius;
    private final int spawnerDefaultIntervalSeconds;
    private final int spawnerDefaultMaxAlive;
    private final int spawnerDefaultMinPlayers;
    private final double spawnerDefaultPlayerRadius;
    private final boolean levelIntegrationEnabled;

    private RPGMonsterSettings(int configVersion,String serverId,int maxActiveMonsters,long monsterTickMillis,
                               long monsterAiRefreshMillis,long monsterNameRefreshMillis,
                               double monsterNameVisibilityRadius,long spawnerTickMillis,int spawnerChunkAttempts,
                               double spawnerDefaultRadius,int spawnerDefaultIntervalSeconds,
                               int spawnerDefaultMaxAlive,int spawnerDefaultMinPlayers,
                               double spawnerDefaultPlayerRadius,boolean levelIntegrationEnabled) {
        this.configVersion = configVersion;
        this.serverId = serverId;
        this.maxActiveMonsters = maxActiveMonsters;
        this.monsterTickMillis = monsterTickMillis;
        this.monsterAiRefreshMillis = monsterAiRefreshMillis;
        this.monsterNameRefreshMillis = monsterNameRefreshMillis;
        this.monsterNameVisibilityRadius = monsterNameVisibilityRadius;
        this.spawnerTickMillis = spawnerTickMillis;
        this.spawnerChunkAttempts = spawnerChunkAttempts;
        this.spawnerDefaultRadius = spawnerDefaultRadius;
        this.spawnerDefaultIntervalSeconds = spawnerDefaultIntervalSeconds;
        this.spawnerDefaultMaxAlive = spawnerDefaultMaxAlive;
        this.spawnerDefaultMinPlayers = spawnerDefaultMinPlayers;
        this.spawnerDefaultPlayerRadius = spawnerDefaultPlayerRadius;
        this.levelIntegrationEnabled = levelIntegrationEnabled;
    }

    public static RPGMonsterSettings load(Config config) {
        if (config == null) {
            throw new ConfigException("全局配置不能为空");
        }
        int version = config.getInt("config-version",-1);
        if (version != 1) {
            throw new ConfigException("config-version 必须为 1，当前值：" + version);
        }
        String serverId = config.getString("server-id","rpgmonster-01");
        if (serverId == null || serverId.trim().isEmpty()) {
            throw new ConfigException("server-id 不能为空");
        }
        int maxActive = positive(config.getInt("limits.max-active-monsters",2000),"limits.max-active-monsters");
        long monsterTick = positiveLong(config.getLong("monster.tick-millis",500L),"monster.tick-millis");
        long aiRefresh = positiveLong(config.getLong("monster.ai-refresh-millis",1000L),
                "monster.ai-refresh-millis");
        long nameRefresh = positiveLong(config.getLong("monster.name-refresh-millis",1000L),
                "monster.name-refresh-millis");
        double visibilityRadius = positiveDouble(doubleValue(config,"monster.name-visibility-radius",32.0D),
                "monster.name-visibility-radius");
        long spawnerTick = positiveLong(config.getLong("spawner.tick-millis",1000L),"spawner.tick-millis");
        int attempts = positive(config.getInt("spawner.chunk-attempts",8),"spawner.chunk-attempts");
        double defaultRadius = positiveDouble(doubleValue(config,"spawner.defaults.radius",8.0D),
                "spawner.defaults.radius");
        int defaultInterval = positive(config.getInt("spawner.defaults.interval-seconds",30),
                "spawner.defaults.interval-seconds");
        int defaultMaxAlive = positive(config.getInt("spawner.defaults.max-alive",3),
                "spawner.defaults.max-alive");
        int defaultMinPlayers = config.getInt("spawner.defaults.min-players",1);
        if (defaultMinPlayers < 0) {
            throw new ConfigException("spawner.defaults.min-players 不能小于 0");
        }
        double defaultPlayerRadius = positiveDouble(doubleValue(config,"spawner.defaults.player-radius",16.0D),
                "spawner.defaults.player-radius");
        return new RPGMonsterSettings(
                version,
                serverId.trim(),
                maxActive,
                monsterTick,
                aiRefresh,
                nameRefresh,
                visibilityRadius,
                spawnerTick,
                attempts,
                defaultRadius,
                defaultInterval,
                defaultMaxAlive,
                defaultMinPlayers,
                defaultPlayerRadius,
                config.getBoolean("integration.level.enabled",true));
    }

    private static double doubleValue(Config config,String key,double defaultValue) {
        Object value = config.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            throw new ConfigException(key + " 必须是数字");
        }
    }
    private static int positive(int value,String key) {
        if (value <= 0) {
            throw new ConfigException(key + " 必须大于 0");
        }
        return value;
    }

    private static long positiveLong(long value,String key) {
        if (value <= 0L) {
            throw new ConfigException(key + " 必须大于 0");
        }
        return value;
    }

    private static double positiveDouble(double value,String key) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value <= 0.0D) {
            throw new ConfigException(key + " 必须大于 0");
        }
        return value;
    }

    public int getConfigVersion() {
        return configVersion;
    }

    public String getServerId() {
        return serverId;
    }

    public int getMaxActiveMonsters() {
        return maxActiveMonsters;
    }

    public long getMonsterTickMillis() {
        return monsterTickMillis;
    }

    public long getMonsterAiRefreshMillis() {
        return monsterAiRefreshMillis;
    }

    public long getMonsterNameRefreshMillis() {
        return monsterNameRefreshMillis;
    }

    public double getMonsterNameVisibilityRadius() {
        return monsterNameVisibilityRadius;
    }

    public long getSpawnerTickMillis() {
        return spawnerTickMillis;
    }

    public int getSpawnerChunkAttempts() {
        return spawnerChunkAttempts;
    }

    public double getSpawnerDefaultRadius() {
        return spawnerDefaultRadius;
    }

    public int getSpawnerDefaultIntervalSeconds() {
        return spawnerDefaultIntervalSeconds;
    }

    public int getSpawnerDefaultMaxAlive() {
        return spawnerDefaultMaxAlive;
    }

    public int getSpawnerDefaultMinPlayers() {
        return spawnerDefaultMinPlayers;
    }

    public double getSpawnerDefaultPlayerRadius() {
        return spawnerDefaultPlayerRadius;
    }

    public boolean isLevelIntegrationEnabled() {
        return levelIntegrationEnabled;
    }
}