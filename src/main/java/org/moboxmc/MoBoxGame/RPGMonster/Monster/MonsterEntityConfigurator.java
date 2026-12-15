package org.moboxmc.MoBoxGame.RPGMonster.Monster;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.moboxmc.MoBoxGame.RPGMonster.Config.EquipmentDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.Config.MobDefinition;

import java.util.Locale;
import java.util.Map;

/**
 * 把怪物定义写入实体属性、装备与 PDC 标记。
 */
final class MonsterEntityConfigurator {
    private final MonsterKeys keys;

    MonsterEntityConfigurator(MonsterKeys keys) {
        this.keys = keys;
    }

    void configure(LivingEntity entity,MonsterInstance instance,MobDefinition definition) {
        applyAttributes(entity,definition);
        applyEquipment(entity,definition);
        PersistentDataContainer container = entity.getPersistentDataContainer();
        container.set(keys.mobId,PersistentDataType.STRING,definition.getId());
        container.set(keys.faction,PersistentDataType.STRING,instance.getFaction());
        container.set(keys.source,PersistentDataType.STRING,instance.getSource());
        if (instance.getSpawnerId() != null) {
            container.set(keys.spawnerId,PersistentDataType.STRING,instance.getSpawnerId());
        }
        if (instance.getSummonerId() != null) {
            container.set(keys.summonerId,PersistentDataType.STRING,instance.getSummonerId().toString());
        }
        container.set(keys.level,PersistentDataType.INTEGER,Integer.valueOf(instance.getLevel()));
        entity.setPersistent(definition.isPersistent());
        entity.setRemoveWhenFarAway(definition.isNaturalDespawn());
        entity.setCanPickupItems(definition.isCanPickupItems());
        if (entity instanceof Mob && !definition.isHostile()) {
            ((Mob) entity).setTarget(null);
        }
    }

    private void applyAttributes(LivingEntity entity,MobDefinition definition) {
        setAttribute(entity,Attribute.MAX_HEALTH,definition.getMaxHealth());
        entity.setHealth(definition.getMaxHealth());
        setAttribute(entity,Attribute.ATTACK_DAMAGE,definition.getAttackDamage());
        if (definition.getMovementSpeed() > 0.0D) {
            setAttribute(entity,Attribute.MOVEMENT_SPEED,definition.getMovementSpeed());
        }
        setAttribute(entity,Attribute.ARMOR,definition.getArmor());
        setAttribute(entity,Attribute.ARMOR_TOUGHNESS,definition.getArmorToughness());
        setAttribute(entity,Attribute.KNOCKBACK_RESISTANCE,definition.getKnockbackResistance());
        setAttribute(entity,Attribute.FOLLOW_RANGE,definition.getFollowRange());
    }

    private void setAttribute(LivingEntity entity,Attribute attribute,double value) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private void applyEquipment(LivingEntity entity,MobDefinition definition) {
        EntityEquipment equipment = entity.getEquipment();
        if (equipment == null || definition.getEquipment().isEmpty()) {
            return;
        }
        for (Map.Entry<EquipmentSlot,EquipmentDefinition> entry : definition.getEquipment().entrySet()) {
            EquipmentDefinition equipmentDefinition = entry.getValue();
            ItemStack itemStack = new ItemStack(equipmentDefinition.getMaterial(),1);
            ItemMeta meta = itemStack.getItemMeta();
            if (meta != null) {
                if (equipmentDefinition.getDisplayName() != null
                        && !equipmentDefinition.getDisplayName().isEmpty()) {
                    meta.setDisplayName(equipmentDefinition.getDisplayName());
                }
                if (equipmentDefinition.isUnbreakable()) {
                    meta.setUnbreakable(true);
                }
                for (Map.Entry<String,Integer> enchant :
                        equipmentDefinition.getEnchantments().entrySet()) {
                    Enchantment resolved = resolveEnchantment(enchant.getKey());
                    if (resolved == null) {
                        throw new IllegalArgumentException("未知附魔：" + enchant.getKey());
                    }
                    meta.addEnchant(resolved,enchant.getValue().intValue(),true);
                }
                itemStack.setItemMeta(meta);
            }
            equipment.setItem(entry.getKey(),itemStack);
            setDropChanceZero(equipment,entry.getKey());
        }
    }

    private Enchantment resolveEnchantment(String key) {
        Enchantment enchantment = Enchantment.getByKey(NamespacedKey.minecraft(key));
        if (enchantment == null) {
            enchantment = Enchantment.getByName(key.toUpperCase(Locale.ROOT));
        }
        return enchantment;
    }
    private void setDropChanceZero(EntityEquipment equipment,EquipmentSlot slot) {
        if (slot == EquipmentSlot.HAND) {
            equipment.setItemInMainHandDropChance(0.0F);
        } else if (slot == EquipmentSlot.OFF_HAND) {
            equipment.setItemInOffHandDropChance(0.0F);
        } else if (slot == EquipmentSlot.HEAD) {
            equipment.setHelmetDropChance(0.0F);
        } else if (slot == EquipmentSlot.CHEST) {
            equipment.setChestplateDropChance(0.0F);
        } else if (slot == EquipmentSlot.LEGS) {
            equipment.setLeggingsDropChance(0.0F);
        } else if (slot == EquipmentSlot.FEET) {
            equipment.setBootsDropChance(0.0F);
        }
    }
}