package org.moboxmc.MoBoxGame.RPGMonster.API;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.moboxmc.MoBoxGame.RPGMonster.Integration.HookRegistry;
import org.moboxmc.MoBoxGame.RPGMonster.Monster.MonsterManager;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.AbilityRegistry;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.MonsterAbility;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.TargetSelector;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.Trigger;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * RPGMonsterApi 的默认实现，仅做委托与参数边界处理。
 */
public final class RPGMonsterApiService implements RPGMonsterApi {
    private final MonsterManager monsterManager;
    private final AbilityRegistry abilityRegistry;
    private final HookRegistry hookRegistry;

    public RPGMonsterApiService(MonsterManager monsterManager,AbilityRegistry abilityRegistry,
                                HookRegistry hookRegistry) {
        this.monsterManager = monsterManager;
        this.abilityRegistry = abilityRegistry;
        this.hookRegistry = hookRegistry;
    }

    @Override
    public String getApiVersion() {
        return API_VERSION;
    }

    @Override
    public MonsterSpawnResult spawnMonster(String mobId,Location location) {
        return monsterManager.spawnMonster(mobId,location,"API",null,null,-1,null,true);
    }

    @Override
    public MonsterSpawnResult spawnMonster(String mobId,Location location,String faction,int level) {
        return monsterManager.spawnMonster(mobId,location,"API",null,faction,level,null,true);
    }

    @Override
    public boolean isCustomMonster(Entity entity) {
        return monsterManager.isCustomMonster(entity);
    }

    @Override
    public MonsterInfo getMonster(Entity entity) {
        return monsterManager.getMonster(entity);
    }

    @Override
    public MonsterInfo getMonster(UUID uniqueId) {
        return monsterManager.getMonster(uniqueId);
    }

    @Override
    public List<MonsterInfo> getMonsters() {
        return monsterManager.getMonsters();
    }

    @Override
    public List<MonsterInfo> getMonsters(String mobId) {
        return monsterManager.getMonsters(mobId);
    }

    @Override
    public boolean removeMonster(UUID uniqueId,String reason) {
        return monsterManager.removeMonster(uniqueId,reason);
    }

    @Override
    public int removeMonsters(String mobId) {
        return monsterManager.removeAll(mobId);
    }

    @Override
    public Set<String> getMonsterIds() {
        return monsterManager.getDefinitionIds();
    }

    @Override
    public void registerHook(RPGMonsterHook hook) {
        hookRegistry.register(hook);
    }

    @Override
    public void unregisterHook(RPGMonsterHook hook) {
        hookRegistry.unregister(hook);
    }

    @Override
    public void registerAbility(String type,MonsterAbility ability) {
        abilityRegistry.registerAbility(type,ability);
    }

    @Override
    public boolean unregisterAbility(String type) {
        return abilityRegistry.unregisterAbility(type);
    }

    @Override
    public void registerTrigger(String type,Trigger trigger) {
        abilityRegistry.registerTrigger(type,trigger);
    }

    @Override
    public boolean unregisterTrigger(String type) {
        return abilityRegistry.unregisterTrigger(type);
    }

    @Override
    public void registerTargetSelector(String type,TargetSelector selector) {
        abilityRegistry.registerTargetSelector(type,selector);
    }

    @Override
    public boolean unregisterTargetSelector(String type) {
        return abilityRegistry.unregisterTargetSelector(type);
    }
}