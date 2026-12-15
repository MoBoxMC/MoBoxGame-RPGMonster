package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.bukkit.Material;

/**
 * 怪物自定义掉落条目。
 */
public final class DropDefinition {
    private final Material material;
    private final int minAmount;
    private final int maxAmount;
    private final double chance;
    private final long levelPoints;

    public DropDefinition(Material material,int minAmount,int maxAmount,double chance,long levelPoints) {
        this.material = material;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.chance = chance;
        this.levelPoints = levelPoints;
    }

    public Material getMaterial() {
        return material;
    }

    public int getMinAmount() {
        return minAmount;
    }

    public int getMaxAmount() {
        return maxAmount;
    }

    public double getChance() {
        return chance;
    }

    public long getLevelPoints() {
        return levelPoints;
    }
}