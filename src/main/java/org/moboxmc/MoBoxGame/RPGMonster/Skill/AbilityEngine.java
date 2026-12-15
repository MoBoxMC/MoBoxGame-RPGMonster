package org.moboxmc.MoBoxGame.RPGMonster.Skill;

import org.bukkit.entity.LivingEntity;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.RPGMonster.API.MonsterInfo;
import org.moboxmc.MoBoxGame.RPGMonster.API.RPGMonsterApi;
import org.moboxmc.MoBoxGame.RPGMonster.Config.AbilityDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.Config.MobDefinition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 技能调度引擎：统一处理触发器、冷却、概率、目标选择与友军过滤。
 */
public final class AbilityEngine {
    private final AbilityRegistry registry;
    private final LibLogger logger;
    private final ConcurrentMap<UUID,Map<String,Long>> cooldowns =
            new ConcurrentHashMap<UUID,Map<String,Long>>();
    private final ConcurrentMap<UUID,Map<String,Long>> nextTimer =
            new ConcurrentHashMap<UUID,Map<String,Long>>();
    private final ConcurrentMap<UUID,Set<String>> onceFired =
            new ConcurrentHashMap<UUID,Set<String>>();
    private final Set<String> missingWarnings =
            Collections.newSetFromMap(new ConcurrentHashMap<String,Boolean>());
    private volatile RPGMonsterApi api;
    private volatile MonsterSpawnGateway spawnGateway;

    public AbilityEngine(AbilityRegistry registry,LibLogger logger) {
        this.registry = registry;
        this.logger = logger;
    }

    public void setRuntime(RPGMonsterApi api,MonsterSpawnGateway spawnGateway) {
        this.api = api;
        this.spawnGateway = spawnGateway;
    }

    public AbilityRegistry getRegistry() {
        return registry;
    }

    public void fire(UUID entityId,LivingEntity caster,MonsterInfo monster,MobDefinition definition,
                     String event,LivingEntity eventTarget) {
        if (entityId == null || caster == null || monster == null || definition == null || event == null) {
            return;
        }
        if (!"death".equals(event) && (caster.isDead() || !caster.isValid())) {
            return;
        }
        long now = System.currentTimeMillis();
        double healthPercent = monster.getMaxHealth() <= 0.0D ? 0.0D
                : Math.max(0.0D,Math.min(100.0D,monster.getHealth() / monster.getMaxHealth() * 100.0D));
        List<AbilityDefinition> abilities = definition.getAbilities();
        for (int i = 0; i < abilities.size(); i++) {
            AbilityDefinition abilityDefinition = abilities.get(i);
            if ("timer".equals(event) && !timerReady(entityId,abilityDefinition,now)) {
                continue;
            }
            Trigger trigger = registry.getTrigger(abilityDefinition.getTrigger());
            if (trigger == null) {
                warnMissing("trigger:" + abilityDefinition.getTrigger(),
                        "怪物 " + definition.getId() + " 使用了未注册的触发器：" + abilityDefinition.getTrigger());
                continue;
            }
            TriggerContext triggerContext = new TriggerContext(monster,caster,eventTarget,event,healthPercent,now);
            if (!trigger.shouldTrigger(triggerContext)) {
                continue;
            }
            if ("health-phase".equals(event)
                    && (healthPercent < abilityDefinition.getHealthPercentMin()
                    || healthPercent > abilityDefinition.getHealthPercentMax())) {
                continue;
            }
            MonsterAbility ability = registry.getAbility(abilityDefinition.getType());
            if (ability == null) {
                warnMissing("ability:" + abilityDefinition.getType(),
                        "怪物 " + definition.getId() + " 使用了未注册的技能：" + abilityDefinition.getType());
                continue;
            }
            String abilityKey = abilityDefinition.getId();
            if (abilityDefinition.isOnce() && hasFiredOnce(entityId,abilityKey)) {
                continue;
            }
            if (isCoolingDown(entityId,abilityKey,now)) {
                continue;
            }
            double chance = abilityDefinition.getChance();
            if (chance <= 0.0D || (chance < 1.0D && ThreadLocalRandom.current().nextDouble() >= chance)) {
                if (abilityDefinition.isOnce() && "health-phase".equals(event)) {
                    markOnce(entityId,abilityKey);
                }
                continue;
            }
            if (abilityDefinition.isOnce()) {
                markOnce(entityId,abilityKey);
            }
            TargetSelector selector = registry.getTargetSelector(abilityDefinition.getTarget());
            if (selector == null) {
                warnMissing("selector:" + abilityDefinition.getTarget(),
                        "怪物 " + definition.getId() + " 使用了未注册的目标选择器："
                                + abilityDefinition.getTarget());
                continue;
            }
            double range = abilityDefinition.getRange() > 0.0D ? abilityDefinition.getRange()
                    : Math.max(4.0D,monster.getFollowRange());
            AbilityContext context = new AbilityContext(monster,caster,eventTarget,abilityDefinition,
                    api,spawnGateway);
            List<LivingEntity> selected = selector.select(context,range);
            List<LivingEntity> filtered = filterTargets(context,selected);
            if (filtered.isEmpty()) {
                continue;
            }
            context.setTargets(filtered);
            boolean executed;
            try {
                executed = ability.execute(context);
            } catch (Throwable throwable) {
                logger.error("执行技能失败：" + definition.getId() + "/" + abilityDefinition.getId(),throwable);
                continue;
            }
            if (executed) {
                setCooldown(entityId,abilityKey,now + (long) (abilityDefinition.getCooldownSeconds() * 1000.0D));
            }
        }
    }

