package org.moboxmc.MoBoxGame.RPGMonster.Skill;

/**
 * 技能触发扩展接口。
 */
public interface Trigger {
    String getType();

    boolean shouldTrigger(TriggerContext context);
}