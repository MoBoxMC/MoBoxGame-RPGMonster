package org.moboxmc.MoBoxGame.RPGMonster.API;

import org.bukkit.Location;

import java.util.UUID;

/**
 * 自定义怪物的只读快照。
 */
public final class MonsterInfo {
    private final UUID uniqueId;
    private final String mobId;
    private final String faction;
    private final String source;
    private final String spawnerId;
    private final UUID summonerId;
    private final int level;
    private final double health;
    private final double maxHealth;
    private final double attackDamage;
    private final double followRange;
    private final boolean friendlyFire;
    private final Location location;

    public MonsterInfo(UUID uniqueId,String mobId,String faction,String source,String spawnerId,
                       UUID summonerId,int level,double health,double maxHealth,double attackDamage,
                       double followRange,boolean friendlyFire,Location location) {
        this.uniqueId = uniqueId;
        this.mobId = mobId;
        this.faction = faction;
        this.source = source;
        this.spawnerId = spawnerId;
        this.summonerId = summonerId;
        this.level = level;
        this.health = health;
        this.maxHealth = maxHealth;
        this.attackDamage = attackDamage;
        this.followRange = followRange;
        this.friendlyFire = friendlyFire;
        this.location = location == null ? null : location.clone();
    }

    public UUID getUniqueId() {
        return uniqueId;
    }

    public String getMobId() {
        return mobId;
    }

    public String getFaction() {
        return faction;
    }

    public String getSource() {
        return source;
    }

    public String getSpawnerId() {
        return spawnerId;
    }

    public UUID getSummonerId() {
        return summonerId;
    }

    public int getLevel() {
        return level;
    }

    public double getHealth() {
        return health;
    }

    public double getMaxHealth() {
        return maxHealth;
    }

    public double getAttackDamage() {
        return attackDamage;
    }

    public double getFollowRange() {
        return followRange;
    }

    public boolean isFriendlyFire() {
        return friendlyFire;
    }

    public Location getLocation() {
        return location == null ? null : location.clone();
    }
}