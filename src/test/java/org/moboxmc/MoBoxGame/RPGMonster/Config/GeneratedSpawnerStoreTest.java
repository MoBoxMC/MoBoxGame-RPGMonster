package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class GeneratedSpawnerStoreTest {
    @Test
    public void generatedSpawnerRoundTripsThroughManagedFile() throws Exception {
        Path directory = Files.createTempDirectory("rpgmonster-generated-");
        Path file = directory.resolve("generated-spawners.yml");
        GeneratedSpawnerStore store = new GeneratedSpawnerStore(file);
        Set<String> mobIds = new LinkedHashSet<String>(Arrays.asList("corrupt-knight"));
        assertTrue(store.load(mobIds).isEmpty());

        SpawnerDefinition definition = new SpawnerDefinition("camp-a","corrupt-knight","world",
                12.5D,64.0D,-8.5D,9.0D,45,4,2,20.0D,13000L,23000L,
                SpawnerDefinition.Weather.THUNDER,SpawnerDefinition.Origin.GENERATED,false);
        LinkedHashMap<String,SpawnerDefinition> map = new LinkedHashMap<String,SpawnerDefinition>();
        map.put(definition.getId(),definition);
        store.save(map);

        String text = new String(Files.readAllBytes(file),StandardCharsets.UTF_8);
        assertTrue(text.contains("命令生成刷怪点文件"));
        assertTrue(text.contains("camp-a:"));

        SpawnerDefinition loaded = store.load(mobIds).get("camp-a");
        assertEquals("corrupt-knight",loaded.getMobId());
        assertEquals("world",loaded.getWorldName());
        assertEquals(12.5D,loaded.getX(),0.0001D);
        assertEquals(-8.5D,loaded.getZ(),0.0001D);
        assertEquals(45,loaded.getIntervalSeconds());
        assertEquals(4,loaded.getMaxAlive());
        assertEquals(2,loaded.getMinPlayers());
        assertEquals(SpawnerDefinition.Weather.THUNDER,loaded.getWeather());
        assertEquals(SpawnerDefinition.Origin.GENERATED,loaded.getOrigin());
        assertEquals(false,loaded.isEnabled());
    }

    @Test
    public void mainSpawnerConfigPreservesUnknownKeysAndParsesConditions() throws Exception {
        String yaml = "config-version: 1\n"
                + "custom-key: keep\n"
                + "spawners:\n"
                + "  nightly:\n"
                + "    mob: corrupt-knight\n"
                + "    world: world\n"
                + "    x: 1.0\n"
                + "    y: 64.0\n"
                + "    z: 2.0\n"
                + "    radius: 6.0\n"
                + "    interval-seconds: 20\n"
                + "    max-alive: 2\n"
                + "    enabled: true\n"
                + "    conditions:\n"
                + "      min-players: 1\n"
                + "      time-min: 13000\n"
                + "      time-max: 23000\n"
                + "      weather: rain\n";
        Path file = Files.createTempFile("rpgmonster-main-spawners-",".yml");
        try {
            Files.write(file,yaml.getBytes(StandardCharsets.UTF_8));
            Set<String> mobs = new LinkedHashSet<String>(Arrays.asList("corrupt-knight"));
            SpawnerDefinition loaded = SpawnerConfigLoader.loadMain(file,mobs).get("nightly");
            assertEquals(SpawnerDefinition.Weather.RAIN,loaded.getWeather());
            assertEquals(13000L,loaded.getTimeMin());
            assertEquals(2,loaded.getMaxAlive());
            assertEquals(yaml,new String(Files.readAllBytes(file),StandardCharsets.UTF_8));
        } finally {
            Files.deleteIfExists(file);
        }
    }
    @Test(expected = org.moboxmc.MoBoxGame.Lib.Config.ConfigException.class)
    public void unknownMobReferenceIsRejected() throws Exception {
        String yaml = "config-version: 1\n"
                + "spawners:\n"
                + "  broken:\n"
                + "    mob: missing-mob\n"
                + "    world: world\n"
                + "    x: 0.0\n"
                + "    y: 64.0\n"
                + "    z: 0.0\n";
        Path file = Files.createTempFile("rpgmonster-broken-spawner-",".yml");
        try {
            Files.write(file,yaml.getBytes(StandardCharsets.UTF_8));
            SpawnerConfigLoader.loadMain(file,new LinkedHashSet<String>(Arrays.asList("corrupt-knight")));
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
