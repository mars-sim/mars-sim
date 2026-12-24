package com.mars_sim.core.mission.predefined;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.mission.objectives.CollectResourceObjective;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.person.ai.mission.NavPoint;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.test.MarsSimUnitTest;

public class CollectResourceStepTest extends MarsSimUnitTest {

    @Test 
    void testCollectResourceStep() {

        var s = buildSettlement("Test");

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BARREL, 10, EXPLORER_ROVER);

        var p = new MissionVehicleProject("Test", MissionType.COLLECT_REGOLITH, 0, crew);

        CollectResourceObjective objs = new CollectResourceObjective(100);
        NavPoint site = new NavPoint(new Coordinates(0, 0), "Site", null);
        var step = new CollectResourceStep(p, objs, ResourceUtil.ICE_ID, EquipmentType.BARREL, 10, site, 10, 200);

        SuppliesManifest manifest = new SuppliesManifest();
        step.getRequiredResources(manifest, true);
        
        var eqm = manifest.getEquipment(true);
        assertEquals(2, eqm.size(), "Equipment manifest should not be empty after getting required resources");
        assertEquals(2, eqm.get(EquipmentType.EVA_SUIT.getResourceID()), "EVA Suits");
        assertEquals(10, eqm.get(EquipmentType.BARREL.getResourceID()), "Mandatory barrels");

        var res = manifest.getAmounts(true);
        assertTrue(res.get(ResourceUtil.OXYGEN_ID) > 0, "Resource manifest should contain oxygen");
        assertTrue(res.get(ResourceUtil.WATER_ID) > 0, "Resource manifest should contain water");
        assertTrue(res.get(ResourceUtil.FOOD_ID) > 0, "Resource manifest should contain food");
    }    
}
