package org.moboxmc.MoBoxGame.RPGMonster.Skill;

import org.bukkit.entity.LivingEntity;

import java.util.List;

/**
 * 技能目标选择扩展接口。
 */
public interface TargetSelector {
    String getType();

    List<LivingEntity> select(AbilityContext context,double range);
}