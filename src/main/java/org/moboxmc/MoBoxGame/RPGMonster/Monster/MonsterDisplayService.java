package org.moboxmc.MoBoxGame.RPGMonster.Monster;

import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Message.ColorCode;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.RPGMonster.Config.MobDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.Config.RPGMonsterSettings;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.AbilitySupport;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 名牌、权限占位符与血量条渲染。
 */
final class MonsterDisplayService {
    private static final Pattern PERMISSION_PATTERN =
            Pattern.compile("\\{permission:([a-zA-Z0-9._-]+)\\}");

    private volatile MessageService messages;

    MonsterDisplayService(MessageService messages) {
        this.messages = messages;
    }

    void setMessages(MessageService messages) {
        this.messages = messages;
    }

    void updateName(LivingEntity entity,MonsterInstance instance,MobDefinition definition,
                    RPGMonsterSettings settings) {
        String baseName = renderBaseName(entity,instance,definition,settings);
        String finalName;
        if (definition.isShowHealthBar()) {
            double max = Math.max(1.0D,entity.getMaxHealth());
            double health = Math.max(0.0D,Math.min(max,entity.getHealth()));
            Map<String,String> placeholders = new LinkedHashMap<String,String>();
            placeholders.put("name",baseName);
            placeholders.put("health",String.format(Locale.ROOT,"%.0f",health));
            placeholders.put("max",String.format(Locale.ROOT,"%.0f",max));
            finalName = messages.get("display.health-bar",placeholders);
        } else {
            finalName = ColorCode.translate(baseName);
        }
        boolean visible = definition.isShowNameplate();
        if (visible && definition.getNamePermission() != null && !definition.getNamePermission().isEmpty()) {
            visible = hasNearbyPermission(entity.getLocation(),definition.getNamePermission(),settings);
        }
        entity.setCustomName(finalName);
        entity.setCustomNameVisible(visible);
    }

    private String renderBaseName(LivingEntity entity,MonsterInstance instance,MobDefinition definition,
                                  RPGMonsterSettings settings) {
        String result = definition.getDisplayName();
        if (result == null) {
            result = "&c{id}";
        }
        result = result.replace("{id}",definition.getId())
                .replace("{mob}",definition.getId())
                .replace("{level}",String.valueOf(instance.getLevel()));
        Matcher matcher = PERMISSION_PATTERN.matcher(result);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String node = matcher.group(1);
            Player viewer = findNearestPlayer(entity.getLocation(),
                    settings.getMonsterNameVisibilityRadius());
            String label = messages.get(viewer != null && viewer.hasPermission(node)
                    ? "display.permission-granted" : "display.permission-denied");
            matcher.appendReplacement(buffer,Matcher.quoteReplacement(label == null ? "" : label));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private Player findNearestPlayer(Location location,double range) {
        if (location == null || location.getWorld() == null) {
            return null;
        }
        Player nearest = null;
        double best = range * range;
        List<Player> players = location.getWorld().getPlayers();
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            if (!AbilitySupport.isTargetable(player)) {
                continue;
            }
            double distance = player.getLocation().distanceSquared(location);
            if (distance <= best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    private boolean hasNearbyPermission(Location location,String permission,RPGMonsterSettings settings) {
        if (location == null || location.getWorld() == null || permission == null || permission.isEmpty()) {
            return true;
        }
        double range = settings.getMonsterNameVisibilityRadius();
        double rangeSquared = range * range;
        List<Player> players = location.getWorld().getPlayers();
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            if (player.getLocation().distanceSquared(location) <= rangeSquared
                    && player.hasPermission(permission)) {
                return true;
            }
        }
        return false;
    }
}