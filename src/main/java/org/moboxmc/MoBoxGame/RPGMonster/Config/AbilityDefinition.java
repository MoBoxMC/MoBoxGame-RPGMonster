package org.moboxmc.MoBoxGame.RPGMonster.Config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 怪物技能定义。
 */
public final class AbilityDefinition {
    private final String id;
    private final String type;
    private final String trigger;
    private final double cooldownSeconds;
    private final double chance;
    private final double range;
    private final String target;
    private final double intervalSeconds;
    private final double healthPercentMin;
    private final double healthPercentMax;
    private final boolean once;
    private final Map<String,Object> parameters;

    public AbilityDefinition(String id,String type,String trigger,double cooldownSeconds,double chance,
                             double range,String target,double intervalSeconds,double healthPercentMin,
                             double healthPercentMax,boolean once,Map<String,Object> parameters) {
        this.id = id;
        this.type = type;
        this.trigger = trigger;
        this.cooldownSeconds = cooldownSeconds;
        this.chance = chance;
        this.range = range;
        this.target = target;
        this.intervalSeconds = intervalSeconds;
        this.healthPercentMin = healthPercentMin;
        this.healthPercentMax = healthPercentMax;
        this.once = once;
        this.parameters = Collections.unmodifiableMap(
                new LinkedHashMap<String,Object>(parameters == null
                        ? Collections.<String,Object>emptyMap() : parameters));
    }

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getTrigger() {
        return trigger;
    }

    public double getCooldownSeconds() {
        return cooldownSeconds;
    }

    public double getChance() {
        return chance;
    }

    public double getRange() {
        return range;
    }

    public String getTarget() {
        return target;
    }

    public double getIntervalSeconds() {
        return intervalSeconds;
    }

    public double getHealthPercentMin() {
        return healthPercentMin;
    }

    public double getHealthPercentMax() {
        return healthPercentMax;
    }

    public boolean isOnce() {
        return once;
    }

    public Map<String,Object> getParameters() {
        return parameters;
    }
}