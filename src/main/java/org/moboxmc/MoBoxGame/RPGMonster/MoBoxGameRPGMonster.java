package org.moboxmc.MoBoxGame.RPGMonster;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Config.ConfigException;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Message.YamlMessageService;
import org.moboxmc.MoBoxGame.Lib.Spigot.SpigotPlatformAdapter;
import org.moboxmc.MoBoxGame.RPGMonster.API.RPGMonsterApi;
import org.moboxmc.MoBoxGame.RPGMonster.API.RPGMonsterApiService;
import org.moboxmc.MoBoxGame.RPGMonster.Command.RPGMonsterCommand;
import org.moboxmc.MoBoxGame.RPGMonster.Config.GeneratedSpawnerStore;
import org.moboxmc.MoBoxGame.RPGMonster.Config.MobDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.Config.MobDefinitionLoader;
import org.moboxmc.MoBoxGame.RPGMonster.Config.RPGMonsterSettings;
import org.moboxmc.MoBoxGame.RPGMonster.Config.SpawnerConfigLoader;
import org.moboxmc.MoBoxGame.RPGMonster.Config.SpawnerDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.Integration.HookRegistry;
import org.moboxmc.MoBoxGame.RPGMonster.Integration.LevelPointService;
import org.moboxmc.MoBoxGame.RPGMonster.Listener.MonsterListener;
import org.moboxmc.MoBoxGame.RPGMonster.Monster.MonsterManager;
import org.moboxmc.MoBoxGame.RPGMonster.Monster.SpawnerService;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.AbilityEngine;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.AbilityRegistry;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;

/**
 * MoBoxGame-RPGMonster 插件入口与组合根。
 */
public final class MoBoxGameRPGMonster extends JavaPlugin {
    private static final String CONFIG_RESOURCE = "moboxgame/rpgmonster/config.yml";
    private static final String MESSAGES_RESOURCE = "moboxgame/rpgmonster/messages.yml";
    private static final String MOBS_RESOURCE = "moboxgame/rpgmonster/mobs.yml";
    private static final String SPAWNERS_RESOURCE = "moboxgame/rpgmonster/spawners.yml";

    private YamlConfigService configService;
    private SpigotPlatformAdapter platform;
    private GeneratedSpawnerStore generatedStore;
    private HookRegistry hookRegistry;
    private AbilityRegistry abilityRegistry;
    private AbilityEngine abilityEngine;
    private LevelPointService levelPointService;
    private MonsterManager monsterManager;
    private SpawnerService spawnerService;
    private RPGMonsterApi apiService;
    private volatile RPGMonsterSettings settings;
    private volatile MessageService messages;

