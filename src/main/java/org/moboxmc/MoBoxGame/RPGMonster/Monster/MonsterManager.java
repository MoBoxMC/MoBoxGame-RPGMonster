package org.moboxmc.MoBoxGame.RPGMonster.Monster;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Platform.LibScheduler;
import org.moboxmc.MoBoxGame.Lib.Platform.LibTask;
import org.moboxmc.MoBoxGame.Lib.Platform.PlatformAdapter;
import org.moboxmc.MoBoxGame.RPGMonster.API.MonsterInfo;
import org.moboxmc.MoBoxGame.RPGMonster.API.MonsterSpawnResult;
import org.moboxmc.MoBoxGame.RPGMonster.API.MonsterSpawnStatus;
import org.moboxmc.MoBoxGame.RPGMonster.API.RPGMonsterApi;
import org.moboxmc.MoBoxGame.RPGMonster.Config.DropDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.Config.MobDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.Config.RPGMonsterSettings;
import org.moboxmc.MoBoxGame.RPGMonster.Config.SpawnerDefinition;
import org.moboxmc.MoBoxGame.RPGMonster.Integration.HookRegistry;
import org.moboxmc.MoBoxGame.RPGMonster.Integration.LevelPointService;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.AbilityEngine;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.AbilitySupport;
import org.moboxmc.MoBoxGame.RPGMonster.Skill.MonsterSpawnGateway;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
 * 自定义怪物实例管理器：生成、恢复、AI、技能触发、掉落与清理。
 */
public final class MonsterManager implements MonsterSpawnGateway {
    private final Plugin plugin;
    private final LibLogger logger;
    private final LibScheduler scheduler;
    private final AbilityEngine abilityEngine;
    private final HookRegistry hooks;
    private final LevelPointService levelPoints;
    private final MonsterKeys keys;
    private final MonsterEntityConfigurator entityConfigurator;
    private final MonsterDisplayService display;
    private final DamageTracker damageTracker = new DamageTracker();
    private final ConcurrentMap<UUID,MonsterInstance> instances =
            new ConcurrentHashMap<UUID,MonsterInstance>();
    private volatile RPGMonsterSettings settings;
    private volatile Map<String,MobDefinition> definitions;
    private volatile RPGMonsterApi api;
    private LibTask tickTask;

    public MonsterManager(Plugin plugin,PlatformAdapter platform,RPGMonsterSettings settings,
                          Map<String,MobDefinition> definitions,AbilityEngine abilityEngine,
                          HookRegistry hooks,MessageService messages,LevelPointService levelPoints) {
        this.plugin = plugin;
        this.logger = platform.getLogger();
        this.scheduler = platform.getScheduler();
        this.settings = settings;
        this.definitions = copyDefinitions(definitions);
        this.abilityEngine = abilityEngine;
        this.hooks = hooks;
        this.levelPoints = levelPoints;
        this.keys = new MonsterKeys(plugin);
        this.entityConfigurator = new MonsterEntityConfigurator(keys);
        this.display = new MonsterDisplayService(messages);
    }

    public void updateMessages(MessageService messages) {
        display.setMessages(messages);
    }

    public void setApi(RPGMonsterApi api) {
        this.api = api;
    }

    public void start() {
        scanLoadedEntities();
        scheduleTick();
    }

