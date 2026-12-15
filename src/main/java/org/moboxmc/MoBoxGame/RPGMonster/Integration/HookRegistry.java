package org.moboxmc.MoBoxGame.RPGMonster.Integration;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.RPGMonster.API.MonsterInfo;
import org.moboxmc.MoBoxGame.RPGMonster.API.RPGMonsterHook;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 外部可选钩子注册表。第三方回调异常不会影响怪物主流程。
 */
public final class HookRegistry {
    private final List<RPGMonsterHook> hooks = new CopyOnWriteArrayList<RPGMonsterHook>();
    private final LibLogger logger;

    public HookRegistry(LibLogger logger) {
        this.logger = logger;
    }

    public void register(RPGMonsterHook hook) {
        if (hook == null) {
            throw new IllegalArgumentException("怪物钩子不能为空");
        }
        if (hook.getName() == null || hook.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("怪物钩子名称不能为空");
        }
        for (int i = 0; i < hooks.size(); i++) {
            if (hook.getName().equalsIgnoreCase(hooks.get(i).getName())) {
                hooks.set(i,hook);
                return;
            }
        }
        hooks.add(hook);
    }

    public void unregister(RPGMonsterHook hook) {
        if (hook != null) {
            hooks.remove(hook);
        }
    }

    public int size() {
        return hooks.size();
    }

    public void notifySpawn(MonsterInfo monster,Location location) {
        for (int i = 0; i < hooks.size(); i++) {
            RPGMonsterHook hook = hooks.get(i);
            try {
                hook.onMonsterSpawn(monster,location == null ? null : location.clone());
            } catch (Throwable throwable) {
                logger.error("外部怪物钩子执行失败：" + hook.getName() + "/onMonsterSpawn",throwable);
            }
        }
    }

    public void notifyDamage(MonsterInfo monster,Entity attacker,double amount) {
        for (int i = 0; i < hooks.size(); i++) {
            RPGMonsterHook hook = hooks.get(i);
            try {
                hook.onMonsterDamage(monster,attacker,amount);
            } catch (Throwable throwable) {
                logger.error("外部怪物钩子执行失败：" + hook.getName() + "/onMonsterDamage",throwable);
            }
        }
    }

    public void notifyDeath(MonsterInfo monster,Entity killer) {
        for (int i = 0; i < hooks.size(); i++) {
            RPGMonsterHook hook = hooks.get(i);
            try {
                hook.onMonsterDeath(monster,killer);
            } catch (Throwable throwable) {
                logger.error("外部怪物钩子执行失败：" + hook.getName() + "/onMonsterDeath",throwable);
            }
        }
    }

    public void notifyRemove(MonsterInfo monster,String reason) {
        for (int i = 0; i < hooks.size(); i++) {
            RPGMonsterHook hook = hooks.get(i);
            try {
                hook.onMonsterRemove(monster,reason);
            } catch (Throwable throwable) {
                logger.error("外部怪物钩子执行失败：" + hook.getName() + "/onMonsterRemove",throwable);
            }
        }
    }
}