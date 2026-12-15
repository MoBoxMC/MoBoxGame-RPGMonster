package org.moboxmc.MoBoxGame.RPGMonster.API;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * 外部插件可选挂接接口。
 *
 * 所有回调都在 Spigot 主线程执行；实现应保持轻量，避免阻塞或抛异常。
 */
public interface RPGMonsterHook {
    String getName();

    void onMonsterSpawn(MonsterInfo monster, Location location);

    void onMonsterDamage(MonsterInfo monster, Entity attacker, double amount);

    void onMonsterDeath(MonsterInfo monster, Entity killer);

    void onMonsterRemove(MonsterInfo monster, String reason);
}