    private void scheduleTick() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        long period = settings.getMonsterTickMillis();
        tickTask = scheduler.runSyncTimer(new Runnable() {
            @Override
            public void run() {
                tick();
            }
        },period,period);
    }

    public void shutdown() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        instances.clear();
        damageTracker.clear();
        abilityEngine.clearAll();
    }

    public void reload(RPGMonsterSettings newSettings,Map<String,MobDefinition> newDefinitions) {
        Map<String,MobDefinition> copied = copyDefinitions(newDefinitions);
        long previousTickMillis = this.settings.getMonsterTickMillis();
        this.settings = newSettings;
        this.definitions = copied;
        List<UUID> removeIds = new ArrayList<UUID>();
        for (MonsterInstance instance : instances.values()) {
            if (!copied.containsKey(instance.getMobId())) {
                removeIds.add(instance.getUniqueId());
            }
        }
        for (int i = 0; i < removeIds.size(); i++) {
            removeMonster(removeIds.get(i),"CONFIG_REMOVED");
        }
        for (MonsterInstance instance : instances.values()) {
            Entity raw = Bukkit.getEntity(instance.getUniqueId());
            MobDefinition definition = copied.get(instance.getMobId());
            if (raw instanceof LivingEntity && definition != null) {
                display.updateName((LivingEntity) raw,instance,definition,newSettings);
                instance.setNextAiAtMillis(0L);
                instance.setNextNameAtMillis(0L);
            }
        }
        if (previousTickMillis != newSettings.getMonsterTickMillis()) {
            scheduleTick();
        }
    }

    public RPGMonsterSettings getSettings() {
        return settings;
    }

    public MobDefinition getDefinition(String mobId) {
        return mobId == null ? null : definitions.get(mobId.trim().toLowerCase(Locale.ROOT));
    }

    public Set<String> getDefinitionIds() {
        return Collections.unmodifiableSet(new LinkedHashSet<String>(definitions.keySet()));
    }

    public MonsterSpawnResult spawnMonster(String mobId,Location location,String source,String spawnerId,
                                           String factionOverride,int levelOverride,UUID summonerId,
                                           boolean loadChunk) {
        String normalizedMobId = mobId == null ? "" : mobId.trim().toLowerCase(Locale.ROOT);
        final MobDefinition definition = definitions.get(normalizedMobId);
        if (definition == null) {
            return MonsterSpawnResult.failure(MonsterSpawnStatus.UNKNOWN_MOB);
        }
        if (location == null || location.getWorld() == null) {
            return MonsterSpawnResult.failure(MonsterSpawnStatus.INVALID_LOCATION);
        }
        World world = location.getWorld();
        if (Bukkit.getWorld(world.getName()) == null) {
            return MonsterSpawnResult.failure(MonsterSpawnStatus.WORLD_UNAVAILABLE);
        }
        if (instances.size() >= settings.getMaxActiveMonsters()) {
            return MonsterSpawnResult.failure(MonsterSpawnStatus.LIMIT_REACHED);
        }
        int chunkX = location.getBlockX() >> 4;
        int chunkZ = location.getBlockZ() >> 4;
        if (!world.isChunkLoaded(chunkX,chunkZ)) {
            if (!loadChunk) {
                return MonsterSpawnResult.failure(MonsterSpawnStatus.CHUNK_NOT_LOADED);
            }
            if (!world.loadChunk(chunkX,chunkZ,true)) {
                return MonsterSpawnResult.failure(MonsterSpawnStatus.CHUNK_NOT_LOADED);
            }
        }
        EntityType entityType = definition.getEntityType();
        Class<? extends Entity> entityClass = entityType.getEntityClass();
        if (entityClass == null || !LivingEntity.class.isAssignableFrom(entityClass)) {
            return MonsterSpawnResult.failure(MonsterSpawnStatus.FAILED);
        }
        LivingEntity entity;
        try {
            @SuppressWarnings("unchecked")
            Class<? extends LivingEntity> livingClass = (Class<? extends LivingEntity>) entityClass;
            entity = world.spawn(location,livingClass,CreatureSpawnEvent.SpawnReason.CUSTOM,true,
                    new Consumer<LivingEntity>() {
                        @Override
                        public void accept(LivingEntity ignored) {
                            //属性、装备、PDC 与名牌在实体生成后统一配置
                        }
                    });
        } catch (RuntimeException exception) {
            logger.debug("生成自定义怪物失败：" + normalizedMobId + " - " + exception.getMessage());
            return MonsterSpawnResult.failure(MonsterSpawnStatus.FAILED);
        }
        if (entity == null) {
            return MonsterSpawnResult.failure(MonsterSpawnStatus.FAILED);
        }
        long now = System.currentTimeMillis();
        String resolvedFaction = factionOverride == null || factionOverride.trim().isEmpty()
                ? definition.getFaction() : factionOverride.trim();
        int resolvedLevel = levelOverride > 0 ? levelOverride : definition.getLevel();
        String resolvedSource = source == null || source.trim().isEmpty() ? "API" : source.trim();
        String resolvedSpawner = spawnerId == null || spawnerId.trim().isEmpty() ? null : spawnerId.trim();
        MonsterInstance instance = new MonsterInstance(entity.getUniqueId(),definition.getId(),
                resolvedFaction,resolvedSource,resolvedSpawner,summonerId,resolvedLevel,now);
        instance.setNextAiAtMillis(now);
        instance.setNextNameAtMillis(now);
        try {
            entityConfigurator.configure(entity,instance,definition);
            instances.put(entity.getUniqueId(),instance);
            display.updateName(entity,instance,definition,settings);
        } catch (RuntimeException exception) {
            instances.remove(entity.getUniqueId());
            abilityEngine.clear(entity.getUniqueId());
            if (entity.isValid() && !entity.isDead()) {
                entity.remove();
            }
            logger.debug("配置自定义怪物失败：" + normalizedMobId + " - " + exception.getMessage());
            return MonsterSpawnResult.failure(MonsterSpawnStatus.FAILED);
        }
        MonsterInfo info = toInfo(instance,entity);
        hooks.notifySpawn(info,entity.getLocation());
        abilityEngine.fire(entity.getUniqueId(),entity,info,definition,"spawn",null);
        return MonsterSpawnResult.success(entity.getUniqueId());
    }

    public MonsterSpawnResult spawnFromSpawner(SpawnerDefinition spawner,Location location) {
        return spawnMonster(spawner.getMobId(),location,"SPAWNER",spawner.getId(),null,-1,null,false);
    }

    @Override
    public boolean summonMonster(String mobId,Location location,String faction,int level,UUID summonerId) {
        return spawnMonster(mobId,location,"SUMMON",null,faction,level,summonerId,false).isSuccess();
    }

    public void scanLoadedEntities() {
        List<World> worlds = Bukkit.getWorlds();
        for (int i = 0; i < worlds.size(); i++) {
            List<Entity> entities = worlds.get(i).getEntities();
            for (int j = 0; j < entities.size(); j++) {
                Entity entity = entities.get(j);
                if (entity instanceof LivingEntity) {
                    restoreEntity((LivingEntity) entity);
                }
            }
        }
    }

    public void restoreEntity(LivingEntity entity) {
        if (entity == null || entity.isDead() || !entity.isValid()
                || instances.containsKey(entity.getUniqueId())) {
            return;
        }
        PersistentDataContainer container = entity.getPersistentDataContainer();
        String mobId = container.get(keys.mobId,PersistentDataType.STRING);
        if (mobId == null) {
            return;
        }
        MobDefinition definition = definitions.get(mobId);
        if (definition == null) {
            return;
        }
        String faction = container.get(keys.faction,PersistentDataType.STRING);
        if (faction == null || faction.trim().isEmpty()) {
            faction = definition.getFaction();
        }
        String source = container.get(keys.source,PersistentDataType.STRING);
        if (source == null || source.trim().isEmpty()) {
            source = "RESTORED";
        }
        String spawnerId = container.get(keys.spawnerId,PersistentDataType.STRING);
        UUID summonerId = parseUuid(container.get(keys.summonerId,PersistentDataType.STRING));
        Integer levelValue = container.get(keys.level,PersistentDataType.INTEGER);
        int level = levelValue == null ? definition.getLevel() : levelValue.intValue();
        long now = System.currentTimeMillis();
        MonsterInstance instance = new MonsterInstance(entity.getUniqueId(),mobId,faction,source,
                spawnerId,summonerId,level,now);
        instance.setNextAiAtMillis(now);
        instance.setNextNameAtMillis(now);
        if (instances.putIfAbsent(entity.getUniqueId(),instance) == null) {
            display.updateName(entity,instance,definition,settings);
        }
    }

    public boolean isCustomMonster(Entity entity) {
        if (entity == null) {
            return false;
        }
        return instances.containsKey(entity.getUniqueId()) || isMarked(entity);
    }

    private boolean isMarked(Entity entity) {
        return entity != null && entity.getPersistentDataContainer().has(keys.mobId,PersistentDataType.STRING);
    }

    public void unloadInstance(UUID uniqueId) {
        if (uniqueId == null) {
            return;
        }
        instances.remove(uniqueId);
        abilityEngine.clear(uniqueId);
    }

    public void recordMonsterDamage(Entity victim,MonsterInstance attacker,long nowMillis) {
        if (victim != null && attacker != null) {
            damageTracker.record(victim.getUniqueId(),attacker.getUniqueId(),nowMillis);
        }
    }

    public void clearMonsterAttacker(Entity victim) {
        if (victim != null) {
            damageTracker.clearVictim(victim.getUniqueId());
        }
    }

    public MonsterInstance consumeMonsterAttacker(Entity victim,long nowMillis) {
        if (victim == null) {
            return null;
        }
        UUID attackerId = damageTracker.consume(victim.getUniqueId(),nowMillis);
        return attackerId == null ? null : instances.get(attackerId);
    }
    public MonsterInstance getInstance(Entity entity) {
        return entity == null ? null : instances.get(entity.getUniqueId());
    }

    public MonsterInfo getMonster(Entity entity) {
        if (entity == null) {
            return null;
        }
        MonsterInstance instance = instances.get(entity.getUniqueId());
        if (instance != null) {
            return entity instanceof LivingEntity ? toInfo(instance,(LivingEntity) entity)
                    : snapshotWithoutEntity(instance);
        }
        if (entity instanceof LivingEntity && isMarked(entity)) {
            return infoFromPersistentData((LivingEntity) entity);
        }
        return null;
    }

    public MonsterInfo getMonster(UUID uniqueId) {
        if (uniqueId == null) {
            return null;
        }
        MonsterInstance instance = instances.get(uniqueId);
        Entity entity = Bukkit.getEntity(uniqueId);
        if (instance != null) {
            return entity instanceof LivingEntity ? toInfo(instance,(LivingEntity) entity)
                    : snapshotWithoutEntity(instance);
        }
        if (entity instanceof LivingEntity && isMarked(entity)) {
            return infoFromPersistentData((LivingEntity) entity);
        }
        return null;
    }

    public List<MonsterInfo> getMonsters() {
        List<MonsterInfo> result = new ArrayList<MonsterInfo>();
        for (MonsterInstance instance : instances.values()) {
            Entity entity = Bukkit.getEntity(instance.getUniqueId());
            result.add(entity instanceof LivingEntity ? toInfo(instance,(LivingEntity) entity)
                    : snapshotWithoutEntity(instance));
        }
        return result;
    }

    public List<MonsterInfo> getMonsters(String mobId) {
        String normalized = mobId == null ? "" : mobId.trim().toLowerCase(Locale.ROOT);
        List<MonsterInfo> result = new ArrayList<MonsterInfo>();
        for (MonsterInstance instance : instances.values()) {
            if (normalized.equals(instance.getMobId())) {
                Entity entity = Bukkit.getEntity(instance.getUniqueId());
                result.add(entity instanceof LivingEntity ? toInfo(instance,(LivingEntity) entity)
                        : snapshotWithoutEntity(instance));
            }
        }
        return result;
    }

    public int getActiveCount() {
        return instances.size();
    }

    public int countBySpawner(String spawnerId) {
        if (spawnerId == null) {
            return 0;
        }
        int count = 0;
        for (MonsterInstance instance : instances.values()) {
            if ("SPAWNER".equals(instance.getSource()) && spawnerId.equals(instance.getSpawnerId())) {
                count++;
            }
        }
        return count;
    }

    public boolean removeMonster(UUID uniqueId,String reason) {
        if (uniqueId == null) {
            return false;
        }
        String safeReason = reason == null ? "REMOVED" : reason;
        MonsterInstance instance = instances.remove(uniqueId);
        Entity entity = Bukkit.getEntity(uniqueId);
        if (instance == null) {
            if (!(entity instanceof LivingEntity) || !isMarked(entity)) {
                return false;
            }
            MonsterInfo info = infoFromPersistentData((LivingEntity) entity);
            abilityEngine.clear(uniqueId);
            if (!entity.isDead()) {
                entity.remove();
            }
            hooks.notifyRemove(info,safeReason);
            return true;
        }
        MonsterInfo info = entity instanceof LivingEntity
                ? toInfo(instance,(LivingEntity) entity) : snapshotWithoutEntity(instance);
        instance.markDead();
        abilityEngine.clear(uniqueId);
        if (entity != null && entity.isValid() && !entity.isDead()) {
            entity.remove();
        }
        hooks.notifyRemove(info,safeReason);
        return true;
    }

    public int removeAll(String mobId) {
        String normalized = mobId == null || mobId.trim().isEmpty()
                ? null : mobId.trim().toLowerCase(Locale.ROOT);
        Set<UUID> targetIds = new LinkedHashSet<UUID>();
        for (MonsterInstance instance : instances.values()) {
            if (normalized == null || normalized.equals(instance.getMobId())) {
                targetIds.add(instance.getUniqueId());
            }
        }
        List<World> worlds = Bukkit.getWorlds();
        for (int i = 0; i < worlds.size(); i++) {
            List<Entity> entities = worlds.get(i).getEntities();
            for (int j = 0; j < entities.size(); j++) {
                Entity entity = entities.get(j);
                if (!isMarked(entity)) {
                    continue;
                }
                String entityMobId = entity.getPersistentDataContainer().get(keys.mobId,
                        PersistentDataType.STRING);
                if (normalized == null || normalized.equals(entityMobId)) {
                    targetIds.add(entity.getUniqueId());
                }
            }
        }
        int removed = 0;
        for (UUID uniqueId : targetIds) {
            if (removeMonster(uniqueId,"KILL_ALL")) {
                removed++;
            }
        }
        return removed;
    }

    public boolean shouldCancelFriendlyFire(MonsterInstance attacker,LivingEntity victim) {
        if (attacker == null || victim == null) {
            return false;
        }
        if (attacker.getSummonerId() != null && attacker.getSummonerId().equals(victim.getUniqueId())) {
            return true;
        }
        MonsterInstance victimInstance = instances.get(victim.getUniqueId());
        if (victimInstance == null || !attacker.getFaction().equalsIgnoreCase(victimInstance.getFaction())) {
            return false;
        }
        MobDefinition attackerDefinition = definitions.get(attacker.getMobId());
        return attackerDefinition == null || !attackerDefinition.isFriendlyFire();
    }

    public void onMonsterDamaged(MonsterInstance instance,Entity attacker,double amount) {
        if (instance == null) {
            return;
        }
        MonsterInstance current = instances.get(instance.getUniqueId());
        if (current == null) {
            return;
        }
        MobDefinition definition = definitions.get(current.getMobId());
        Entity raw = Bukkit.getEntity(current.getUniqueId());
        if (definition == null || !(raw instanceof LivingEntity)) {
            return;
        }
        LivingEntity entity = (LivingEntity) raw;
        display.updateName(entity,current,definition,settings);
        MonsterInfo info = toInfo(current,entity);
        hooks.notifyDamage(info,attacker,amount);
        abilityEngine.fire(current.getUniqueId(),entity,info,definition,"health-phase",null);
    }

    public void onMonsterAttack(MonsterInstance attacker,LivingEntity victim,boolean abilityProjectile) {
        if (attacker == null || victim == null || abilityProjectile) {
            return;
        }
        MonsterInstance current = instances.get(attacker.getUniqueId());
        if (current == null) {
            return;
        }
        MobDefinition definition = definitions.get(current.getMobId());
        Entity raw = Bukkit.getEntity(current.getUniqueId());
        if (definition != null && raw instanceof LivingEntity) {
            LivingEntity caster = (LivingEntity) raw;
            abilityEngine.fire(current.getUniqueId(),caster,toInfo(current,caster),definition,"hit",victim);
        }
    }

    public void onMonsterKill(MonsterInstance killer,LivingEntity victim) {
        if (killer == null || victim == null) {
            return;
        }
        MonsterInstance current = instances.get(killer.getUniqueId());
        if (current == null) {
            return;
        }
        MobDefinition definition = definitions.get(current.getMobId());
        Entity raw = Bukkit.getEntity(current.getUniqueId());
        if (definition != null && raw instanceof LivingEntity) {
            LivingEntity caster = (LivingEntity) raw;
            abilityEngine.fire(current.getUniqueId(),caster,toInfo(current,caster),definition,"kill",victim);
        }
    }

    public boolean handleMonsterDeath(LivingEntity entity,EntityDeathEvent event,Entity causalKiller) {
        if (entity == null || event == null) {
            return false;
        }
        MonsterInstance instance = instances.get(entity.getUniqueId());
        if (instance == null) {
            return false;
        }
        if (!instance.markDead()) {
            return true;
        }
        MobDefinition definition = definitions.get(instance.getMobId());
        MonsterInfo info = toInfo(instance,entity);
        Entity killerEntity = entity.getKiller();
        if (killerEntity == null) {
            killerEntity = causalKiller;
        }
        if (killerEntity == null && event.getDamageSource() != null) {
            killerEntity = event.getDamageSource().getCausingEntity();
        }
        if (definition != null) {
            abilityEngine.fire(instance.getUniqueId(),entity,info,definition,"death",null);
            if (definition.isClearVanillaDrops()) {
                event.getDrops().clear();
                event.setDroppedExp(definition.getDroppedExperience());
            } else {
                event.setDroppedExp(event.getDroppedExp() + definition.getDroppedExperience());
            }
            long totalPoints = definition.getKillPoints();
            List<DropDefinition> drops = definition.getDrops();
            for (int i = 0; i < drops.size(); i++) {
                DropDefinition drop = drops.get(i);
                if (drop.getChance() < 1.0D
                        && ThreadLocalRandom.current().nextDouble() >= drop.getChance()) {
                    continue;
                }
                int amount = drop.getMinAmount();
                if (drop.getMaxAmount() > drop.getMinAmount()) {
                    amount = ThreadLocalRandom.current().nextInt(
                            drop.getMaxAmount() - drop.getMinAmount() + 1) + drop.getMinAmount();
                }
                event.getDrops().add(new ItemStack(drop.getMaterial(),amount));
                totalPoints += drop.getLevelPoints();
            }
            Player playerKiller = killerEntity instanceof Player ? (Player) killerEntity : entity.getKiller();
            if (playerKiller != null && totalPoints > 0L) {
                levelPoints.awardKill(playerKiller,instance.getUniqueId(),instance.getMobId(),totalPoints);
            }
        }
        instances.remove(entity.getUniqueId());
        abilityEngine.clear(entity.getUniqueId());
        hooks.notifyDeath(info,killerEntity);
        return true;
    }

    private void tick() {
        long now = System.currentTimeMillis();
        List<MonsterInstance> snapshot = new ArrayList<MonsterInstance>(instances.values());
        for (int i = 0; i < snapshot.size(); i++) {
            MonsterInstance instance = snapshot.get(i);
            Entity raw = Bukkit.getEntity(instance.getUniqueId());
            if (!(raw instanceof LivingEntity) || !raw.isValid() || raw.isDead()) {
                instances.remove(instance.getUniqueId(),instance);
                abilityEngine.clear(instance.getUniqueId());
                continue;
            }
            LivingEntity entity = (LivingEntity) raw;
            MobDefinition definition = definitions.get(instance.getMobId());
            if (definition == null) {
                continue;
            }
            if (entity instanceof Mob) {
                Mob mob = (Mob) entity;
                if (!definition.isHostile()) {
                    if (mob.getTarget() != null) {
                        mob.setTarget(null);
                    }
                } else if (now >= instance.getNextAiAtMillis()) {
                    refreshAi(mob,instance,definition);
                    instance.setNextAiAtMillis(now + settings.getMonsterAiRefreshMillis());
                }
            }
            if (now >= instance.getNextNameAtMillis()) {
                display.updateName(entity,instance,definition,settings);
                instance.setNextNameAtMillis(now + settings.getMonsterNameRefreshMillis());
            }
            MonsterInfo info = toInfo(instance,entity);
            abilityEngine.fire(instance.getUniqueId(),entity,info,definition,"timer",null);
            if (entity.isValid() && !entity.isDead()) {
                abilityEngine.fire(instance.getUniqueId(),entity,toInfo(instance,entity),definition,
                        "health-phase",null);
            }
        }
    }

    private void refreshAi(Mob mob,MonsterInstance instance,MobDefinition definition) {
        LivingEntity current = mob.getTarget();
        if (current != null) {
            boolean invalid = !AbilitySupport.isTargetable(current)
                    || current.getWorld() != mob.getWorld()
                    || current.getLocation().distanceSquared(mob.getLocation())
                    > definition.getFollowRange() * definition.getFollowRange() * 1.56D
                    || (instance.getSummonerId() != null
                    && instance.getSummonerId().equals(current.getUniqueId()));
            if (invalid) {
                mob.setTarget(null);
                current = null;
            }
        }
        if (current == null) {
            Player nearest = AbilitySupport.findNearestPlayer(mob.getLocation(),definition.getFollowRange(),
                    instance.getSummonerId());
            if (nearest != null) {
                mob.setTarget(nearest);
            }
        }
    }

    private MonsterInfo infoFromPersistentData(LivingEntity entity) {
        PersistentDataContainer container = entity.getPersistentDataContainer();
        String mobId = container.get(keys.mobId,PersistentDataType.STRING);
        if (mobId == null) {
            return null;
        }
        MobDefinition definition = definitions.get(mobId);
        String faction = container.get(keys.faction,PersistentDataType.STRING);
        if (faction == null) {
            faction = definition == null ? "monster" : definition.getFaction();
        }
        String source = container.get(keys.source,PersistentDataType.STRING);
        if (source == null) {
            source = "RESTORED";
        }
        String spawnerId = container.get(keys.spawnerId,PersistentDataType.STRING);
        UUID summonerId = parseUuid(container.get(keys.summonerId,PersistentDataType.STRING));
        Integer levelValue = container.get(keys.level,PersistentDataType.INTEGER);
        int level = levelValue == null ? (definition == null ? 1 : definition.getLevel()) : levelValue.intValue();
        return new MonsterInfo(entity.getUniqueId(),mobId,faction,source,spawnerId,summonerId,level,
                entity.getHealth(),entity.getMaxHealth(),
                definition == null ? 0.0D : definition.getAttackDamage(),
                definition == null ? 0.0D : definition.getFollowRange(),
                definition != null && definition.isFriendlyFire(),entity.getLocation());
    }

    private MonsterInfo toInfo(MonsterInstance instance,LivingEntity entity) {
        MobDefinition definition = definitions.get(instance.getMobId());
        return new MonsterInfo(instance.getUniqueId(),instance.getMobId(),instance.getFaction(),
                instance.getSource(),instance.getSpawnerId(),instance.getSummonerId(),instance.getLevel(),
                entity.getHealth(),entity.getMaxHealth(),
                definition == null ? 0.0D : definition.getAttackDamage(),
                definition == null ? 0.0D : definition.getFollowRange(),
                definition != null && definition.isFriendlyFire(),entity.getLocation());
    }

    private MonsterInfo snapshotWithoutEntity(MonsterInstance instance) {
        MobDefinition definition = definitions.get(instance.getMobId());
        return new MonsterInfo(instance.getUniqueId(),instance.getMobId(),instance.getFaction(),
                instance.getSource(),instance.getSpawnerId(),instance.getSummonerId(),instance.getLevel(),
                0.0D,definition == null ? 0.0D : definition.getMaxHealth(),
                definition == null ? 0.0D : definition.getAttackDamage(),
                definition == null ? 0.0D : definition.getFollowRange(),
                definition != null && definition.isFriendlyFire(),null);
    }

    private static UUID parseUuid(String value) {
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static Map<String,MobDefinition> copyDefinitions(Map<String,MobDefinition> source) {
        LinkedHashMap<String,MobDefinition> result = new LinkedHashMap<String,MobDefinition>();
        if (source != null) {
            result.putAll(source);
        }
        return Collections.unmodifiableMap(result);
    }
}