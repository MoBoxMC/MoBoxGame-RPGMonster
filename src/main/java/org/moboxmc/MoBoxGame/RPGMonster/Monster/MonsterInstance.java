package org.moboxmc.MoBoxGame.RPGMonster.Monster;

import java.util.UUID;

/**
 * 自定义怪物的运行期状态；仅在 Spigot 主线程写读。
 */
public final class MonsterInstance {
    private final UUID uniqueId;
    private final String mobId;
    private final String faction;
    private final String source;
    private final String spawnerId;
    private final UUID summonerId;
    private final int level;
    private final long spawnedAtMillis;
    private long nextAiAtMillis;
    private long nextNameAtMillis;
    private boolean dead;

    MonsterInstance(UUID uniqueId,String mobId,String faction,String source,String spawnerId,
                    UUID summonerId,int level,long spawnedAtMillis) {
        this.uniqueId = uniqueId;
        this.mobId = mobId;
        this.faction = faction;
        this.source = source;
        this.spawnerId = spawnerId;
        this.summonerId = summonerId;
        this.level = level;
        this.spawnedAtMillis = spawnedAtMillis;
    }

    public UUID getUniqueId() {
        return uniqueId;
    }

    String getMobId() {
        return mobId;
    }

    String getFaction() {
        return faction;
    }

    String getSource() {
        return source;
    }

    String getSpawnerId() {
        return spawnerId;
    }

    UUID getSummonerId() {
        return summonerId;
    }

    int getLevel() {
        return level;
    }

    long getSpawnedAtMillis() {
        return spawnedAtMillis;
    }

    long getNextAiAtMillis() {
        return nextAiAtMillis;
    }

    void setNextAiAtMillis(long nextAiAtMillis) {
        this.nextAiAtMillis = nextAiAtMillis;
    }

    long getNextNameAtMillis() {
        return nextNameAtMillis;
    }

    void setNextNameAtMillis(long nextNameAtMillis) {
        this.nextNameAtMillis = nextNameAtMillis;
    }

    boolean markDead() {
        if (dead) {
            return false;
        }
        dead = true;
        return true;
    }
}