package com.mars_sim.core.mission.mining;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.environment.MineralSite;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.mission.MetaMission.Roster;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.test.MarsSimUnitTest;
import com.mars_sim.core.tool.RandomUtil;

class MineSiteStepTest extends MarsSimUnitTest {

    private Roster crew;
    private MineralSite site;


    private MineSiteStep buildStep() {
        var s = buildSettlement("Test");

        crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, true, EquipmentType.LARGE_BAG, 10, EXPLORER_ROVER);
        var luv = buildLUV(s, "luv", null);
        var p = new MissionVehicleProject("Test", MissionType.MINING, 0, crew);
        site = MiningMetaTest.buildSite(getContext(), s, 10);

        return new MineSiteStep(p, site, luv);
    }

    @Test
    void testExecuteCollect() {
        var step = buildStep();

        // Load up site with collectable minerals
        int resId =  RandomUtil.getARandSet(site.getEstimatedMineralAmounts().keySet());
        var obj = (MiningObjective) step.getObjective();
        obj.extractedMineral(resId,1);

        var leader = crew.leader();
        assertTrue(step.executeEVA(leader));
        var active = leader.getTaskManager().getTask();
        assertEquals(MineSite.class, active.getClass(), "Leader's current task should be mine");
        active.endTask();

        // Add more minerals to reach the collection threshold
        obj.extractedMineral(resId, MineSiteStep.MINERAL_COLLECT_THRESHOLD);
        assertTrue(step.executeEVA(crew.leader()));
        assertEquals(CollectMinedMinerals.class, crew.leader().getTaskManager().getTask().getClass(), "Leader's current task should now be collect resource");
    }

    @Test
    void testExecuteMine() {
        var step = buildStep();

        // Nothing extracted so should be direct to mining
        
        var leader = crew.leader();
        assertTrue(step.executeEVA(leader));
        var active = leader.getTaskManager().getTask();
        assertEquals(MineSite.class, active.getClass(), "Leader's current task should be mine");
    }

    @Test 
    void testCollectResourceStep() {

        var step = buildStep();

        SuppliesManifest manifest = new SuppliesManifest();
        step.getRequiredResources(manifest, true);
        
        var eqm = manifest.getEquipment(true);
        assertEquals(2, eqm.size(), "Equipment manifest should not be empty after getting required resources");
        assertEquals(2, eqm.get(EquipmentType.EVA_SUIT.getResourceID()), "EVA Suits");
        assertEquals(4, eqm.get(EquipmentType.LARGE_BAG.getResourceID()), "Mandatory barrels");

        var res = manifest.getAmounts(true);
        assertTrue(res.get(ResourceUtil.OXYGEN_ID) > 0, "Resource manifest should contain oxygen");
        assertTrue(res.get(ResourceUtil.WATER_ID) > 0, "Resource manifest should contain water");
        assertTrue(res.get(ResourceUtil.FOOD_ID) > 0, "Resource manifest should contain food");
    }   
}