    @Override
    public void onEnable() {
        try {
            LibApi lib = Bukkit.getServicesManager().load(LibApi.class);
            if (lib == null || !lib.isStarted()) {
                throw new IllegalStateException("MoBoxGame-Lib 共享插件未提供已启动的 LibApi");
            }
            prepareLocalTemplates();
            Path dataDirectory = getDataFolder().toPath().toAbsolutePath().normalize();
            configService = new YamlConfigService(dataDirectory,CONFIG_RESOURCE,MESSAGES_RESOURCE);
            settings = RPGMonsterSettings.load(configService.getConfig());
            messages = new YamlMessageService(configService.getMessages());
            platform = new SpigotPlatformAdapter(this,settings.getServerId());
            platform.getLogger().setDebug(configService.getConfig().getBoolean("debug",false));

            Map<String,MobDefinition> definitions = loadDefinitions(dataDirectory);
            Map<String,SpawnerDefinition> spawners = loadSpawners(dataDirectory,definitions);

            hookRegistry = new HookRegistry(platform.getLogger());
            abilityRegistry = new AbilityRegistry();
            abilityEngine = new AbilityEngine(abilityRegistry,platform.getLogger());
            levelPointService = new LevelPointService(platform.getLogger(),platform.getScheduler(),
                    settings.isLevelIntegrationEnabled());
            monsterManager = new MonsterManager(this,platform,settings,definitions,abilityEngine,
                    hookRegistry,messages,levelPointService);
            apiService = new RPGMonsterApiService(monsterManager,abilityRegistry,hookRegistry);
            monsterManager.setApi(apiService);
            abilityEngine.setRuntime(apiService,monsterManager);
            spawnerService = new SpawnerService(platform.getLogger(),platform.getScheduler(),settings,
                    monsterManager,generatedStore,spawners);

            RPGMonsterCommand command = new RPGMonsterCommand(this);
            PluginCommand pluginCommand = getCommand("rpgmonster");
            if (pluginCommand == null) {
                throw new IllegalStateException("plugin.yml 缺少 rpgmonster 命令");
            }
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
            getServer().getPluginManager().registerEvents(new MonsterListener(monsterManager),this);
            getServer().getServicesManager().register(RPGMonsterApi.class,apiService,this,ServicePriority.Normal);
            monsterManager.start();
            spawnerService.start();
            platform.getLogger().info("MoBoxGame-RPGMonster 已启用，怪物定义 " + definitions.size()
                    + "，刷怪点 " + spawners.size() + "，公开 API " + RPGMonsterApi.API_VERSION);
        } catch (Throwable throwable) {
            if (platform != null) {
                platform.getLogger().error("MoBoxGame-RPGMonster 初始化失败",throwable);
            } else {
                getLogger().log(Level.SEVERE,"MoBoxGame-RPGMonster 初始化失败",throwable);
            }
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (spawnerService != null) {
            spawnerService.shutdown();
            spawnerService = null;
        }
        if (monsterManager != null) {
            monsterManager.shutdown();
            monsterManager = null;
        }
        if (platform != null) {
            platform.getScheduler().cancelAll();
        }
        getServer().getServicesManager().unregisterAll(this);
    }

    /**
     * 管理员热重载。配置、消息、怪物、刷怪点与积分开关整体校验后替换。
     */
    public boolean reloadPluginConfig() {
        if (configService == null || platform == null) {
            return false;
        }
        try {
            configService.reload();
            MessageService loadedMessages = new YamlMessageService(configService.getMessages());
            RPGMonsterSettings loadedSettings = RPGMonsterSettings.load(configService.getConfig());
            if (!settings.getServerId().equals(loadedSettings.getServerId())) {
                platform.getLogger().warn("server-id 变更需要重启服务器，本次重载已取消");
                return false;
            }
            Path dataDirectory = getDataFolder().toPath().toAbsolutePath().normalize();
            Map<String,MobDefinition> definitions = loadDefinitions(dataDirectory);
            Map<String,SpawnerDefinition> spawners = loadSpawners(dataDirectory,definitions);

            settings = loadedSettings;
            messages = loadedMessages;
            platform.getLogger().setDebug(configService.getConfig().getBoolean("debug",false));
            levelPointService.reload(settings.isLevelIntegrationEnabled());
            monsterManager.updateMessages(messages);
            monsterManager.reload(settings,definitions);
            spawnerService.reload(settings,spawners);
            platform.getLogger().info("MoBoxGame-RPGMonster 配置已重新加载，怪物定义 "
                    + definitions.size() + "，刷怪点 " + spawners.size());
            return true;
        } catch (Exception exception) {
            platform.getLogger().error("MoBoxGame-RPGMonster 重载配置失败",exception);
            return false;
        }
    }

    private Map<String,MobDefinition> loadDefinitions(Path dataDirectory) {
        return MobDefinitionLoader.load(dataDirectory.resolve("mobs.yml"),dataDirectory.resolve("mobs"));
    }

    private Map<String,SpawnerDefinition> loadSpawners(Path dataDirectory,
                                                       Map<String,MobDefinition> definitions) {
        Map<String,SpawnerDefinition> mainSpawners = SpawnerConfigLoader.loadMain(
                dataDirectory.resolve("spawners.yml"),definitions.keySet());
        generatedStore = new GeneratedSpawnerStore(dataDirectory.resolve("generated-spawners.yml"));
        Map<String,SpawnerDefinition> generated = generatedStore.load(definitions.keySet());
        Map<String,SpawnerDefinition> merged = new LinkedHashMap<String,SpawnerDefinition>();
        merged.putAll(generated);
        merged.putAll(mainSpawners);
        return merged;
    }

    private void prepareLocalTemplates() throws IOException {
        Path dataDirectory = getDataFolder().toPath().toAbsolutePath().normalize();
        Files.createDirectories(dataDirectory);
        Path configPath = dataDirectory.resolve("config.yml");
        copyIfMissing(configPath,CONFIG_RESOURCE);
        YamlConfig localConfig = new YamlConfig(configPath);
        String messagesFile = localConfig.getString("messages.file","messages.yml");
        Path messagesPath = dataDirectory.resolve(messagesFile).normalize();
        if (!messagesPath.startsWith(dataDirectory)) {
            throw new ConfigException("消息文件必须位于插件数据目录内：" + messagesFile);
        }
        copyIfMissing(messagesPath,MESSAGES_RESOURCE);
        copyIfMissing(dataDirectory.resolve("mobs.yml"),MOBS_RESOURCE);
        copyIfMissing(dataDirectory.resolve("spawners.yml"),SPAWNERS_RESOURCE);
        Files.createDirectories(dataDirectory.resolve("mobs"));
    }

    private void copyIfMissing(Path target,String resourcePath) throws IOException {
        if (Files.exists(target)) {
            return;
        }
        InputStream input = getResource(resourcePath);
        if (input == null) {
            throw new IOException("找不到插件资源：" + resourcePath);
        }
        Path parent = target.toAbsolutePath().normalize().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try {
            Files.copy(input,target,StandardCopyOption.REPLACE_EXISTING);
        } finally {
            input.close();
        }
    }

    public MessageService getMessages() {
        return messages;
    }

    public RPGMonsterSettings getRpgMonsterSettings() {
        return settings;
    }

    public MonsterManager getMonsterManager() {
        return monsterManager;
    }

    public SpawnerService getSpawnerService() {
        return spawnerService;
    }

    public LevelPointService getLevelPointService() {
        return levelPointService;
    }

    public RPGMonsterApi getApiService() {
        return apiService;
    }

    public AbilityRegistry getAbilityRegistry() {
        return abilityRegistry;
    }
}