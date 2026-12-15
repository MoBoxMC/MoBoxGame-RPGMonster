package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EquipmentSlot;
import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.ConfigException;
import org.moboxmc.MoBoxGame.Lib.Config.MapConfig;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;
import org.moboxmc.MoBoxGame.Lib.Message.ColorCode;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 加载 mobs.yml 与 mobs/*.yml 中的怪物定义。
 *
 * 解析过程只读文件，不写回未知键或注释。
 */
public final class MobDefinitionLoader {
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");
    private static final Pattern CAPABILITY_PATTERN = Pattern.compile("[a-z0-9][a-z0-9-]{0,63}");

    private MobDefinitionLoader() {
    }

    public static LinkedHashMap<String,MobDefinition> load(Path mobsFile,Path mobsDirectory) {
        if (mobsFile == null || !Files.exists(mobsFile)) {
            throw new ConfigException("怪物配置文件不存在：" + mobsFile);
        }
        LinkedHashMap<String,MobDefinition> result = new LinkedHashMap<String,MobDefinition>();
        loadFile(mobsFile,result,true);
        if (mobsDirectory != null && Files.isDirectory(mobsDirectory)) {
            List<Path> extraFiles = listExtraFiles(mobsDirectory);
            for (int i = 0; i < extraFiles.size(); i++) {
                loadFile(extraFiles.get(i),result,false);
            }
        }
        return result;
    }

