package org.moboxmc.MoBoxGame.RPGMonster.Config;

/**
 * 插件权限节点常量。
 */
public final class RPGMonsterPermissions {
    public static final String ROOT = "moboxgame.rpgmonster";
    public static final String ADMIN = ROOT + ".admin";
    public static final String HELP = ROOT + ".command.help";
    public static final String SPAWN = ROOT + ".spawn";
    public static final String SPAWNER_CREATE = ROOT + ".spawner.create";
    public static final String SPAWNER_START = ROOT + ".spawner.start";
    public static final String SPAWNER_STOP = ROOT + ".spawner.stop";
    public static final String SPAWNER_REMOVE = ROOT + ".spawner.remove";
    public static final String SPAWNER_LIST = ROOT + ".spawner.list";
    public static final String KILL_ALL = ROOT + ".killall";
    public static final String RELOAD = ROOT + ".reload";
    public static final String STATUS = ROOT + ".status";

    private RPGMonsterPermissions() {
    }
}