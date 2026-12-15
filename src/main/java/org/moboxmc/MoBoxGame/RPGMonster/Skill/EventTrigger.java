package org.moboxmc.MoBoxGame.RPGMonster.Skill;

/**
 * 内置事件触发器，仅匹配指定事件名。
 */
public final class EventTrigger implements Trigger {
    private final String type;
    private final String event;

    public EventTrigger(String type,String event) {
        this.type = type;
        this.event = event;
    }

    @Override
    public String getType() {
        return type;
    }

    @Override
    public boolean shouldTrigger(TriggerContext context) {
        return context != null && event.equals(context.getEvent());
    }
}