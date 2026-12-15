package org.moboxmc.MoBoxGame.RPGMonster.Skill;

import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 内置目标选择器。
 */
final class BuiltInTargetSelectors {
    private BuiltInTargetSelectors() {
    }

    static void register(AbilityRegistry registry) {
        registry.registerTargetSelector(new NearestPlayerSelector());
        registry.registerTargetSelector(new RandomPlayerSelector());
        registry.registerTargetSelector(new AllPlayersSelector());
        registry.registerTargetSelector(new NearestEntitySelector());
        registry.registerTargetSelector(new AllEntitiesSelector());
        registry.registerTargetSelector(new SelfSelector());
    }

    private static boolean inRange(LivingEntity caster,LivingEntity target,double range) {
        return caster != null && target != null && target.isValid() && !target.isDead()
                && caster.getWorld() == target.getWorld()
                && caster.getLocation().distanceSquared(target.getLocation()) <= range * range;
    }

    private static boolean acceptable(AbilityContext context,LivingEntity target,double range) {
        return !target.getUniqueId().equals(context.getCaster().getUniqueId())
                && inRange(context.getCaster(),target,range)
                && AbilitySupport.isTargetable(target)
                && !AbilitySupport.isProtectedAlly(context,target);
    }

    private static List<LivingEntity> sortByDistance(final Location origin,List<LivingEntity> targets) {
        Collections.sort(targets,new Comparator<LivingEntity>() {
            @Override
            public int compare(LivingEntity left,LivingEntity right) {
                return Double.compare(left.getLocation().distanceSquared(origin),
                        right.getLocation().distanceSquared(origin));
            }
        });
        return targets;
    }

    private static List<LivingEntity> collectPlayers(AbilityContext context,double range) {
        List<LivingEntity> players = AbilitySupport.nearbyPlayers(context.getCaster().getLocation(),range);
        List<LivingEntity> result = new ArrayList<LivingEntity>();
        for (int i = 0; i < players.size(); i++) {
            LivingEntity candidate = players.get(i);
            if (acceptable(context,candidate,range)) {
                result.add(candidate);
            }
        }
        return sortByDistance(context.getCaster().getLocation(),result);
    }

    private static List<LivingEntity> collectEntities(AbilityContext context,double range) {
        List<LivingEntity> nearby = AbilitySupport.nearbyLiving(context.getCaster().getLocation(),range);
        List<LivingEntity> result = new ArrayList<LivingEntity>();
        for (int i = 0; i < nearby.size(); i++) {
            LivingEntity candidate = nearby.get(i);
            if (acceptable(context,candidate,range)) {
                result.add(candidate);
            }
        }
        return sortByDistance(context.getCaster().getLocation(),result);
    }

    private static final class NearestPlayerSelector implements TargetSelector {
        @Override
        public String getType() {
            return "nearest-player";
        }

        @Override
        public List<LivingEntity> select(AbilityContext context,double range) {
            if (context == null || context.getCaster() == null) {
                return Collections.emptyList();
            }
            LivingEntity eventTarget = context.getEventTarget();
            if (eventTarget instanceof Player && acceptable(context,eventTarget,range)) {
                return Collections.singletonList(eventTarget);
            }
            List<LivingEntity> players = collectPlayers(context,range);
            return players.isEmpty() ? Collections.<LivingEntity>emptyList()
                    : Collections.singletonList(players.get(0));
        }
    }

    private static final class RandomPlayerSelector implements TargetSelector {
        @Override
        public String getType() {
            return "random-player";
        }

        @Override
        public List<LivingEntity> select(AbilityContext context,double range) {
            if (context == null || context.getCaster() == null) {
                return Collections.emptyList();
            }
            List<LivingEntity> players = collectPlayers(context,range);
            if (players.isEmpty()) {
                return Collections.emptyList();
            }
            int index = ThreadLocalRandom.current().nextInt(players.size());
            return Collections.singletonList(players.get(index));
        }
    }

    private static final class AllPlayersSelector implements TargetSelector {
        @Override
        public String getType() {
            return "all-players";
        }

        @Override
        public List<LivingEntity> select(AbilityContext context,double range) {
            if (context == null || context.getCaster() == null) {
                return Collections.emptyList();
            }
            return collectPlayers(context,range);
        }
    }

    private static final class NearestEntitySelector implements TargetSelector {
        @Override
        public String getType() {
            return "nearest-entity";
        }

        @Override
        public List<LivingEntity> select(AbilityContext context,double range) {
            if (context == null || context.getCaster() == null) {
                return Collections.emptyList();
            }
            LivingEntity eventTarget = context.getEventTarget();
            if (eventTarget != null && acceptable(context,eventTarget,range)) {
                return Collections.singletonList(eventTarget);
            }
            List<LivingEntity> entities = collectEntities(context,range);
            return entities.isEmpty() ? Collections.<LivingEntity>emptyList()
                    : Collections.singletonList(entities.get(0));
        }
    }

    private static final class AllEntitiesSelector implements TargetSelector {
        @Override
        public String getType() {
            return "all-entities";
        }

        @Override
        public List<LivingEntity> select(AbilityContext context,double range) {
            if (context == null || context.getCaster() == null) {
                return Collections.emptyList();
            }
            return collectEntities(context,range);
        }
    }

    private static final class SelfSelector implements TargetSelector {
        @Override
        public String getType() {
            return "self";
        }

        @Override
        public List<LivingEntity> select(AbilityContext context,double range) {
            if (context == null || context.getCaster() == null) {
                return Collections.emptyList();
            }
            return Collections.singletonList(context.getCaster());
        }
    }
}