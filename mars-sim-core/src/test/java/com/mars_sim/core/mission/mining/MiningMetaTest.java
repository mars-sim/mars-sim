package com.mars_sim.core.mission.mining;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.environment.MineralSite;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.mineral.RandomMineralFactory;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MissionCreationException;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.person.ai.mission.VehicleMission;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.test.MarsSimUnitTest;

class MiningMetaTest extends MarsSimUnitTest {

    private MineralSite buildSite(Settlement s, double maxRange) {
        var eMgr = s.getExplorations();

        var mineralMap = getSim().getSurfaceFeatures().getMineralMap();
        RandomMineralFactory.createLocalConcentration(mineralMap, s.getCoordinates());

        var found = mineralMap.findRandomMineralLocation(s.getCoordinates(), maxRange, List.of());
        assertNotNull(found, "Expected to find a nearby mineral location");

        MineralSite site = eMgr.createROI(found.getKey(), 100);
        assertNotNull(site, "Exploration manager should create a mineral site ROI");

        site.setClaimed(s.getReportingAuthority());
        site.setExplored(true);
        return site;
    }

    @Test
    void testConstructFullySpecified() {
        var mt = new MiningMeta();

        var s = buildSettlement("Test");
        var luv = buildLUV(s, "luv", null);
        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.LARGE_BAG, 10, EXPLORER_ROVER);
        var site = buildSite(s, 10);

        // Temp measur eot load Settlement
        var rh = s.getEquipmentInventory();
        var res = Map.of(ResourceUtil.OXYGEN_ID, 1000D,
                         ResourceUtil.WATER_ID, 1000D,
                         ResourceUtil.FOOD_ID, 1000D);
        loadAmounts(rh, res);

        var items = Map.of(EquipmentType.LARGE_BAG.getResourceID(), 100);
        loadEquipment(s, items);

        var m = (VehicleMission) mt.constructInstance(crew, new CreateParameters(), site, luv);

        assertNotNull(m, "Mining mission instance should not be null");
        assertFalse(m.isDone(), "Mining mission should not be done upon construction");
        var waypoints = m.getNavpoints();
        assertEquals(3, waypoints.size(), "Mining mission should have waypoints for each site plus the settlement");
   
        assertEquals(site.getCoordinates(), waypoints.get(1).getCoordinates(), "Waypoint #0 should match the mining site coordinates");

        // Back home
        assertEquals(s.getCoordinates(), waypoints.get(waypoints.size() - 1).getCoordinates(), "Last waypoint should be the settlement coordinates");
    
        // Check the collect steps
        // var steps = m.getSteps();
        // assertEquals(CollectResourceStep.class, steps.get(3).getClass(), "Fourth step should be a CollectResourceStep");
        // assertEquals(CollectResourceStep.class, steps.get(5).getClass(), "Sixth step should be a CollectResourceStep");
    }

    @Test
    void testConstructSearch() throws MissionCreationException {
        var mt = new MiningMeta();

        var s = buildSettlement("Test", true);
        buildLUV(s, "luv", null);
        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.LARGE_BAG, 10, EXPLORER_ROVER);
        var site = buildSite(s, 10);

        // Temp measur eot load Settlement
        var rh = s.getEquipmentInventory();
        var res = Map.of(ResourceUtil.OXYGEN_ID, 1000D,
                         ResourceUtil.WATER_ID, 1000D,
                         ResourceUtil.FOOD_ID, 1000D);
        loadAmounts(rh, res);

        var items = Map.of(EquipmentType.LARGE_BAG.getResourceID(), 100);
        loadEquipment(s, items);

        var m = (VehicleMission) mt.constructInstance(crew, new CreateParameters());

        assertNotNull(m, "Mining mission instance should not be null");
        assertFalse(m.isDone(), "Mining mission should not be done upon construction");
        var waypoints = m.getNavpoints();
        assertEquals(3, waypoints.size(), "Mining mission should have waypoints for each site plus the settlement");
   
        assertEquals(site.getCoordinates(), waypoints.get(1).getCoordinates(), "Waypoint #1 should match the mining site coordinates");

        // Back home
        assertEquals(s.getCoordinates(), waypoints.get(waypoints.size() - 1).getCoordinates(), "Last waypoint should be the settlement coordinates");
    
        // Check the collect steps
        // var steps = m.getSteps();
        // assertEquals(CollectResourceStep.class, steps.get(3).getClass(), "Fourth step should be a CollectResourceStep");
        // assertEquals(CollectResourceStep.class, steps.get(5).getClass(), "Sixth step should be a CollectResourceStep");
    }

    @Test
    void testConstructSearchFailed() throws MissionCreationException {
        var mt = new MiningMeta();

        var s = buildSettlement("Test", true);
        buildLUV(s, "luv", null);
        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.LARGE_BAG, 10, EXPLORER_ROVER);
        var site = buildSite(s, 10);

        // Temp measur eot load Settlement
        var rh = s.getEquipmentInventory();
        var res = Map.of(ResourceUtil.OXYGEN_ID, 1000D,
                         ResourceUtil.WATER_ID, 1000D,
                         ResourceUtil.FOOD_ID, 1000D);
        loadAmounts(rh, res);

        var items = Map.of(EquipmentType.LARGE_BAG.getResourceID(), 100);
        loadEquipment(s, items);

        // Site not explored should fail
        site.setExplored(false);
        assertThrows(MissionCreationException.class, () -> mt.constructInstance(crew, new CreateParameters()));

        // Site not claimed
        site.setExplored(true);
        site.setClaimed(null);
        assertThrows(MissionCreationException.class, () -> mt.constructInstance(crew, new CreateParameters()));

        // Site claimed by another settlement should fail
        site.setClaimed(s.getReportingAuthority());
        assertNotNull(mt.constructInstance(crew, new CreateParameters()), "Construction should succeed when site is claimed by the correct settlement");
    }

//     @Test 
//     void testCollectResourceStep() {

//         var s = buildSettlement("Test");

//         var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BARREL, 10, EXPLORER_ROVER);

//         var p = new MissionVehicleProject("Test", MissionType.COLLECT_REGOLITH, 0, crew);

//         CollectResourceObjective objs = new CollectResourceObjective(100);
//         NavPoint site = new NavPoint(new Coordinates(0, 0), "Site", null);
//         var step = new CollectResourceStep(p, objs, ResourceUtil.ICE_ID, EquipmentType.BARREL, 10, site, 10, 200);

//         SuppliesManifest manifest = new SuppliesManifest();
//         step.getRequiredResources(manifest, true);
        
//         var eqm = manifest.getEquipment(true);
//         assertEquals(2, eqm.size(), "Equipment manifest should not be empty after getting required resources");
//         assertEquals(2, eqm.get(EquipmentType.EVA_SUIT.getResourceID()), "EVA Suits");
//         assertEquals(10, eqm.get(EquipmentType.BARREL.getResourceID()), "Mandatory barrels");

//         var res = manifest.getAmounts(true);
//         assertTrue(res.get(ResourceUtil.OXYGEN_ID) > 0, "Resource manifest should contain oxygen");
//         assertTrue(res.get(ResourceUtil.WATER_ID) > 0, "Resource manifest should contain water");
//         assertTrue(res.get(ResourceUtil.FOOD_ID) > 0, "Resource manifest should contain food");
//     }

}
