package org.moboxmc.MoBoxGame.RPGMonster.Integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Platform.LibScheduler;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 可选 MoBoxGame-Level 积分接入。
 *
 * 通过 ServicesManager 和反射调用公开 API，不声明编译期硬依赖。
 */
public final class LevelPointService {
    private static final String PLUGIN_NAME = "MoBoxGame-Level";
    private static final String API_CLASS = "org.moboxmc.MoBoxGame.Level.API.MoBoxGameLevelApi";

    private final LibLogger logger;
    private final LibScheduler scheduler;
    private final AtomicBoolean warned = new AtomicBoolean(false);
    private volatile boolean enabled;
    private volatile boolean available;
    private volatile Object service;
    private volatile Method changePointsMethod;

    public LevelPointService(LibLogger logger,LibScheduler scheduler,boolean enabled) {
        this.logger = logger;
        this.scheduler = scheduler;
        this.enabled = enabled;
        initialize();
    }

    public void reload(boolean integrationEnabled) {
        this.enabled = integrationEnabled;
        this.warned.set(false);
        initialize();
    }

    private void initialize() {
        this.available = false;
        this.service = null;
        this.changePointsMethod = null;
        if (!enabled) {
            return;
        }
        Plugin levelPlugin = Bukkit.getPluginManager().getPlugin(PLUGIN_NAME);
        if (levelPlugin == null || !levelPlugin.isEnabled()) {
            return;
        }
        try {
            Class<?> apiClass = Class.forName(API_CLASS,true,levelPlugin.getClass().getClassLoader());
            Object loadedService = Bukkit.getServicesManager().load(apiClass);
            if (loadedService == null) {
                logger.debug("MoBoxGame-Level 已加载但尚未注册积分 API 服务，积分接入暂不可用");
                return;
            }
            Method method = apiClass.getMethod("changePoints",UUID.class,String.class,long.class,
                    String.class,String.class,String.class);
            this.service = loadedService;
            this.changePointsMethod = method;
            this.available = true;
            logger.info("已接入 MoBoxGame-Level 积分 API");
        } catch (Throwable throwable) {
            logger.debug("初始化 MoBoxGame-Level 积分接入失败：" + throwable.getClass().getSimpleName());
        }
    }

    public boolean isAvailable() {
        return enabled && available;
    }

    public void awardKill(Player killer,UUID monsterUniqueId,String mobId,long points) {
        if (!isAvailable() || killer == null || monsterUniqueId == null || points <= 0L) {
            return;
        }
        final UUID playerId = killer.getUniqueId();
        final String playerName = killer.getName();
        final Object apiService = this.service;
        final Method method = this.changePointsMethod;
        if (apiService == null || method == null) {
            return;
        }
        final String transactionKey = "rpgmonster-kill:" + monsterUniqueId;
        final String reason = "RPGMonster 击杀 " + mobId;
        scheduler.runAsync(new Runnable() {
            @Override
            public void run() {
                try {
                    method.invoke(apiService,playerId,playerName,Long.valueOf(points),transactionKey,
                            reason,"MoBoxGame-RPGMonster");
                } catch (InvocationTargetException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    logFailure(cause);
                } catch (Throwable throwable) {
                    logFailure(throwable);
                }
            }
        });
    }

    private void logFailure(Throwable throwable) {
        if (warned.compareAndSet(false,true)) {
            logger.warn("写入 MoBoxGame-Level 击杀积分失败，后续同类错误仅输出调试日志："
                    + throwable.getClass().getSimpleName());
        }
        logger.debug("MoBoxGame-Level 积分写入异常：" + throwable.getMessage());
    }
}