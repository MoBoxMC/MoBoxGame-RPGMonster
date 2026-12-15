package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 单个自定义怪物的不可变定义。
 */
public final class MobDefinition {
    private final String id;
    private final EntityType entityType;
    private final String displayName;
    private final int level;
    private final double maxHealth;
    private final double attackDamage;
    private final double movementSpeed;
    private final double armor;
    private final double armorToughness;
    private final double knockbackResistance;
    private final double followRange;
    private final String faction;
    private final boolean hostile;
    private final boolean friendlyFire;
    private final boolean persistent;
    private final boolean naturalDespawn;
    private final boolean showNameplate;
    private final boolean showHealthBar;
    private final String namePermission;
    private final boolean canPickupItems;
    private final boolean clearVanillaDrops;
    private final int droppedExperience;
    private final long killPoints;
    private final Map<EquipmentSlot,EquipmentDefinition> equipment;
    private final List<DropDefinition> drops;
    private final List<AbilityDefinition> abilities;

    private MobDefinition(Builder builder) {
        this.id = builder.id;
        this.entityType = builder.entityType;
        this.displayName = builder.displayName;
        this.level = builder.level;
        this.maxHealth = builder.maxHealth;
        this.attackDamage = builder.attackDamage;
        this.movementSpeed = builder.movementSpeed;
        this.armor = builder.armor;
        this.armorToughness = builder.armorToughness;
        this.knockbackResistance = builder.knockbackResistance;
        this.followRange = builder.followRange;
        this.faction = builder.faction;
        this.hostile = builder.hostile;
        this.friendlyFire = builder.friendlyFire;
        this.persistent = builder.persistent;
        this.naturalDespawn = builder.naturalDespawn;
        this.showNameplate = builder.showNameplate;
        this.showHealthBar = builder.showHealthBar;
        this.namePermission = builder.namePermission;
        this.canPickupItems = builder.canPickupItems;
        this.clearVanillaDrops = builder.clearVanillaDrops;
        this.droppedExperience = builder.droppedExperience;
        this.killPoints = builder.killPoints;
        this.equipment = Collections.unmodifiableMap(
                new LinkedHashMap<EquipmentSlot,EquipmentDefinition>(builder.equipment));
        this.drops = Collections.unmodifiableList(new ArrayList<DropDefinition>(builder.drops));
        this.abilities = Collections.unmodifiableList(new ArrayList<AbilityDefinition>(builder.abilities));
    }

    public static Builder builder(String id,EntityType entityType) {
        return new Builder(id,entityType);
    }

    public String getId() {
        return id;
    }

