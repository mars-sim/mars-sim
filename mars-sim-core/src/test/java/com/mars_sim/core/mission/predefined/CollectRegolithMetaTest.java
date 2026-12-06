package com.mars_sim.core.mission.predefined;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MissionCreationException;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.mission.objectives.CollectResourceObjective;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.person.ai.mission.NavPoint;
import com.mars_sim.core.person.ai.mission.VehicleMission;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.test.MarsSimUnitTest;

class CollectRegolithMetaTest extends MarsSimUnitTest {

    @Test
    void testConstructFullySpecified() {
        var mt = new CollectRegolithMeta();

        var s = buildSettlement("Test");

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BAG, 10, EXPLORER_ROVER);

        List<Coordinates> sites = List.of(new Coordinates(0, 0),
                                            new Coordinates(1, 1));
        var m = (MissionVehicleProject) mt.constructInstance(crew, new CreateParameters(), sites);

        assertNotNull(m, "Collect Regolith mission instance should not be null");
        assertFalse(m.isDone(), "Collect Regolith mission should not be done upon construction");
        var waypoints = m.getNavpoints();
        assertEquals(sites.size() + 1, waypoints.size(), "Collect Regolith mission should have waypoints for each site plus the settlement");
   
        for(int idx = 0; idx < sites.size(); idx++) {
            assertEquals(sites.get(idx), waypoints.get(idx).getCoordinates(), "Waypoint #" + idx + " should match the mineral site coordinates");
        }

        // Back home
        assertEquals(s.getCoordinates(), waypoints.get(waypoints.size() - 1).getCoordinates(), "Last waypoint should be the settlement coordinates");
    
        // Check the collect steps
        var steps = m.getSteps();
        assertEquals(CollectResourceStep.class, steps.get(3).getClass(), "Fourth step should be a CollectResourceStep");
        assertEquals(CollectResourceStep.class, steps.get(5).getClass(), "Sixth step should be a CollectResourceStep");
    }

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
    
    @Test
    void testConstructSearch() throws MissionCreationException {
        var mt = new CollectRegolithMeta();

        var s = buildSettlement("Test");

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BAG, 10, EXPLORER_ROVER);

        var m = (VehicleMission) mt.constructInstance(crew, new CreateParameters());

        assertNotNull(m, "Collect Regolith mission instance should not be null");
        assertFalse(m.isDone(), "Collect Regolith mission should not be done upon construction");
        var waypoints = m.getNavpoints();
        assertEquals(CollectRegolithMeta.DEFAULT_SITES + 1, waypoints.size(), "Collect Regolith mission should have waypoints for each site plus the settlement");
   
        assertEquals(s.getCoordinates(), waypoints.get(waypoints.size() - 1).getCoordinates(), "Last waypoint should be the settlement coordinates");

        for(var st = 0; st < CollectRegolithMeta.DEFAULT_SITES; st++) {
            assertNotNull(waypoints.get(st).getCoordinates(),
                            "Waypoint #" + st + " should have coordinates");
        }
    }

    
}
