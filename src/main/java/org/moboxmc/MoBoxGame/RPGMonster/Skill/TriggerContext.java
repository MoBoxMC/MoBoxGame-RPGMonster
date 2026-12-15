package org.moboxmc.MoBoxGame.RPGMonster.Skill;

import org.bukkit.entity.LivingEntity;
import org.moboxmc.MoBoxGame.RPGMonster.API.MonsterInfo;

/**
 * 触发器判断所需的只读上下文。
 */
public final class TriggerContext {
    private final MonsterInfo monster;
    private final LivingEntity caster;
    private final LivingEntity target;
    private final String event;
    private final double healthPercent;
    private final long nowMillis;

    public TriggerContext(MonsterInfo monster,LivingEntity caster,LivingEntity target,String event,
                          double healthPercent,long nowMillis) {
        this.monster = monster;
        this.caster = caster;
        this.target = target;
        this.event = event;
        this.healthPercent = healthPercent;
        this.nowMillis = nowMillis;
    }

    public MonsterInfo getMonster() {
        return monster;
    }

    public LivingEntity getCaster() {
        return caster;
    }

    public LivingEntity getTarget() {
        return target;
    }

    public String getEvent() {
        return event;
    }

    public double getHealthPercent() {
        return healthPercent;
    }

    public long getNowMillis() {
        return nowMillis;
    }
}