    public EntityType getEntityType() {
        return entityType;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getLevel() {
        return level;
    }

    public double getMaxHealth() {
        return maxHealth;
    }

    public double getAttackDamage() {
        return attackDamage;
    }

    public double getMovementSpeed() {
        return movementSpeed;
    }

    public double getArmor() {
        return armor;
    }

    public double getArmorToughness() {
        return armorToughness;
    }

    public double getKnockbackResistance() {
        return knockbackResistance;
    }

    public double getFollowRange() {
        return followRange;
    }

    public String getFaction() {
        return faction;
    }

    public boolean isHostile() {
        return hostile;
    }

    public boolean isFriendlyFire() {
        return friendlyFire;
    }

    public boolean isPersistent() {
        return persistent;
    }

    public boolean isNaturalDespawn() {
        return naturalDespawn;
    }

    public boolean isShowNameplate() {
        return showNameplate;
    }

    public boolean isShowHealthBar() {
        return showHealthBar;
    }

    public String getNamePermission() {
        return namePermission;
    }

    public boolean isCanPickupItems() {
        return canPickupItems;
    }

    public boolean isClearVanillaDrops() {
        return clearVanillaDrops;
    }

    public int getDroppedExperience() {
        return droppedExperience;
    }

    public long getKillPoints() {
        return killPoints;
    }

    public Map<EquipmentSlot,EquipmentDefinition> getEquipment() {
        return equipment;
    }

    public List<DropDefinition> getDrops() {
        return drops;
    }

    public List<AbilityDefinition> getAbilities() {
        return abilities;
    }

    /**
     * 怪物定义构建器。
     */
    public static final class Builder {
        private final String id;
        private final EntityType entityType;
        private String displayName = "&c{id}";
        private int level = 1;
        private double maxHealth = 20.0D;
        private double attackDamage = 3.0D;
        private double movementSpeed = -1.0D;
        private double armor = 0.0D;
        private double armorToughness = 0.0D;
        private double knockbackResistance = 0.0D;
        private double followRange = 16.0D;
        private String faction = "monster";
        private boolean hostile = true;
        private boolean friendlyFire = false;
        private boolean persistent = true;
        private boolean naturalDespawn = false;
        private boolean showNameplate = true;
        private boolean showHealthBar = true;
        private String namePermission = "";
        private boolean canPickupItems = false;
        private boolean clearVanillaDrops = true;
        private int droppedExperience = 0;
        private long killPoints = 0L;
        private final Map<EquipmentSlot,EquipmentDefinition> equipment =
                new LinkedHashMap<EquipmentSlot,EquipmentDefinition>();
        private final List<DropDefinition> drops = new ArrayList<DropDefinition>();
        private final List<AbilityDefinition> abilities = new ArrayList<AbilityDefinition>();

        private Builder(String id,EntityType entityType) {
            this.id = id;
            this.entityType = entityType;
        }

        public Builder displayName(String displayName) {
            this.displayName = displayName;
            return this;
        }

        public Builder level(int level) {
            this.level = level;
            return this;
        }

        public Builder maxHealth(double maxHealth) {
            this.maxHealth = maxHealth;
            return this;
        }

        public Builder attackDamage(double attackDamage) {
            this.attackDamage = attackDamage;
            return this;
        }

        public Builder movementSpeed(double movementSpeed) {
            this.movementSpeed = movementSpeed;
            return this;
        }

        public Builder armor(double armor) {
            this.armor = armor;
            return this;
        }

        public Builder armorToughness(double armorToughness) {
            this.armorToughness = armorToughness;
            return this;
        }

        public Builder knockbackResistance(double knockbackResistance) {
            this.knockbackResistance = knockbackResistance;
            return this;
        }

        public Builder followRange(double followRange) {
            this.followRange = followRange;
            return this;
        }

        public Builder faction(String faction) {
            this.faction = faction;
            return this;
        }

        public Builder hostile(boolean hostile) {
            this.hostile = hostile;
            return this;
        }

        public Builder friendlyFire(boolean friendlyFire) {
            this.friendlyFire = friendlyFire;
            return this;
        }

        public Builder persistent(boolean persistent) {
            this.persistent = persistent;
            return this;
        }

        public Builder naturalDespawn(boolean naturalDespawn) {
            this.naturalDespawn = naturalDespawn;
            return this;
        }

        public Builder showNameplate(boolean showNameplate) {
            this.showNameplate = showNameplate;
            return this;
        }

        public Builder showHealthBar(boolean showHealthBar) {
            this.showHealthBar = showHealthBar;
            return this;
        }

        public Builder namePermission(String namePermission) {
            this.namePermission = namePermission;
            return this;
        }

        public Builder canPickupItems(boolean canPickupItems) {
            this.canPickupItems = canPickupItems;
            return this;
        }

        public Builder clearVanillaDrops(boolean clearVanillaDrops) {
            this.clearVanillaDrops = clearVanillaDrops;
            return this;
        }

        public Builder droppedExperience(int droppedExperience) {
            this.droppedExperience = droppedExperience;
            return this;
        }

        public Builder killPoints(long killPoints) {
            this.killPoints = killPoints;
            return this;
        }

        public Builder addEquipment(EquipmentDefinition definition) {
            this.equipment.put(definition.getSlot(),definition);
            return this;
        }

        public Builder addDrop(DropDefinition definition) {
            this.drops.add(definition);
            return this;
        }

        public Builder addAbility(AbilityDefinition definition) {
            this.abilities.add(definition);
            return this;
        }

        public MobDefinition build() {
            return new MobDefinition(this);
        }
    }
}