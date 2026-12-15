package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 怪物装备条目定义。附魔以原版键名保存，生成实体时再解析为 Bukkit 附魔对象。
 */
public final class EquipmentDefinition {
    private final EquipmentSlot slot;
    private final Material material;
    private final String displayName;
    private final boolean unbreakable;
    private final Map<String,Integer> enchantments;

    public EquipmentDefinition(EquipmentSlot slot,Material material,String displayName,boolean unbreakable,
                               Map<String,Integer> enchantments) {
        this.slot = slot;
        this.material = material;
        this.displayName = displayName;
        this.unbreakable = unbreakable;
        this.enchantments = Collections.unmodifiableMap(
                new LinkedHashMap<String,Integer>(enchantments == null
                        ? Collections.<String,Integer>emptyMap() : enchantments));
    }

    public EquipmentSlot getSlot() {
        return slot;
    }

    public Material getMaterial() {
        return material;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isUnbreakable() {
        return unbreakable;
    }

    public Map<String,Integer> getEnchantments() {
        return enchantments;
    }
}