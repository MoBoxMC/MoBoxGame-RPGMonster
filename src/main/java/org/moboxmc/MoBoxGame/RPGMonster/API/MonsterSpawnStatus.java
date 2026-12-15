package org.moboxmc.MoBoxGame.RPGMonster.API;

/**
 * 自定义怪物生成结果状态。
 */
public enum MonsterSpawnStatus {
    SUCCESS,
    UNKNOWN_MOB,
    WORLD_UNAVAILABLE,
    CHUNK_NOT_LOADED,
    LIMIT_REACHED,
    INVALID_LOCATION,
    FAILED
}