    private static List<Path> listExtraFiles(Path directory) {
        List<Path> files = new ArrayList<Path>();
        DirectoryStream<Path> stream = null;
        try {
            stream = Files.newDirectoryStream(directory,"*.yml");
            for (Path path : stream) {
                if (Files.isRegularFile(path)) {
                    files.add(path);
                }
            }
        } catch (IOException e) {
            throw new ConfigException("读取 mobs 目录失败：" + directory,e);
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException ignored) {
                    //关闭流失败不覆盖原始异常
                }
            }
        }
        Collections.sort(files,new Comparator<Path>() {
            @Override
            public int compare(Path left,Path right) {
                return left.getFileName().toString().compareToIgnoreCase(right.getFileName().toString());
            }
        });
        return files;
    }

    private static void loadFile(Path file,Map<String,MobDefinition> result,boolean mainFile) {
        YamlConfig yaml = new YamlConfig(file);
        if (yaml.contains("config-version")) {
            int version = yaml.getInt("config-version",-1);
            if (version != 1) {
                throw new ConfigException(file + " 的 config-version 必须为 1，当前值：" + version);
            }
        }
        Config section;
        if (yaml.contains("mobs") && yaml.get("mobs") instanceof Map) {
            section = yaml.getSection("mobs");
        } else if (mainFile) {
            section = yaml.getSection("mobs");
        } else {
            Map<String,Object> direct = new LinkedHashMap<String,Object>(yaml.asMap());
            direct.remove("config-version");
            section = new MapConfig(direct);
        }
        Map<String,Object> entries = section.asMap();
        for (Map.Entry<String,Object> entry : entries.entrySet()) {
            String id = normalizeId(entry.getKey(),file);
            Map<String,Object> raw = asMap(entry.getValue(),"mobs." + id + " 必须是映射");
            if (result.containsKey(id)) {
                throw new ConfigException("怪物 ID 重复：" + id + "（" + file + "）");
            }
            result.put(id,parseMob(id,raw,file));
        }
    }

    private static MobDefinition parseMob(String id,Map<String,Object> raw,Path file) {
        EntityType entityType = parseEntityType(requiredString(raw,"entity-type",id),id);
        MobDefinition.Builder builder = MobDefinition.builder(id,entityType)
                .displayName(stringValue(raw,"display-name","&c{id}"))
                .level(positiveInt(raw,"level",1,id))
                .maxHealth(positiveDouble(raw,"max-health",20.0D,id))
                .attackDamage(nonNegativeDouble(raw,"attack-damage",3.0D,id))
                .movementSpeed(movementSpeed(raw,id))
                .armor(nonNegativeDouble(raw,"armor",0.0D,id))
                .armorToughness(nonNegativeDouble(raw,"armor-toughness",0.0D,id))
                .knockbackResistance(unitDouble(raw,"knockback-resistance",0.0D,id))
                .followRange(positiveDouble(raw,"follow-range",16.0D,id))
                .faction(nonEmptyString(raw,"faction","monster",id))
                .hostile(booleanValue(raw,"hostile",true,id))
                .friendlyFire(booleanValue(raw,"friendly-fire",false,id))
                .persistent(booleanValue(raw,"persistent",true,id))
                .naturalDespawn(booleanValue(raw,"natural-despawn",false,id))
                .showNameplate(booleanValue(raw,"show-nameplate",true,id))
                .showHealthBar(booleanValue(raw,"show-health-bar",true,id))
                .namePermission(optionalString(raw,"name-permission","").trim())
                .canPickupItems(booleanValue(raw,"can-pickup-items",false,id))
                .clearVanillaDrops(booleanValue(raw,"clear-vanilla-drops",true,id))
                .droppedExperience(nonNegativeInt(raw,"dropped-experience",0,id))
                .killPoints(nonNegativeLong(raw,"kill-points",0L,id));

        parseEquipment(builder,raw,id);
        parseDrops(builder,raw,id);
        parseAbilities(builder,raw,id);
        return builder.build();
    }

    private static EntityType parseEntityType(String value,String id) {
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-','_').replace(' ','_');
        if (normalized.startsWith("MINECRAFT:")) {
            normalized = normalized.substring("MINECRAFT:".length());
        }
        EntityType type;
        try {
            type = EntityType.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new ConfigException("怪物 " + id + " 的 entity-type 无效：" + value);
        }
        if (type == EntityType.PLAYER || type == EntityType.UNKNOWN) {
            throw new ConfigException("怪物 " + id + " 的 entity-type 不能为 " + type.name());
        }
        Class<? extends org.bukkit.entity.Entity> entityClass = type.getEntityClass();
        if (entityClass == null || !LivingEntity.class.isAssignableFrom(entityClass)) {
            throw new ConfigException("怪物 " + id + " 的 entity-type 必须是存活实体：" + value);
        }
        return type;
    }

    private static void parseEquipment(MobDefinition.Builder builder,Map<String,Object> raw,String id) {
        Object value = raw.get("equipment");
        if (value == null) {
            return;
        }
        Map<String,Object> equipment = asMap(value,"怪物 " + id + " 的 equipment 必须是映射");
        for (Map.Entry<String,Object> entry : equipment.entrySet()) {
            EquipmentSlot slot = parseSlot(entry.getKey(),id);
            EquipmentDefinition definition;
            if (entry.getValue() instanceof Map) {
                Map<String,Object> item = asMap(entry.getValue(),"怪物 " + id + " 的 equipment 条目必须是映射");
                Material material = parseItem(requiredString(item,"material",id),id);
                String displayName = optionalString(item,"display-name","");
                if (!displayName.trim().isEmpty()) {
                    displayName = ColorCode.translate(displayName);
                }
                Map<String,Integer> enchantments = new LinkedHashMap<String,Integer>();
                Object enchantValue = item.get("enchantments");
                if (enchantValue != null) {
                    Map<String,Object> enchantMap = asMap(enchantValue,
                            "怪物 " + id + " 的装备附魔必须是映射");
                    for (Map.Entry<String,Object> enchantEntry : enchantMap.entrySet()) {
                        String enchantmentKey = parseEnchantmentKey(enchantEntry.getKey(),id);
                        int level = asInt(enchantEntry.getValue(),0);
                        if (level <= 0) {
                            throw new ConfigException("怪物 " + id + " 的附魔等级必须大于 0：" + enchantEntry.getKey());
                        }
                        enchantments.put(enchantmentKey,Integer.valueOf(level));
                    }
                }
                definition = new EquipmentDefinition(slot,material,displayName,
                        booleanValue(item,"unbreakable",false,id),enchantments);
            } else {
                Material material = parseItem(String.valueOf(entry.getValue()),id);
                definition = new EquipmentDefinition(slot,material,"",false,
                        Collections.<String,Integer>emptyMap());
            }
            builder.addEquipment(definition);
        }
    }

    private static EquipmentSlot parseSlot(String value,String id) {
        String normalized = value.trim().toLowerCase(Locale.ROOT).replace('_','-');
        if ("main-hand".equals(normalized)) {
            return EquipmentSlot.HAND;
        }
        if ("off-hand".equals(normalized)) {
            return EquipmentSlot.OFF_HAND;
        }
        if ("helmet".equals(normalized)) {
            return EquipmentSlot.HEAD;
        }
        if ("chestplate".equals(normalized)) {
            return EquipmentSlot.CHEST;
        }
        if ("leggings".equals(normalized)) {
            return EquipmentSlot.LEGS;
        }
        if ("boots".equals(normalized)) {
            return EquipmentSlot.FEET;
        }
        throw new ConfigException("怪物 " + id + " 的装备槽位无效：" + value
                + "（可用：main-hand、off-hand、helmet、chestplate、leggings、boots）");
    }

    private static void parseDrops(MobDefinition.Builder builder,Map<String,Object> raw,String id) {
        List<Object> drops = listValue(raw,"drops",id);
        for (int i = 0; i < drops.size(); i++) {
            Map<String,Object> drop = asMap(drops.get(i),"怪物 " + id + " 的 drops[" + i + "] 必须是映射");
            Material material = parseItem(requiredString(drop,"material",id),id);
            int amount = positiveInt(drop,"amount",1,id);
            int maxAmount = positiveInt(drop,"max-amount",amount,id);
            if (maxAmount < amount) {
                throw new ConfigException("怪物 " + id + " 的掉落 max-amount 不能小于 amount");
            }
            double chance = unitDouble(drop,"chance",1.0D,id);
            long points = nonNegativeLong(drop,"level-points",0L,id);
            builder.addDrop(new DropDefinition(material,amount,maxAmount,chance,points));
        }
    }

    private static void parseAbilities(MobDefinition.Builder builder,Map<String,Object> raw,String id) {
        List<Object> abilities = listValue(raw,"abilities",id);
        Set<String> ids = new LinkedHashSet<String>();
        for (int i = 0; i < abilities.size(); i++) {
            Map<String,Object> ability = asMap(abilities.get(i),"怪物 " + id
                    + " 的 abilities[" + i + "] 必须是映射");
            String abilityId = optionalString(ability,"id","ability-" + (i + 1)).trim().toLowerCase(Locale.ROOT);
            if (!CAPABILITY_PATTERN.matcher(abilityId).matches()) {
                throw new ConfigException("怪物 " + id + " 的技能 ID 无效：" + abilityId);
            }
            if (!ids.add(abilityId)) {
                throw new ConfigException("怪物 " + id + " 的技能 ID 重复：" + abilityId);
            }
            String type = capability(requiredString(ability,"type",id),"技能 type",id);
            String trigger = capability(optionalString(ability,"trigger","timer"),"技能 trigger",id);
            String target = capability(optionalString(ability,"target","nearest-player"),"技能 target",id);
            double cooldown = nonNegativeDouble(ability,"cooldown-seconds",0.0D,id);
            double chance = unitDouble(ability,"chance",1.0D,id);
            double range = nonNegativeDouble(ability,"range",0.0D,id);
            double interval = positiveDouble(ability,"interval-seconds",5.0D,id);
            double minHealth = percent(ability,"health-percent-min",0.0D,id);
            double maxHealth = percent(ability,"health-percent-max",100.0D,id);
            if (minHealth > maxHealth) {
                throw new ConfigException("怪物 " + id + " 的技能 " + abilityId
                        + " 的 health-percent-min 不能大于 health-percent-max");
            }
            boolean once = booleanValue(ability,"once","health-phase".equals(trigger),id);
            Map<String,Object> params = new LinkedHashMap<String,Object>();
            Object rawParams = ability.get("params");
            if (rawParams != null) {
                params.putAll(asMap(rawParams,"怪物 " + id + " 的技能 " + abilityId + " 的 params 必须是映射"));
            }
            builder.addAbility(new AbilityDefinition(abilityId,type,trigger,cooldown,chance,range,target,
                    interval,minHealth,maxHealth,once,params));
        }
    }

    private static String capability(String value,String label,String id) {
        String normalized = value.trim().toLowerCase(Locale.ROOT).replace('_','-');
        if (!CAPABILITY_PATTERN.matcher(normalized).matches()) {
            throw new ConfigException("怪物 " + id + " 的" + label + "无效：" + value);
        }
        return normalized;
    }

    private static Material parseItem(String value,String id) {
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-','_').replace(' ','_');
        if (normalized.startsWith("MINECRAFT:")) {
            normalized = normalized.substring("MINECRAFT:".length());
        }
        Material material = Material.matchMaterial(normalized);
        if (material == null || material == Material.AIR || material == Material.CAVE_AIR || material == Material.VOID_AIR) {
            throw new ConfigException("怪物 " + id + " 的物品类型无效：" + value);
        }
        return material;
    }

    private static String parseEnchantmentKey(String value,String id) {
        String normalized = value.trim().toLowerCase(Locale.ROOT).replace('-','_');
        if (normalized.startsWith("minecraft:")) {
            normalized = normalized.substring("minecraft:".length());
        }
        if (!normalized.matches("[a-z0-9_]+")) {
            throw new ConfigException("怪物 " + id + " 的附魔名称无效：" + value);
        }
        return normalized;
    }

    private static String normalizeId(String value,Path file) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (!ID_PATTERN.matcher(normalized).matches()) {
            throw new ConfigException("怪物 ID 无效：" + value + "（" + file + "）");
        }
        return normalized;
    }

    private static String requiredString(Map<String,Object> raw,String key,String id) {
        Object value = raw.get(key);
        if (value == null || String.valueOf(value).trim().isEmpty()) {
            throw new ConfigException("怪物 " + id + " 缺少必填键：" + key);
        }
        return String.valueOf(value).trim();
    }

    private static String optionalString(Map<String,Object> raw,String key,String defaultValue) {
        Object value = raw.get(key);
        return value == null ? defaultValue : String.valueOf(value);
    }

    private static String stringValue(Map<String,Object> raw,String key,String defaultValue) {
        String value = optionalString(raw,key,defaultValue);
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    private static String nonEmptyString(Map<String,Object> raw,String key,String defaultValue,String id) {
        String value = optionalString(raw,key,defaultValue).trim();
        if (value.isEmpty()) {
            throw new ConfigException("怪物 " + id + " 的 " + key + " 不能为空");
        }
        return value;
    }

    private static boolean booleanValue(Map<String,Object> raw,String key,boolean defaultValue,String id) {
        Object value = raw.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return ((Boolean) value).booleanValue();
        }
        String text = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
        if ("true".equals(text)) {
            return true;
        }
        if ("false".equals(text)) {
            return false;
        }
        throw new ConfigException("怪物 " + id + " 的 " + key + " 必须是 true 或 false");
    }

    private static int positiveInt(Map<String,Object> raw,String key,int defaultValue,String id) {
        int value = asInt(raw.get(key),defaultValue);
        if (raw.containsKey(key) && value <= 0) {
            throw new ConfigException("怪物 " + id + " 的 " + key + " 必须大于 0");
        }
        return value;
    }

    private static int nonNegativeInt(Map<String,Object> raw,String key,int defaultValue,String id) {
        int value = asInt(raw.get(key),defaultValue);
        if (raw.containsKey(key) && value < 0) {
            throw new ConfigException("怪物 " + id + " 的 " + key + " 不能小于 0");
        }
        return value;
    }

    private static long nonNegativeLong(Map<String,Object> raw,String key,long defaultValue,String id) {
        Object value = raw.get(key);
        if (value == null) {
            return defaultValue;
        }
        long parsed;
        if (value instanceof Number) {
            parsed = ((Number) value).longValue();
        } else {
            try {
                parsed = Long.parseLong(String.valueOf(value).trim());
            } catch (NumberFormatException e) {
                throw new ConfigException("怪物 " + id + " 的 " + key + " 必须是整数");
            }
        }
        if (parsed < 0L) {
            throw new ConfigException("怪物 " + id + " 的 " + key + " 不能小于 0");
        }
        return parsed;
    }

    private static double positiveDouble(Map<String,Object> raw,String key,double defaultValue,String id) {
        double value = asDouble(raw.get(key),defaultValue,key,id);
        if (raw.containsKey(key) && (Double.isNaN(value) || Double.isInfinite(value) || value <= 0.0D)) {
            throw new ConfigException("怪物 " + id + " 的 " + key + " 必须大于 0");
        }
        return value;
    }

    private static double nonNegativeDouble(Map<String,Object> raw,String key,double defaultValue,String id) {
        double value = asDouble(raw.get(key),defaultValue,key,id);
        if (raw.containsKey(key)
                && (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0D)) {
            throw new ConfigException("怪物 " + id + " 的 " + key + " 不能小于 0");
        }
        return value;
    }

    private static double movementSpeed(Map<String,Object> raw,String id) {
        if (!raw.containsKey("movement-speed")) {
            return -1.0D;
        }
        double value = asDouble(raw.get("movement-speed"),0.0D,"movement-speed",id);
        if (Double.isNaN(value) || Double.isInfinite(value) || value <= 0.0D) {
            throw new ConfigException("怪物 " + id + " 的 movement-speed 必须大于 0");
        }
        return value;
    }

    private static double unitDouble(Map<String,Object> raw,String key,double defaultValue,String id) {
        double value = asDouble(raw.get(key),defaultValue,key,id);
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0D || value > 1.0D) {
            throw new ConfigException("怪物 " + id + " 的 " + key + " 必须在 0 到 1 之间");
        }
        return value;
    }

    private static double percent(Map<String,Object> raw,String key,double defaultValue,String id) {
        double value = asDouble(raw.get(key),defaultValue,key,id);
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0D || value > 100.0D) {
            throw new ConfigException("怪物 " + id + " 的 " + key + " 必须在 0 到 100 之间");
        }
        return value;
    }

    private static double asDouble(Object value,double defaultValue,String key,String id) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            throw new ConfigException("怪物 " + id + " 的 " + key + " 必须是数字");
        }
    }

    private static int asInt(Object value,int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            throw new ConfigException("数值无效：" + value);
        }
    }

    private static List<Object> listValue(Map<String,Object> raw,String key,String id) {
        Object value = raw.get(key);
        if (value == null) {
            return Collections.emptyList();
        }
        if (!(value instanceof List)) {
            throw new ConfigException("怪物 " + id + " 的 " + key + " 必须是列表");
        }
        List<?> source = (List<?>) value;
        List<Object> result = new ArrayList<Object>(source.size());
        result.addAll(source);
        return result;
    }

    @SuppressWarnings("unchecked")
    private static Map<String,Object> asMap(Object value,String message) {
        if (!(value instanceof Map)) {
            throw new ConfigException(message);
        }
        Map<Object,Object> source = (Map<Object,Object>) value;
        Map<String,Object> result = new LinkedHashMap<String,Object>();
        for (Map.Entry<Object,Object> entry : source.entrySet()) {
            if (entry.getKey() != null) {
                result.put(String.valueOf(entry.getKey()),entry.getValue());
            }
        }
        return result;
    }
}
