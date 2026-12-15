package org.moboxmc.MoBoxGame.RPGMonster.API;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.MonsterAbility;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.TargetSelector;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.Trigger;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * MoBoxGame-RPGMonster 公开 API。
 *
 * 服务通过 Bukkit ServicesManager 注册，调用方不得强转插件主类。
 */
public interface RPGMonsterApi {
    String API_VERSION = "1.0";

    String getApiVersion();

    MonsterSpawnResult spawnMonster(String mobId, Location location);

    MonsterSpawnResult spawnMonster(String mobId, Location location, String faction, int level);

    boolean isCustomMonster(Entity entity);

    MonsterInfo getMonster(Entity entity);

    MonsterInfo getMonster(UUID uniqueId);

    List<MonsterInfo> getMonsters();

    List<MonsterInfo> getMonsters(String mobId);

    boolean removeMonster(UUID uniqueId, String reason);

    int removeMonsters(String mobId);

    Set<String> getMonsterIds();

    void registerHook(RPGMonsterHook hook);

    void unregisterHook(RPGMonsterHook hook);

    void registerAbility(String type, MonsterAbility ability);

    boolean unregisterAbility(String type);

    void registerTrigger(String type, Trigger trigger);

    boolean unregisterTrigger(String type);

    void registerTargetSelector(String type, TargetSelector selector);

    boolean unregisterTargetSelector(String type);
}