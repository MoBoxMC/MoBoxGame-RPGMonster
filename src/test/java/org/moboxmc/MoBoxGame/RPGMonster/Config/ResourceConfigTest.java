package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.ConfigException;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.AbilityRegistry;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class ResourceConfigTest {
    @Test
    public void globalConfigLoadsWithDocumentedDefaults() throws Exception {
        String text = resource("moboxgame/rpgmonster/config.yml");
        assertTrue(text.contains("# MoBoxGame-RPGMonster 全局配置文件"));
        Path temp = writeTemp("rpgmonster-config-",text);
        try {
            RPGMonsterSettings settings = RPGMonsterSettings.load(new YamlConfig(temp));
            assertEquals("rpgmonster-01",settings.getServerId());
            assertEquals(2000,settings.getMaxActiveMonsters());
            assertEquals(500L,settings.getMonsterTickMillis());
            assertEquals(8,settings.getSpawnerChunkAttempts());
            assertEquals(8.0D,settings.getSpawnerDefaultRadius(),0.0001D);
            assertTrue(settings.isLevelIntegrationEnabled());
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    public void defaultMobsLoadAllFieldsEquipmentDropsAndAbilities() throws Exception {
        String text = resource("moboxgame/rpgmonster/mobs.yml");
        assertTrue(text.contains("config-version: 1"));
        Path temp = writeTemp("rpgmonster-mobs-",text);
        try {
            LinkedHashMap<String,MobDefinition> mobs = MobDefinitionLoader.load(temp,
                    temp.getParent().resolve("missing-mobs-dir"));
            assertEquals(2,mobs.size());
            MobDefinition knight = mobs.get("corrupt-knight");
            assertNotNull(knight);
            assertEquals(160.0D,knight.getMaxHealth(),0.001D);
            assertEquals(9.0D,knight.getAttackDamage(),0.001D);
            assertEquals("undead",knight.getFaction());
            assertFalse(knight.isFriendlyFire());
            assertEquals(15L,knight.getKillPoints());
            assertEquals(3,knight.getDrops().size());
            assertEquals(5,knight.getEquipment().size());
            assertEquals(5,knight.getAbilities().size());
            MobDefinition skeleton = mobs.get("skeleton-guard");
            assertNotNull(skeleton);
            assertEquals(6,skeleton.getAbilities().size());
            assertEquals("ranged",skeleton.getAbilities().get(0).getType());
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    public void unknownKeysAndCommentsAreNotWrittenBack() throws Exception {
        String text = resource("moboxgame/rpgmonster/mobs.yml")
                .replace("config-version: 1","config-version: 1\ncustom-unknown-key: keep-me\n# 用户自定义注释");
        Path temp = writeTemp("rpgmonster-unknown-",text);
        try {
            MobDefinitionLoader.load(temp,temp.getParent().resolve("missing-mobs-dir"));
            assertEquals(text,new String(Files.readAllBytes(temp),StandardCharsets.UTF_8));
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    public void invalidChanceIsRejected() throws Exception {
        String text = resource("moboxgame/rpgmonster/mobs.yml").replace("chance: 0.3","chance: 1.5");
        Path temp = writeTemp("rpgmonster-invalid-",text);
        try {
            MobDefinitionLoader.load(temp,temp.getParent().resolve("missing-mobs-dir"));
            fail("expected ConfigException");
        } catch (ConfigException expected) {
            assertTrue(expected.getMessage().contains("chance"));
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    public void defaultSpawnersAndMessagesAreValid() throws Exception {
        Path spawnerTemp = writeTemp("rpgmonster-spawners-",resource("moboxgame/rpgmonster/spawners.yml"));
        try {
            Map<String,SpawnerDefinition> spawners = SpawnerConfigLoader.loadMain(spawnerTemp,
                    CollectionsHelper.set("corrupt-knight","skeleton-guard"));
            assertTrue(spawners.isEmpty());
        } finally {
            Files.deleteIfExists(spawnerTemp);
        }
        String messageText = resource("moboxgame/rpgmonster/messages.yml");
        assertTrue(messageText.contains("# MoBoxGame-RPGMonster 中文消息文件"));
        Path messagesTemp = writeTemp("rpgmonster-messages-",messageText);
        try {
            YamlConfig messages = new YamlConfig(messagesTemp);
            assertEquals("&b[墨盒次元] &r",messages.getString("prefix",""));
            assertTrue(messages.contains("command.spawner-created"));
            assertTrue(messages.contains("command.status-level-enabled"));
            assertTrue(messages.contains("display.health-bar"));
        } finally {
            Files.deleteIfExists(messagesTemp);
        }
    }

    @Test
    public void defaultMobAbilitiesUseRegisteredTypesTriggersAndSelectors() throws Exception {
        Path temp = writeTemp("rpgmonster-mobs-",resource("moboxgame/rpgmonster/mobs.yml"));
        try {
            LinkedHashMap<String,MobDefinition> mobs = MobDefinitionLoader.load(temp,
                    temp.getParent().resolve("missing-mobs-dir"));
            AbilityRegistry registry = new AbilityRegistry();
            for (MobDefinition mob : mobs.values()) {
                for (AbilityDefinition ability : mob.getAbilities()) {
                    assertNotNull(ability.getType(),registry.getAbility(ability.getType()));
                    assertNotNull(ability.getTrigger(),registry.getTrigger(ability.getTrigger()));
                    assertNotNull(ability.getTarget(),registry.getTargetSelector(ability.getTarget()));
                }
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
    @Test
    public void pluginDescriptorAndBuildFilesFollowProjectConventions() throws Exception {
        String pluginText = resource("plugin.yml");
        Path temp = writeTemp("rpgmonster-plugin-",pluginText);
        try {
            YamlConfig plugin = new YamlConfig(temp);
            assertEquals("MoBoxGame-RPGMonster",plugin.getString("name",""));
            assertEquals("org.moboxmc.MoBoxGame.RPGMonster.MoBoxGameRPGMonster",
                    plugin.getString("main",""));
            assertEquals("26.3",plugin.getString("api-version",""));
            assertTrue(plugin.getStringList("depend").contains("MoBoxGame-Lib"));
            assertTrue(plugin.getStringList("softdepend").contains("MoBoxGame-Level"));
            Map<String,Object> permissions = plugin.getSection("permissions").asMap();
            assertTrue(permissions.containsKey("moboxgame.rpgmonster.admin"));
            assertTrue(permissions.containsKey("moboxgame.rpgmonster.spawner.create"));
            assertTrue(permissions.containsKey("moboxgame.rpgmonster.killall"));
        } finally {
            Files.deleteIfExists(temp);
        }
        String pom = readText("pom.xml");
        assertTrue(pom.contains("<source>8</source>"));
        assertTrue(pom.contains("<target>8</target>"));
        assertTrue(pom.contains("<spigot.api.version>26.3-R0.1-SNAPSHOT</spigot.api.version>"));
        assertFalse(pom.contains("<artifactId>MoBoxGame-Level</artifactId>"));
        assertFalse(pom.contains("maven-shade-plugin"));
        String build = readText(".github/workflows/build.yml");
        String release = readText(".github/workflows/release.yml");
        assertTrue(build.contains("MoBoxGame-Lib"));
        assertTrue(build.contains("verify-jar.sh"));
        assertTrue(release.contains("v*"));
        assertTrue(release.contains("SHA256SUMS.txt"));
    }

    private static final class CollectionsHelper {
        private static java.util.Set<String> set(String... values) {
            return new java.util.LinkedHashSet<String>(java.util.Arrays.asList(values));
        }
    }

    private Path writeTemp(String prefix,String text) throws Exception {
        Path temp = Files.createTempFile(prefix,".yml");
        Files.write(temp,text.getBytes(StandardCharsets.UTF_8));
        return temp;
    }

    private String resource(String name) throws Exception {
        InputStream input = getClass().getClassLoader().getResourceAsStream(name);
        assertNotNull(name,input);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = input.read(buffer)) >= 0) {
            output.write(buffer,0,read);
        }
        input.close();
        return new String(output.toByteArray(),StandardCharsets.UTF_8);
    }

    private String readText(String path) throws Exception {
        return new String(Files.readAllBytes(java.nio.file.Paths.get(path)),StandardCharsets.UTF_8);
    }
}