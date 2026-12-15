package org.moboxmc.MoBoxGame.RPGMonster.Config;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class MessageResourceTest {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-zA-Z0-9_]+)\\}");

    @Test
    public void allReferencedMessageKeysExist() throws Exception {
        Path messagesPath = writeTemp("rpgmonster-messages-",resource("moboxgame/rpgmonster/messages.yml"));
        try {
            YamlConfig messages = new YamlConfig(messagesPath);
            List<String> keys = Arrays.asList(
                    "general.no-permission","general.player-only","general.unknown-command",
                    "general.reload-success","general.reload-failed",
                    "display.health-bar","display.permission-granted","display.permission-denied",
                    "command.help-header","command.help-spawn","command.help-spawner-create",
                    "command.help-spawner-control","command.help-spawner-list","command.help-killall",
                    "command.help-reload","command.help-status","command.usage","command.spawn-success",
                    "command.spawn-failed","command.spawner-created","command.spawner-exists",
                    "command.spawner-not-found","command.spawner-started","command.spawner-stopped",
                    "command.spawner-removed","command.spawner-config-note","command.spawner-list-header",
                    "command.spawner-list-entry","command.spawner-list-empty","command.killall-done",
                    "command.killall-none","command.status-header","command.status-definitions",
                    "command.status-active","command.status-spawners","command.status-level-enabled",
                    "command.status-level-disabled","command.spawner-mob-missing","command.spawner-invalid",
                    "command.spawner-state-enabled","command.spawner-state-disabled",
                    "command.spawner-origin-config","command.spawner-origin-generated");
            for (String key : keys) {
                assertTrue("missing message key: " + key,messages.contains(key));
            }
            Set<String> allowed = new HashSet<String>(Arrays.asList(
                    "command","mob","uuid","world","x","y","z","reason","id","count","mobs","total",
                    "enabled","usage","state","alive","max","origin","health","name","level"));
            Set<String> used = new HashSet<String>();
            collectPlaceholders(messages.asMap(),used);
            for (String placeholder : used) {
                assertTrue("unexpected placeholder: " + placeholder,allowed.contains(placeholder));
            }
        } finally {
            Files.deleteIfExists(messagesPath);
        }
    }

    @Test
    public void allPermissionConstantsAreDeclaredInPluginDescriptor() throws Exception {
        Path pluginPath = writeTemp("rpgmonster-plugin-",resource("plugin.yml"));
        try {
            Map<String,Object> permissions = new YamlConfig(pluginPath).getSection("permissions").asMap();
            Field[] fields = RPGMonsterPermissions.class.getDeclaredFields();
            for (Field field : fields) {
                if (Modifier.isStatic(field.getModifiers()) && field.getType() == String.class
                        && !"ROOT".equals(field.getName())) {
                    field.setAccessible(true);
                    String node = (String) field.get(null);
                    assertNotNull(node);
                    assertTrue("permission missing from plugin.yml: " + node,
                            permissions.containsKey(node));
                }
            }
        } finally {
            Files.deleteIfExists(pluginPath);
        }
    }

    private void collectPlaceholders(Object value,Set<String> result) {
        if (value instanceof Map) {
            for (Object child : ((Map<?,?>) value).values()) {
                collectPlaceholders(child,result);
            }
        } else if (value instanceof List) {
            for (Object child : (List<?>) value) {
                collectPlaceholders(child,result);
            }
        } else if (value != null) {
            Matcher matcher = PLACEHOLDER.matcher(String.valueOf(value));
            while (matcher.find()) {
                result.add(matcher.group(1));
            }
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
}