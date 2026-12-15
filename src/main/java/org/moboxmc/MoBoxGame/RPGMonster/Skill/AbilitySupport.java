package org.moboxmc.MoBoxGame.RPGMonster.Skill;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.Plugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Vector;
import org.moboxmc.MoBoxGame.RPGMonster.API.MonsterInfo;
import org.moboxmc.MoBoxGame.RPGMonster.API.RPGMonsterApi;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * 技能公共工具：目标过滤、友军保护、伤害标记与速度操作。
 */
public final class AbilitySupport {
    private static final String ABILITY_PROJECTILE_KEY = "rpgmonster-ability-projectile";
    private static final ThreadLocal<Integer> INTERNAL_DAMAGE_DEPTH = new ThreadLocal<Integer>();

    private AbilitySupport() {
    }

    public static boolean isTargetable(LivingEntity entity) {
        if (entity == null || entity.isDead() || !entity.isValid()) {
            return false;
        }
        if (entity instanceof Player) {
            GameMode mode = ((Player) entity).getGameMode();
            return mode != GameMode.SPECTATOR && mode != GameMode.CREATIVE;
        }
        return true;
    }

    public static List<LivingEntity> nearbyLiving(Location center,double range) {
        if (center == null || center.getWorld() == null) {
            return Collections.emptyList();
        }
        double safeRange = Math.max(1.0D,range);
        Collection<Entity> nearby = center.getWorld().getNearbyEntities(center,safeRange,safeRange,safeRange);
        List<LivingEntity> result = new ArrayList<LivingEntity>();
        for (Entity entity : nearby) {
            if (entity instanceof LivingEntity && isTargetable((LivingEntity) entity)) {
                result.add((LivingEntity) entity);
            }
        }
        return result;
    }

    public static List<LivingEntity> nearbyPlayers(Location center,double range) {
        if (center == null || center.getWorld() == null) {
            return Collections.emptyList();
        }
        double safeRange = Math.max(1.0D,range);
        Collection<Entity> nearby = center.getWorld().getNearbyEntities(center,safeRange,safeRange,safeRange);
        final Location origin = center;
        List<LivingEntity> result = new ArrayList<LivingEntity>();
        for (Entity entity : nearby) {
            if (entity instanceof Player && isTargetable((Player) entity)) {
                result.add((LivingEntity) entity);
            }
        }
        Collections.sort(result,new Comparator<LivingEntity>() {
            @Override
            public int compare(LivingEntity left,LivingEntity right) {
                return Double.compare(left.getLocation().distanceSquared(origin),
                        right.getLocation().distanceSquared(origin));
            }
        });
        return result;
    }

    public static Player findNearestPlayer(Location center,double range,UUID ignoredPlayerId) {
        List<LivingEntity> players = nearbyPlayers(center,range);
        for (int i = 0; i < players.size(); i++) {
            LivingEntity candidate = players.get(i);
            if (!(candidate instanceof Player)) {
                continue;
            }
            if (ignoredPlayerId != null && ignoredPlayerId.equals(candidate.getUniqueId())) {
                continue;
            }
            return (Player) candidate;
        }
        return null;
    }

    public static boolean isProtectedAlly(AbilityContext context,LivingEntity candidate) {
        if (context == null || context.getCaster() == null || candidate == null) {
            return false;
        }
        if (candidate.getUniqueId().equals(context.getCaster().getUniqueId())) {
            return false;
        }
        MonsterInfo casterInfo = context.getMonster();
        if (casterInfo == null) {
            return false;
        }
        if (casterInfo.getSummonerId() != null
                && casterInfo.getSummonerId().equals(candidate.getUniqueId())) {
            return true;
        }
        RPGMonsterApi api = context.getApi();
        if (api != null) {
            MonsterInfo other = api.getMonster(candidate);
            if (other != null && casterInfo.getFaction() != null
                    && casterInfo.getFaction().equalsIgnoreCase(other.getFaction())
                    && !casterInfo.isFriendlyFire()) {
                return true;
            }
        }
        if (context.getCaster() instanceof Player && candidate instanceof Player) {
            Player caster = (Player) context.getCaster();
            Player other = (Player) candidate;
            Scoreboard scoreboard = caster.getScoreboard();
            if (scoreboard != null && scoreboard == other.getScoreboard()) {
                Team casterTeam = scoreboard.getEntryTeam(caster.getName());
                Team otherTeam = scoreboard.getEntryTeam(other.getName());
                return casterTeam != null && otherTeam != null
                        && casterTeam.getName().equals(otherTeam.getName());
            }
        }
        return false;
    }

    public static boolean applyDamage(LivingEntity target,double amount,Entity source) {
        if (target == null || target.isDead() || !target.isValid() || amount <= 0.0D) {
            return false;
        }
        Integer current = INTERNAL_DAMAGE_DEPTH.get();
        int depth = current == null ? 0 : current.intValue();
        INTERNAL_DAMAGE_DEPTH.set(Integer.valueOf(depth + 1));
        try {
            target.setNoDamageTicks(0);
            target.damage(amount,source);
            return true;
        } finally {
            if (depth == 0) {
                INTERNAL_DAMAGE_DEPTH.remove();
            } else {
                INTERNAL_DAMAGE_DEPTH.set(Integer.valueOf(depth));
            }
        }
    }

    public static boolean isInternalDamage() {
        Integer current = INTERNAL_DAMAGE_DEPTH.get();
        return current != null && current.intValue() > 0;
    }

    public static boolean setKnockback(LivingEntity caster,LivingEntity target,double strength,double vertical) {
        if (caster == null || target == null || strength <= 0.0D) {
            return false;
        }
        Vector direction = target.getLocation().toVector().subtract(caster.getLocation().toVector());
        direction.setY(0.0D);
        if (direction.lengthSquared() < 0.0001D) {
            return false;
        }
        direction.normalize().multiply(strength);
        direction.setY(vertical);
        target.setVelocity(direction);
        return true;
    }

    public static boolean setPull(LivingEntity caster,LivingEntity target,double strength,double vertical) {
        if (caster == null || target == null || strength <= 0.0D) {
            return false;
        }
        Vector direction = caster.getLocation().toVector().subtract(target.getLocation().toVector());
        direction.setY(0.0D);
        if (direction.lengthSquared() < 0.0001D) {
            return false;
        }
        direction.normalize().multiply(strength);
        direction.setY(vertical);
        target.setVelocity(direction);
        return true;
    }

    public static void markAbilityProjectile(Entity entity) {
        if (entity == null) {
            return;
        }
        Plugin plugin = Bukkit.getPluginManager().getPlugin("MoBoxGame-RPGMonster");
        if (plugin != null) {
            entity.setMetadata(ABILITY_PROJECTILE_KEY,new FixedMetadataValue(plugin,Boolean.TRUE));
        }
    }

    public static boolean isAbilityProjectile(Entity entity) {
        return entity != null && entity.hasMetadata(ABILITY_PROJECTILE_KEY);
    }

    public static double distanceSquared(LivingEntity left,LivingEntity right) {
        if (left == null || right == null || left.getWorld() != right.getWorld()) {
            return Double.MAX_VALUE;
        }
        return left.getLocation().distanceSquared(right.getLocation());
    }
}