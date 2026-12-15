package org.moboxmc.MoBoxGame.RPGMonster.API;

import java.util.UUID;

/**
 * 自定义怪物生成结果。
 */
public final class MonsterSpawnResult {
    private final MonsterSpawnStatus status;
    private final UUID uniqueId;

    private MonsterSpawnResult(MonsterSpawnStatus status,UUID uniqueId) {
        this.status = status;
        this.uniqueId = uniqueId;
    }

    public static MonsterSpawnResult success(UUID uniqueId) {
        return new MonsterSpawnResult(MonsterSpawnStatus.SUCCESS,uniqueId);
    }

    public static MonsterSpawnResult failure(MonsterSpawnStatus status) {
        return new MonsterSpawnResult(status,null);
    }

    public MonsterSpawnStatus getStatus() {
        return status;
    }

    public UUID getUniqueId() {
        return uniqueId;
    }

    public boolean isSuccess() {
        return status == MonsterSpawnStatus.SUCCESS;
    }
}