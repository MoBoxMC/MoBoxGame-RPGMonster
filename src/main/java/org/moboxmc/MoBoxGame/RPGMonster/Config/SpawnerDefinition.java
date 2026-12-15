package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.bukkit.Location;
import org.bukkit.World;

/**
 * 刷怪点不可变定义。
 */
public final class SpawnerDefinition {
    public enum Origin {
        CONFIG,
        GENERATED
    }

    public enum Weather {
        ANY,
        CLEAR,
        RAIN,
        THUNDER
    }

    private final String id;
    private final String mobId;
    private final String worldName;
    private final double x;
    private final double y;
    private final double z;
    private final double radius;
    private final int intervalSeconds;
    private final int maxAlive;
    private final int minPlayers;
    private final double playerRadius;
    private final long timeMin;
    private final long timeMax;
    private final Weather weather;
    private final Origin origin;
    private final boolean enabled;

    public SpawnerDefinition(String id,String mobId,String worldName,double x,double y,double z,double radius,
                             int intervalSeconds,int maxAlive,int minPlayers,double playerRadius,long timeMin,
                             long timeMax,Weather weather,Origin origin,boolean enabled) {
        this.id = id;
        this.mobId = mobId;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.radius = radius;
        this.intervalSeconds = intervalSeconds;
        this.maxAlive = maxAlive;
        this.minPlayers = minPlayers;
        this.playerRadius = playerRadius;
        this.timeMin = timeMin;
        this.timeMax = timeMax;
        this.weather = weather;
        this.origin = origin;
        this.enabled = enabled;
    }

    public String getId() {
        return id;
    }

    public String getMobId() {
        return mobId;
    }

    public String getWorldName() {
        return worldName;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public double getRadius() {
        return radius;
    }

    public int getIntervalSeconds() {
        return intervalSeconds;
    }

    public int getMaxAlive() {
        return maxAlive;
    }

    public int getMinPlayers() {
        return minPlayers;
    }

    public double getPlayerRadius() {
        return playerRadius;
    }

    public long getTimeMin() {
        return timeMin;
    }

    public long getTimeMax() {
        return timeMax;
    }

    public Weather getWeather() {
        return weather;
    }

    public Origin getOrigin() {
        return origin;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Location toLocation(World world) {
        return new Location(world,x,y,z);
    }

    public SpawnerDefinition withEnabled(boolean newEnabled) {
        return new SpawnerDefinition(id,mobId,worldName,x,y,z,radius,intervalSeconds,maxAlive,minPlayers,
                playerRadius,timeMin,timeMax,weather,origin,newEnabled);
    }
}