package org.moboxmc.MoBoxGame.RPGMonster.Monster;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 记录最近一次由图鉴怪物造成的伤害来源，用于触发击杀技能。
 */
final class DamageTracker {
    private final ConcurrentMap<UUID,Record> records = new ConcurrentHashMap<UUID,Record>();

    void record(UUID victimId,UUID attackerMonsterId,long nowMillis) {
        if (victimId == null || attackerMonsterId == null) {
            return;
        }
        records.put(victimId,new Record(attackerMonsterId,nowMillis + 10000L));
    }

    UUID consume(UUID victimId,long nowMillis) {
        if (victimId == null) {
            return null;
        }
        Record record = records.remove(victimId);
        if (record == null || record.expiresAtMillis < nowMillis) {
            return null;
        }
        return record.attackerMonsterId;
    }

    void clearVictim(UUID victimId) {
        if (victimId != null) {
            records.remove(victimId);
        }
    }

    void clear() {
        records.clear();
    }

    private static final class Record {
        private final UUID attackerMonsterId;
        private final long expiresAtMillis;

        private Record(UUID attackerMonsterId,long expiresAtMillis) {
            this.attackerMonsterId = attackerMonsterId;
            this.expiresAtMillis = expiresAtMillis;
        }
    }
}