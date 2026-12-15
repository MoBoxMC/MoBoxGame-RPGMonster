package org.moboxmc.MoBoxGame.RPGMonster.Skill;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class AbilityRegistryTest {
    @Test
    public void defaultRegistryContainsRequiredAbilitiesTriggersAndSelectors() {
        AbilityRegistry registry = new AbilityRegistry();
        List<String> abilities = Arrays.asList("melee","ranged","fire","lightning","area-damage",
                "knockback","pull","dash","summon","heal","shield");
        for (String type : abilities) {
            assertNotNull(type,registry.getAbility(type));
        }
        List<String> triggers = Arrays.asList("spawn","timer","health-phase","hit","kill","death");
        for (String type : triggers) {
            assertNotNull(type,registry.getTrigger(type));
        }
        List<String> selectors = Arrays.asList("nearest-player","random-player","all-players",
                "nearest-entity","all-entities","self");
        for (String type : selectors) {
            assertNotNull(type,registry.getTargetSelector(type));
        }
    }

    @Test
    public void extensionPointsCanRegisterAndUnregister() {
        AbilityRegistry registry = new AbilityRegistry();
        MonsterAbility ability = new MonsterAbility() {
            @Override
            public String getType() {
                return "custom-test";
            }

            @Override
            public boolean execute(AbilityContext context) {
                return true;
            }
        };
        Trigger trigger = new EventTrigger("custom-trigger","hit");
        TargetSelector selector = new TargetSelector() {
            @Override
            public String getType() {
                return "custom-selector";
            }

            @Override
            public List<org.bukkit.entity.LivingEntity> select(AbilityContext context,double range) {
                return java.util.Collections.emptyList();
            }
        };
        registry.registerAbility("custom-test",ability);
        registry.registerTrigger("custom-trigger",trigger);
        registry.registerTargetSelector("custom-selector",selector);
        assertEquals("custom-test",registry.getAbility("custom_test").getType());
        assertEquals("custom-trigger",registry.getTrigger("custom-trigger").getType());
        assertEquals("custom-selector",registry.getTargetSelector("custom-selector").getType());
        assertTrue(registry.unregisterAbility("custom-test"));
        assertTrue(registry.unregisterTrigger("custom-trigger"));
        assertTrue(registry.unregisterTargetSelector("custom-selector"));
        assertFalse(registry.unregisterAbility("does-not-exist"));
        assertTrue(registry.getAbilityTypes().contains("melee"));
    }
}