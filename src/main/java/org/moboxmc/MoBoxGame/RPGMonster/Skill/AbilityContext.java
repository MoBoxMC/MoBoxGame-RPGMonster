package org.moboxmc.MoBoxGame.RPGMonster.Skill;

import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.moboxmc.MoBoxGame.RPGMonster.API.MonsterInfo;
import org.moboxmc.MoBoxGame.RPGMonster.API.RPGMonsterApi;
import org.moboxmc.MoBoxGame.RPGMonster.Config.AbilityDefinition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 一次技能执行的上下文。
 */
public final class AbilityContext {
    private final MonsterInfo monster;
    private final LivingEntity caster;
    private final LivingEntity eventTarget;
    private final AbilityDefinition definition;
    private final Map<String,Object> parameters;
    private final RPGMonsterApi api;
    private final MonsterSpawnGateway spawnGateway;
    private List<LivingEntity> targets = Collections.emptyList();

    AbilityContext(MonsterInfo monster,LivingEntity caster,LivingEntity eventTarget,
                   AbilityDefinition definition,RPGMonsterApi api,MonsterSpawnGateway spawnGateway) {
        this.monster = monster;
        this.caster = caster;
        this.eventTarget = eventTarget;
        this.definition = definition;
        this.parameters = definition == null ? Collections.<String,Object>emptyMap()
                : definition.getParameters();
        this.api = api;
        this.spawnGateway = spawnGateway;
    }

    void setTargets(List<LivingEntity> selectedTargets) {
        if (selectedTargets == null || selectedTargets.isEmpty()) {
            this.targets = Collections.emptyList();
            return;
        }
        this.targets = Collections.unmodifiableList(new ArrayList<LivingEntity>(selectedTargets));
    }

    public MonsterInfo getMonster() {
        return monster;
    }

    public LivingEntity getCaster() {
        return caster;
    }

    public LivingEntity getEventTarget() {
        return eventTarget;
    }

    public AbilityDefinition getDefinition() {
        return definition;
    }

    public Map<String,Object> getParameters() {
        return parameters;
    }

    public List<LivingEntity> getTargets() {
        return targets;
    }

    public LivingEntity getTarget() {
        if (!targets.isEmpty()) {
            return targets.get(0);
        }
        return eventTarget;
    }

    public RPGMonsterApi getApi() {
        return api;
    }

    public boolean summonMonster(String mobId,Location location,String faction,int level,UUID summonerId) {
        return spawnGateway != null && spawnGateway.summonMonster(mobId,location,faction,level,summonerId);
    }

    public String getParamString(String key,String defaultValue) {
        Object value = parameters.get(key);
        return value == null ? defaultValue : String.valueOf(value);
    }

    public double getParamDouble(String key,double defaultValue) {
        Object value = parameters.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public int getParamInt(String key,int defaultValue) {
        Object value = parameters.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public boolean getParamBoolean(String key,boolean defaultValue) {
        Object value = parameters.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return ((Boolean) value).booleanValue();
        }
        String text = String.valueOf(value).trim().toLowerCase(java.util.Locale.ROOT);
        if ("true".equals(text)) {
            return true;
        }
        if ("false".equals(text)) {
            return false;
        }
        return defaultValue;
    }
}