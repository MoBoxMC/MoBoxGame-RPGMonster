package org.moboxmc.MoBoxGame.RPGMonster.Skill;

import org.bukkit.Location;

import java.util.UUID;

/**
 * 技能引擎到怪物实例管理器的内部生成桥接。
 */
public interface MonsterSpawnGateway {
    boolean summonMonster(String mobId,Location location,String faction,int level,UUID summonerId);
}