    private List<LivingEntity> filterTargets(AbilityContext context,List<LivingEntity> selected) {
        if (selected == null || selected.isEmpty()) {
            return Collections.emptyList();
        }
        LinkedHashSet<LivingEntity> unique = new LinkedHashSet<LivingEntity>();
        for (int i = 0; i < selected.size(); i++) {
            LivingEntity candidate = selected.get(i);
            boolean selfOnDeath = "death".equals(context.getDefinition().getTrigger())
                    && "self".equals(context.getDefinition().getTarget())
                    && candidate.getUniqueId().equals(context.getCaster().getUniqueId());
            if (!AbilitySupport.isTargetable(candidate) && !selfOnDeath) {
                continue;
            }
            if (AbilitySupport.isProtectedAlly(context,candidate)) {
                continue;
            }
            unique.add(candidate);
        }
        return new ArrayList<LivingEntity>(unique);
    }

    private boolean timerReady(UUID entityId,AbilityDefinition definition,long now) {
        Map<String,Long> timers = nextTimer.get(entityId);
        if (timers == null) {
            Map<String,Long> created = new ConcurrentHashMap<String,Long>();
            Map<String,Long> previous = nextTimer.putIfAbsent(entityId,created);
            timers = previous == null ? created : previous;
        }
        Long scheduled = timers.get(definition.getId());
        if (scheduled != null && now < scheduled.longValue()) {
            return false;
        }
        long delay = (long) (Math.max(0.1D,definition.getIntervalSeconds()) * 1000.0D);
        timers.put(definition.getId(),Long.valueOf(now + delay));
        return true;
    }

    private boolean isCoolingDown(UUID entityId,String abilityKey,long now) {
        Map<String,Long> map = cooldowns.get(entityId);
        if (map == null) {
            return false;
        }
        Long until = map.get(abilityKey);
        return until != null && now < until.longValue();
    }

    private void setCooldown(UUID entityId,String abilityKey,long until) {
        Map<String,Long> map = cooldowns.get(entityId);
        if (map == null) {
            Map<String,Long> created = new ConcurrentHashMap<String,Long>();
            Map<String,Long> previous = cooldowns.putIfAbsent(entityId,created);
            map = previous == null ? created : previous;
        }
        map.put(abilityKey,Long.valueOf(until));
    }

    private Set<String> firedSet(UUID entityId) {
        Set<String> set = onceFired.get(entityId);
        if (set == null) {
            Set<String> created = Collections.newSetFromMap(new ConcurrentHashMap<String,Boolean>());
            Set<String> previous = onceFired.putIfAbsent(entityId,created);
            set = previous == null ? created : previous;
        }
        return set;
    }

    private boolean hasFiredOnce(UUID entityId,String abilityKey) {
        Set<String> set = onceFired.get(entityId);
        return set != null && set.contains(abilityKey);
    }

    private void markOnce(UUID entityId,String abilityKey) {
        firedSet(entityId).add(abilityKey);
    }

    private void warnMissing(String key,String message) {
        if (missingWarnings.add(key)) {
            logger.warn(message);
        }
    }

    public void clear(UUID entityId) {
        if (entityId == null) {
            return;
        }
        cooldowns.remove(entityId);
        nextTimer.remove(entityId);
        onceFired.remove(entityId);
    }

    public void clearAll() {
        cooldowns.clear();
        nextTimer.clear();
        onceFired.clear();
    }
}