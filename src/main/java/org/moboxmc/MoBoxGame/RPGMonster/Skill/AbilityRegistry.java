package org.moboxmc.MoBoxGame.RPGMonster.Skill;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.regex.Pattern;

/**
 * 技能、触发器与目标选择器注册表。
 */
public final class AbilityRegistry {
    private static final Pattern TYPE_PATTERN = Pattern.compile("[a-z0-9][a-z0-9-]{0,63}");

    private final ConcurrentMap<String,MonsterAbility> abilities =
            new ConcurrentHashMap<String,MonsterAbility>();
    private final ConcurrentMap<String,Trigger> triggers = new ConcurrentHashMap<String,Trigger>();
    private final ConcurrentMap<String,TargetSelector> selectors =
            new ConcurrentHashMap<String,TargetSelector>();

    public AbilityRegistry() {
        registerTrigger(new EventTrigger("spawn","spawn"));
        registerTrigger(new EventTrigger("timer","timer"));
        registerTrigger(new EventTrigger("health-phase","health-phase"));
        registerTrigger(new EventTrigger("hit","hit"));
        registerTrigger(new EventTrigger("kill","kill"));
        registerTrigger(new EventTrigger("death","death"));
        BuiltInTargetSelectors.register(this);
        BuiltInAbilities.register(this);
    }

    void registerAbility(MonsterAbility ability) {
        if (ability == null) {
            throw new IllegalArgumentException("技能实现不能为空");
        }
        registerAbility(ability.getType(),ability);
    }

    public void registerAbility(String type,MonsterAbility ability) {
        String key = normalize(type,"技能类型");
        if (ability == null) {
            throw new IllegalArgumentException("技能实现不能为空");
        }
        abilities.put(key,ability);
    }

    public boolean unregisterAbility(String type) {
        return abilities.remove(normalize(type,"技能类型")) != null;
    }

    void registerTrigger(Trigger trigger) {
        if (trigger == null) {
            throw new IllegalArgumentException("触发器实现不能为空");
        }
        registerTrigger(trigger.getType(),trigger);
    }
    public void registerTrigger(String type,Trigger trigger) {
        String key = normalize(type,"触发器类型");
        if (trigger == null) {
            throw new IllegalArgumentException("触发器实现不能为空");
        }
        triggers.put(key,trigger);
    }

    public boolean unregisterTrigger(String type) {
        return triggers.remove(normalize(type,"触发器类型")) != null;
    }

    void registerTargetSelector(TargetSelector selector) {
        if (selector == null) {
            throw new IllegalArgumentException("目标选择器实现不能为空");
        }
        registerTargetSelector(selector.getType(),selector);
    }
    public void registerTargetSelector(String type,TargetSelector selector) {
        String key = normalize(type,"目标选择器类型");
        if (selector == null) {
            throw new IllegalArgumentException("目标选择器实现不能为空");
        }
        selectors.put(key,selector);
    }

    public boolean unregisterTargetSelector(String type) {
        return selectors.remove(normalize(type,"目标选择器类型")) != null;
    }

    public MonsterAbility getAbility(String type) {
        return type == null ? null : abilities.get(normalizeOrNull(type));
    }

    public Trigger getTrigger(String type) {
        return type == null ? null : triggers.get(normalizeOrNull(type));
    }

    public TargetSelector getTargetSelector(String type) {
        return type == null ? null : selectors.get(normalizeOrNull(type));
    }

    public Set<String> getAbilityTypes() {
        return Collections.unmodifiableSet(new LinkedHashSet<String>(abilities.keySet()));
    }

    public Set<String> getTriggerTypes() {
        return Collections.unmodifiableSet(new LinkedHashSet<String>(triggers.keySet()));
    }

    public Set<String> getTargetSelectorTypes() {
        return Collections.unmodifiableSet(new LinkedHashSet<String>(selectors.keySet()));
    }

    private static String normalize(String value,String label) {
        String normalized = normalizeOrNull(value);
        if (normalized == null || !TYPE_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(label + " 无效：" + value);
        }
        return normalized;
    }

    private static String normalizeOrNull(String value) {
        if (value == null) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT).replace('_','-');
    }
}