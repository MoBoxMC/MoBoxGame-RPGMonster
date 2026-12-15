package org.moboxmc.MoBoxGame.RPGMonster.Monster;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/**
 * 自定义怪物 PDC 键集合。
 */
final class MonsterKeys {
    final NamespacedKey mobId;
    final NamespacedKey faction;
    final NamespacedKey source;
    final NamespacedKey spawnerId;
    final NamespacedKey summonerId;
    final NamespacedKey level;

    MonsterKeys(Plugin plugin) {
        this.mobId = new NamespacedKey(plugin,"mob-id");
        this.faction = new NamespacedKey(plugin,"faction");
        this.source = new NamespacedKey(plugin,"source");
        this.spawnerId = new NamespacedKey(plugin,"spawner-id");
        this.summonerId = new NamespacedKey(plugin,"summoner-id");
        this.level = new NamespacedKey(plugin,"level");
    }
}