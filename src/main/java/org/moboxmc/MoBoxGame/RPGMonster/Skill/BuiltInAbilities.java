package org.moboxmc.MoBoxGame.RPGMonster.Skill;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.UUID;

/**
 * 第一版内置技能集合。
 */
final class BuiltInAbilities {
    private BuiltInAbilities() {
    }

    static void register(AbilityRegistry registry) {
        registry.registerAbility(new MeleeAbility());
        registry.registerAbility(new RangedAbility());
        registry.registerAbility(new FireAbility());
        registry.registerAbility(new LightningAbility());
        registry.registerAbility(new AreaDamageAbility());
        registry.registerAbility(new KnockbackAbility());
        registry.registerAbility(new PullAbility());
        registry.registerAbility(new DashAbility());
        registry.registerAbility(new SummonAbility());
        registry.registerAbility(new HealAbility());
        registry.registerAbility(new ShieldAbility());
    }

    private static double defaultDamage(AbilityContext context,double factor) {
        return Math.max(0.0D,context.getMonster().getAttackDamage() * factor);
    }

    private static final class MeleeAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "melee";
        }

        @Override
        public boolean execute(AbilityContext context) {
            LivingEntity caster = context.getCaster();
            double damage = context.getParamDouble("damage",defaultDamage(context,1.0D));
            double knockback = context.getParamDouble("knockback",0.4D);
            boolean hit = false;
            List<LivingEntity> targets = context.getTargets();
            for (int i = 0; i < targets.size(); i++) {
                LivingEntity target = targets.get(i);
                hit |= AbilitySupport.applyDamage(target,damage,caster);
                if (knockback > 0.0D) {
                    AbilitySupport.setKnockback(caster,target,knockback,0.15D);
                }
            }
            if (hit) {
                caster.swingMainHand();
            }
            return hit;
        }
    }

    private static final class RangedAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "ranged";
        }

        @Override
        public boolean execute(AbilityContext context) {
            LivingEntity caster = context.getCaster();
            World world = caster.getWorld();
            double speed = Math.max(0.1D,context.getParamDouble("speed",1.8D));
            float spread = (float) Math.max(0.0D,context.getParamDouble("spread",0.0D));
            double damage = Math.max(0.0D,context.getParamDouble("damage",defaultDamage(context,1.0D)));
            int knockback = Math.max(0,context.getParamInt("knockback",0));
            boolean fired = false;
            List<LivingEntity> targets = context.getTargets();
            for (int i = 0; i < targets.size(); i++) {
                LivingEntity target = targets.get(i);
                Location eye = caster.getEyeLocation();
                Vector direction = target.getLocation().clone()
                        .add(0.0D,target.getHeight() * 0.5D,0.0D).toVector().subtract(eye.toVector());
                if (direction.lengthSquared() < 0.0001D) {
                    continue;
                }
                direction.normalize();
                Arrow arrow = world.spawnArrow(eye,direction,(float) speed,spread,Arrow.class);
                arrow.setShooter((ProjectileSource) caster);
                arrow.setDamage(damage);
                arrow.setKnockbackStrength(knockback);
                arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
                AbilitySupport.markAbilityProjectile(arrow);
                world.playSound(eye,Sound.ENTITY_ARROW_SHOOT,1.0F,1.0F);
                fired = true;
            }
            return fired;
        }
    }

    private static final class FireAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "fire";
        }

        @Override
        public boolean execute(AbilityContext context) {
            LivingEntity caster = context.getCaster();
            double damage = Math.max(0.0D,context.getParamDouble("damage",defaultDamage(context,0.8D)));
            int fireTicks = Math.max(0,context.getParamInt("fire-ticks",80));
            boolean hit = false;
            List<LivingEntity> targets = context.getTargets();
            for (int i = 0; i < targets.size(); i++) {
                LivingEntity target = targets.get(i);
                if (fireTicks > 0) {
                    target.setFireTicks(Math.max(target.getFireTicks(),fireTicks));
                }
                hit |= AbilitySupport.applyDamage(target,damage,caster);
                World world = target.getWorld();
                world.spawnParticle(Particle.FLAME,target.getLocation().add(0.0D,1.0D,0.0D),
                        16,0.35D,0.45D,0.35D,0.02D);
                world.spawnParticle(Particle.LARGE_SMOKE,target.getLocation().add(0.0D,1.0D,0.0D),
                        6,0.25D,0.35D,0.25D,0.01D);
                world.playSound(target.getLocation(),Sound.ENTITY_BLAZE_BURN,1.0F,1.0F);
            }
            return hit;
        }
    }

    private static final class LightningAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "lightning";
        }

        @Override
        public boolean execute(AbilityContext context) {
            LivingEntity caster = context.getCaster();
            double damage = Math.max(0.0D,context.getParamDouble("damage",defaultDamage(context,1.0D)));
            boolean effectOnly = context.getParamBoolean("effect-only",true);
            boolean struck = false;
            List<LivingEntity> targets = context.getTargets();
            for (int i = 0; i < targets.size(); i++) {
                LivingEntity target = targets.get(i);
                World world = target.getWorld();
                if (effectOnly) {
                    world.strikeLightningEffect(target.getLocation());
                    struck |= AbilitySupport.applyDamage(target,damage,caster);
                } else {
                    world.strikeLightning(target.getLocation());
                    struck = true;
                }
            }
            return struck;
        }
    }

    private static final class AreaDamageAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "area-damage";
        }

        @Override
        public boolean execute(AbilityContext context) {
            LivingEntity caster = context.getCaster();
            double damage = Math.max(0.0D,context.getParamDouble("damage",defaultDamage(context,0.75D)));
            boolean hit = false;
            Location origin = caster.getLocation();
            List<LivingEntity> targets = context.getTargets();
            for (int i = 0; i < targets.size(); i++) {
                hit |= AbilitySupport.applyDamage(targets.get(i),damage,caster);
            }
            if (hit) {
                World world = caster.getWorld();
                world.spawnParticle(Particle.EXPLOSION,origin,1,0.0D,0.2D,0.0D,0.0D);
                world.spawnParticle(Particle.CRIT,origin.add(0.0D,0.8D,0.0D),24,1.5D,0.8D,1.5D,0.05D);
                world.playSound(origin,Sound.ENTITY_GENERIC_EXPLODE,1.0F,1.0F);
            }
            return hit;
        }
    }

    private static final class KnockbackAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "knockback";
        }

        @Override
        public boolean execute(AbilityContext context) {
            LivingEntity caster = context.getCaster();
            double strength = Math.max(0.0D,context.getParamDouble("strength",1.0D));
            double vertical = context.getParamDouble("vertical",0.35D);
            boolean pushed = false;
            List<LivingEntity> targets = context.getTargets();
            for (int i = 0; i < targets.size(); i++) {
                pushed |= AbilitySupport.setKnockback(caster,targets.get(i),strength,vertical);
            }
            if (pushed) {
                caster.getWorld().spawnParticle(Particle.CLOUD,caster.getLocation().add(0.0D,0.2D,0.0D),
                        12,0.5D,0.1D,0.5D,0.02D);
            }
            return pushed;
        }
    }

    private static final class PullAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "pull";
        }

        @Override
        public boolean execute(AbilityContext context) {
            LivingEntity caster = context.getCaster();
            double strength = Math.max(0.0D,context.getParamDouble("strength",1.0D));
            double vertical = context.getParamDouble("vertical",0.2D);
            boolean pulled = false;
            List<LivingEntity> targets = context.getTargets();
            for (int i = 0; i < targets.size(); i++) {
                pulled |= AbilitySupport.setPull(caster,targets.get(i),strength,vertical);
            }
            if (pulled) {
                caster.getWorld().spawnParticle(Particle.SMOKE,caster.getEyeLocation(),
                        12,0.4D,0.4D,0.4D,0.02D);
            }
            return pulled;
        }
    }

    private static final class DashAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "dash";
        }

        @Override
        public boolean execute(AbilityContext context) {
            LivingEntity caster = context.getCaster();
            LivingEntity target = context.getTarget();
            if (target == null) {
                return false;
            }
            Vector direction = target.getLocation().toVector().subtract(caster.getLocation().toVector());
            direction.setY(0.0D);
            if (direction.lengthSquared() < 0.0001D) {
                return false;
            }
            double strength = Math.max(0.1D,context.getParamDouble("strength",1.2D));
            double vertical = context.getParamDouble("vertical",0.2D);
            direction.normalize().multiply(strength).setY(vertical);
            caster.setVelocity(direction);
            double damage = context.getParamDouble("damage",0.0D);
            if (damage > 0.0D) {
                AbilitySupport.applyDamage(target,damage,caster);
            }
            caster.getWorld().spawnParticle(Particle.CLOUD,caster.getLocation().add(0.0D,0.3D,0.0D),
                    16,0.35D,0.25D,0.35D,0.04D);
            return true;
        }
    }

    private static final class SummonAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "summon";
        }

        @Override
        public boolean execute(AbilityContext context) {
            String mobId = context.getParamString("mob","").trim().toLowerCase(java.util.Locale.ROOT);
            if (mobId.isEmpty()) {
                return false;
            }
            int count = Math.max(1,Math.min(16,context.getParamInt("count",1)));
            LivingEntity caster = context.getCaster();
            String faction = context.getMonster().getFaction();
            int level = context.getMonster().getLevel();
            UUID summonerId = caster.getUniqueId();
            int spawned = 0;
            for (int i = 0; i < count; i++) {
                double angle = (Math.PI * 2.0D * i) / count;
                Location location = caster.getLocation().clone().add(
                        Math.cos(angle) * 1.5D,0.0D,Math.sin(angle) * 1.5D);
                if (context.summonMonster(mobId,location,faction,level,summonerId)) {
                    spawned++;
                }
            }
            return spawned > 0;
        }
    }

    private static final class HealAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "heal";
        }

        @Override
        public boolean execute(AbilityContext context) {
            double amount = context.getParamDouble("amount",0.0D);
            double percent = context.getParamDouble("percent",amount > 0.0D ? 0.0D : 0.25D);
            boolean healed = false;
            List<LivingEntity> targets = context.getTargets();
            for (int i = 0; i < targets.size(); i++) {
                LivingEntity target = targets.get(i);
                if (target.isDead() || !target.isValid()) {
                    continue;
                }
                double value = amount > 0.0D ? amount : target.getMaxHealth() * Math.max(0.0D,percent);
                if (value <= 0.0D) {
                    continue;
                }
                double next = Math.min(target.getMaxHealth(),target.getHealth() + value);
                if (next > target.getHealth()) {
                    target.setHealth(next);
                    target.getWorld().spawnParticle(Particle.HEART,
                            target.getLocation().add(0.0D,1.0D,0.0D),8,0.4D,0.4D,0.4D,0.02D);
                    target.getWorld().playSound(target.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,0.7F,1.2F);
                    healed = true;
                }
            }
            return healed;
        }
    }

    private static final class ShieldAbility implements MonsterAbility {
        @Override
        public String getType() {
            return "shield";
        }

        @Override
        public boolean execute(AbilityContext context) {
            double amount = Math.max(0.0D,context.getParamDouble("amount",10.0D));
            double percent = Math.max(0.0D,context.getParamDouble("percent",0.0D));
            boolean shielded = false;
            List<LivingEntity> targets = context.getTargets();
            for (int i = 0; i < targets.size(); i++) {
                LivingEntity target = targets.get(i);
                if (target.isDead() || !target.isValid()) {
                    continue;
                }
                double value = amount + target.getMaxHealth() * percent;
                if (value <= 0.0D) {
                    continue;
                }
                target.setAbsorptionAmount(Math.min(1024.0D,target.getAbsorptionAmount() + value));
                target.getWorld().spawnParticle(Particle.ENCHANT,
                        target.getLocation().add(0.0D,1.0D,0.0D),18,0.5D,0.7D,0.5D,0.3D);
                target.getWorld().playSound(target.getLocation(),Sound.BLOCK_ENCHANTMENT_TABLE_USE,0.8F,1.2F);
                shielded = true;
            }
            return shielded;
        }
    }
}