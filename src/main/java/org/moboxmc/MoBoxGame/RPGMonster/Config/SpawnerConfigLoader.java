package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.ConfigException;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;

import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 读取 spawners.yml 与 generated-spawners.yml。
 */
public final class SpawnerConfigLoader {
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");

    private SpawnerConfigLoader() {
    }

    public static LinkedHashMap<String,SpawnerDefinition> loadMain(Path file,Set<String> validMobIds) {
        return load(file,SpawnerDefinition.Origin.CONFIG,validMobIds);
    }

    public static LinkedHashMap<String,SpawnerDefinition> loadGenerated(Path file,Set<String> validMobIds) {
        return load(file,SpawnerDefinition.Origin.GENERATED,validMobIds);
    }

    private static LinkedHashMap<String,SpawnerDefinition> load(Path file,SpawnerDefinition.Origin origin,
                                                                Set<String> validMobIds) {
        if (file == null || !file.toFile().isFile()) {
            throw new ConfigException("刷怪点配置文件不存在：" + file);
        }
        YamlConfig yaml = new YamlConfig(file);
        int version = yaml.getInt("config-version",-1);
        if (version != 1) {
            throw new ConfigException(file + " 的 config-version 必须为 1，当前值：" + version);
        }
        Config section = yaml.getSection("spawners");
        Map<String,Object> entries = section.asMap();
        LinkedHashMap<String,SpawnerDefinition> result = new LinkedHashMap<String,SpawnerDefinition>();
        for (Map.Entry<String,Object> entry : entries.entrySet()) {
            String id = normalizeId(entry.getKey(),file);
            Map<String,Object> raw = asMap(entry.getValue(),"刷怪点 " + id + " 必须是映射");
            SpawnerDefinition definition = parse(id,raw,origin,validMobIds,file);
            if (result.containsKey(id)) {
                throw new ConfigException("刷怪点 ID 重复：" + id + "（" + file + "）");
            }
            result.put(id,definition);
        }
        return result;
    }

    private static SpawnerDefinition parse(String id,Map<String,Object> raw,SpawnerDefinition.Origin origin,
                                           Set<String> validMobIds,Path file) {
        String mobId = stringValue(raw,"mob","").trim().toLowerCase(Locale.ROOT);
        if (mobId.isEmpty()) {
            throw new ConfigException("刷怪点 " + id + " 缺少必填键：mob");
        }
        if (validMobIds != null && !validMobIds.contains(mobId)) {
            throw new ConfigException("刷怪点 " + id + " 引用了不存在的怪物：" + mobId);
        }
        String world = stringValue(raw,"world","").trim();
        if (world.isEmpty()) {
            throw new ConfigException("刷怪点 " + id + " 缺少必填键：world");
        }
        double x = finiteDouble(raw,"x",0.0D,id,true);
        double y = finiteDouble(raw,"y",0.0D,id,true);
        double z = finiteDouble(raw,"z",0.0D,id,true);
        double radius = finiteDouble(raw,"radius",8.0D,id,false);
        if (radius <= 0.0D || radius > 256.0D) {
            throw new ConfigException("刷怪点 " + id + " 的 radius 必须在 0 到 256 之间");
        }
        int interval = integer(raw,"interval-seconds",30,id);
        if (interval <= 0) {
            throw new ConfigException("刷怪点 " + id + " 的 interval-seconds 必须大于 0");
        }
        int maxAlive = integer(raw,"max-alive",3,id);
        if (maxAlive <= 0) {
            throw new ConfigException("刷怪点 " + id + " 的 max-alive 必须大于 0");
        }
        boolean enabled = boolValue(raw,"enabled",true,id);

        Map<String,Object> conditions = raw.get("conditions") == null
                ? Collections.<String,Object>emptyMap()
                : asMap(raw.get("conditions"),"刷怪点 " + id + " 的 conditions 必须是映射");
        int minPlayers = integer(conditions,"min-players",1,id);
        if (minPlayers < 0) {
            throw new ConfigException("刷怪点 " + id + " 的 conditions.min-players 不能小于 0");
        }
        double playerRadius = finiteDouble(conditions,"player-radius",16.0D,id,false);
        if (playerRadius <= 0.0D) {
            throw new ConfigException("刷怪点 " + id + " 的 conditions.player-radius 必须大于 0");
        }
        long timeMin = longValue(conditions,"time-min",0L,id);
        long timeMax = longValue(conditions,"time-max",24000L,id);
        if (timeMin < 0L || timeMin > 24000L || timeMax < 0L || timeMax > 24000L) {
            throw new ConfigException("刷怪点 " + id + " 的时间条件必须在 0 到 24000 之间");
        }
        SpawnerDefinition.Weather weather = parseWeather(stringValue(conditions,"weather","any"),id);
        return new SpawnerDefinition(id,mobId,world,x,y,z,radius,interval,maxAlive,minPlayers,playerRadius,
                timeMin,timeMax,weather,origin,enabled);
    }

    private static SpawnerDefinition.Weather parseWeather(String value,String id) {
        String normalized = value == null ? "any" : value.trim().toUpperCase(Locale.ROOT);
        try {
            return SpawnerDefinition.Weather.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new ConfigException("刷怪点 " + id + " 的 weather 无效：" + value
                    + "（可用：any、clear、rain、thunder）");
        }
    }

    private static String normalizeId(String value,Path file) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (!ID_PATTERN.matcher(normalized).matches()) {
            throw new ConfigException("刷怪点 ID 无效：" + value + "（" + file + "）");
        }
        return normalized;
    }

    private static String stringValue(Map<String,Object> raw,String key,String defaultValue) {
        Object value = raw.get(key);
        return value == null ? defaultValue : String.valueOf(value);
    }

    private static boolean boolValue(Map<String,Object> raw,String key,boolean defaultValue,String id) {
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
        throw new ConfigException("刷怪点 " + id + " 的 " + key + " 必须是 true 或 false");
    }

    private static int integer(Map<String,Object> raw,String key,int defaultValue,String id) {
        Object value = raw.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            throw new ConfigException("刷怪点 " + id + " 的 " + key + " 必须是整数");
        }
    }

    private static long longValue(Map<String,Object> raw,String key,long defaultValue,String id) {
        Object value = raw.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            throw new ConfigException("刷怪点 " + id + " 的 " + key + " 必须是整数");
        }
    }

    private static double finiteDouble(Map<String,Object> raw,String key,double defaultValue,String id,
                                       boolean required) {
        Object value = raw.get(key);
        if (value == null) {
            if (required) {
                throw new ConfigException("刷怪点 " + id + " 缺少必填键：" + key);
            }
            return defaultValue;
        }
        double parsed;
        if (value instanceof Number) {
            parsed = ((Number) value).doubleValue();
        } else {
            try {
                parsed = Double.parseDouble(String.valueOf(value).trim());
            } catch (NumberFormatException e) {
                throw new ConfigException("刷怪点 " + id + " 的 " + key + " 必须是数字");
            }
        }
        if (Double.isNaN(parsed) || Double.isInfinite(parsed)) {
            throw new ConfigException("刷怪点 " + id + " 的 " + key + " 必须是有限数字");
        }
        return parsed;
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