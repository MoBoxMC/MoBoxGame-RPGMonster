package org.moboxmc.MoBoxGame.RPGMonster.Skill;

/**
 * 怪物技能扩展接口。
 *
 * 技能实例应保持无状态；每次执行所需的冷却、目标与参数由 AbilityContext 提供。
 */
public interface MonsterAbility {
    String getType();

    boolean execute(AbilityContext context);
}