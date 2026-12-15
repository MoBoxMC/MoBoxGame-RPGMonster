package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.moboxmc.MoBoxGame.Lib.Config.ConfigException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 命令创建的刷怪点持久化文件。
 *
 * 用户配置文件 spawners.yml 保持只读；本文件由插件完整维护。
 */
public final class GeneratedSpawnerStore {
    private static final String HEADER = "# MoBoxGame-RPGMonster 命令生成刷怪点文件\n"
            + "# 本文件由 /rpgmonster spawner 命令自动维护，请勿与 spawners.yml 混淆。\n"
            + "# 手工修改后执行 /rpgmonster reload 可重新加载。\n"
            + "config-version: 1\n";

    private final Path file;

    public GeneratedSpawnerStore(Path file) {
        this.file = file;
        ensureFile();
    }

    public LinkedHashMap<String,SpawnerDefinition> load(Set<String> validMobIds) {
        ensureFile();
        return SpawnerConfigLoader.loadGenerated(file,validMobIds);
    }

    public void save(Map<String,SpawnerDefinition> definitions) {
        List<SpawnerDefinition> generated = new ArrayList<SpawnerDefinition>();
        if (definitions != null) {
            for (SpawnerDefinition definition : definitions.values()) {
                if (definition != null && definition.getOrigin() == SpawnerDefinition.Origin.GENERATED) {
                    generated.add(definition);
                }
            }
        }
        Collections.sort(generated,new Comparator<SpawnerDefinition>() {
            @Override
            public int compare(SpawnerDefinition left,SpawnerDefinition right) {
                return left.getId().compareTo(right.getId());
            }
        });
        StringBuilder builder = new StringBuilder(HEADER);
        if (generated.isEmpty()) {
            builder.append("spawners: {}\n");
        } else {
            builder.append("spawners:\n");
            for (int i = 0; i < generated.size(); i++) {
                appendDefinition(builder,generated.get(i));
            }
        }
        write(builder.toString());
    }

    private void appendDefinition(StringBuilder builder,SpawnerDefinition definition) {
        builder.append("  ").append(definition.getId()).append(":\n");
        builder.append("    mob: ").append(quote(definition.getMobId())).append('\n');
        builder.append("    world: ").append(quote(definition.getWorldName())).append('\n');
        builder.append("    x: ").append(definition.getX()).append('\n');
        builder.append("    y: ").append(definition.getY()).append('\n');
        builder.append("    z: ").append(definition.getZ()).append('\n');
        builder.append("    radius: ").append(definition.getRadius()).append('\n');
        builder.append("    interval-seconds: ").append(definition.getIntervalSeconds()).append('\n');
        builder.append("    max-alive: ").append(definition.getMaxAlive()).append('\n');
        builder.append("    enabled: ").append(definition.isEnabled()).append('\n');
        builder.append("    conditions:\n");
        builder.append("      min-players: ").append(definition.getMinPlayers()).append('\n');
        builder.append("      player-radius: ").append(definition.getPlayerRadius()).append('\n');
        builder.append("      time-min: ").append(definition.getTimeMin()).append('\n');
        builder.append("      time-max: ").append(definition.getTimeMax()).append('\n');
        builder.append("      weather: ")
                .append(definition.getWeather().name().toLowerCase(java.util.Locale.ROOT)).append('\n');
    }

    private void ensureFile() {
        if (file == null) {
            throw new ConfigException("命令刷怪点文件路径不能为空");
        }
        if (Files.exists(file)) {
            return;
        }
        write(HEADER + "spawners: {}\n");
    }

    private void write(String text) {
        Path absolute = file.toAbsolutePath().normalize();
        Path parent = absolute.getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                throw new ConfigException("创建刷怪点数据目录失败：" + parent,e);
            }
        }
        try {
            Files.write(absolute,text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ConfigException("写入命令刷怪点文件失败：" + absolute,e);
        }
    }

    private static String quote(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\\","\\\\").replace("\"","\\\"") + "\"";
    }
}