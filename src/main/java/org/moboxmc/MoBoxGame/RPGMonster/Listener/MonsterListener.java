package org.moboxmc.MoBoxGame.RPGMonster.Listener;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.projectiles.ProjectileSource;
import org.moboxmc.MoBoxGame.RPGMonster.Monster.MonsterInstance;
import org.moboxmc.MoBoxGame.RPGMonster.Monster.MonsterManager;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.AbilitySupport;

/**
 * Spigot 事件监听：伤害归属、友军保护、击杀/死亡触发与区块恢复。
 */
public final class MonsterListener implements Listener {
    private final MonsterManager monsterManager;

    public MonsterListener(MonsterManager monsterManager) {
        this.monsterManager = monsterManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST,ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        Entity victimRaw = event.getEntity();
        if (!(victimRaw instanceof LivingEntity)) {
            return;
        }
        LivingEntity victim = (LivingEntity) victimRaw;
        Entity damager = event.getDamager();
        MonsterInstance attacker = resolveAttacker(damager);
        if (attacker == null) {
            monsterManager.clearMonsterAttacker(victim);
            if (monsterManager.getInstance(victim) != null) {
                monsterManager.onMonsterDamaged(monsterManager.getInstance(victim),
                        resolveAttackerEntity(damager),event.getFinalDamage());
            }
            return;
        }
        if (monsterManager.shouldCancelFriendlyFire(attacker,victim)) {
            event.setCancelled(true);
            return;
        }
        long now = System.currentTimeMillis();
        if (!attacker.getUniqueId().equals(victim.getUniqueId())) {
            monsterManager.recordMonsterDamage(victim,attacker,now);
        }
        boolean skipHitTrigger = AbilitySupport.isInternalDamage()
                || AbilitySupport.isAbilityProjectile(damager);
        monsterManager.onMonsterAttack(attacker,victim,skipHitTrigger);
        MonsterInstance victimInstance = monsterManager.getInstance(victim);
        if (victimInstance != null && !victimInstance.getUniqueId().equals(attacker.getUniqueId())) {
            monsterManager.onMonsterDamaged(victimInstance,resolveAttackerEntity(damager),
                    event.getFinalDamage());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR,ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity victim = event.getEntity();
        long now = System.currentTimeMillis();
        MonsterInstance killerMonster = monsterManager.consumeMonsterAttacker(victim,now);
        Entity causalKiller = event.getDamageSource() == null
                ? null : event.getDamageSource().getCausingEntity();
        if (causalKiller == null) {
            causalKiller = victim.getKiller();
        }
        boolean customVictim = monsterManager.getInstance(victim) != null;
        if (customVictim) {
            monsterManager.handleMonsterDeath(victim,event,causalKiller);
        }
        if (killerMonster != null && (!customVictim
                || !killerMonster.getUniqueId().equals(victim.getUniqueId()))) {
            monsterManager.onMonsterKill(killerMonster,victim);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR,ignoreCancelled = true)
    public void onChunkUnload(ChunkUnloadEvent event) {
        Entity[] entities = event.getChunk().getEntities();
        for (int i = 0; i < entities.length; i++) {
            Entity entity = entities[i];
            if (entity instanceof LivingEntity && monsterManager.isCustomMonster(entity)) {
                monsterManager.unloadInstance(entity.getUniqueId());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        Entity[] entities = event.getChunk().getEntities();
        for (int i = 0; i < entities.length; i++) {
            Entity entity = entities[i];
            if (entity instanceof LivingEntity) {
                monsterManager.restoreEntity((LivingEntity) entity);
            }
        }
    }

    private MonsterInstance resolveAttacker(Entity damager) {
        if (damager == null) {
            return null;
        }
        MonsterInstance direct = monsterManager.getInstance(damager);
        if (direct != null) {
            return direct;
        }
        Entity source = resolveAttackerEntity(damager);
        return source == null ? null : monsterManager.getInstance(source);
    }

    private Entity resolveAttackerEntity(Entity damager) {
        if (damager instanceof Projectile) {
            ProjectileSource shooter = ((Projectile) damager).getShooter();
            if (shooter instanceof Entity) {
                return (Entity) shooter;
            }
        }
        return damager;
    }
}