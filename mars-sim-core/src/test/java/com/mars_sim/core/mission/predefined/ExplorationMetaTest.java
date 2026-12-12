package com.mars_sim.core.mission.predefined;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.environment.MineralSite;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.mineral.RandomMineralFactory;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.ai.mission.VehicleMission;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.test.MarsSimUnitTest;

class ExplorationMetaTest extends MarsSimUnitTest {

    @Test
    void testConstructFullySpecified() {
        var mt = new ExplorationMeta();

        var s = buildSettlement("Test");

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.SPECIMEN_BOX, 10, EXPLORER_ROVER);

        List<MineralSite> sites = buildSites(s, 2);
        var m = (MissionVehicleProject) mt.constructInstance(crew, new CreateParameters(), sites);

        assertNotNull(m, "Exploration mission instance should not be null");
        assertFalse(m.isDone(), "Exploration mission should not be done upon construction");
        var waypoints = m.getNavpoints();
        assertEquals(sites.size() + 1, waypoints.size(), "Exploration mission should have waypoints for each site plus the settlement");
   
        for(int idx = 0; idx < sites.size(); idx++) {
            assertEquals(sites.get(idx).getLocation(), waypoints.get(idx).getCoordinates(), "Waypoint #" + idx + " should match the mineral site coordinates");
        }

        // Back hone
        assertEquals(s.getCoordinates(), waypoints.get(waypoints.size() - 1).getCoordinates(), "Last waypoint should be the settlement coordinates");
    
        // Check the collect steps
        var steps = m.getSteps();
        assertEquals(ExploreSiteStep.class, steps.get(3).getClass(), "Fourth step should be an ExplorationStep");
        assertEquals(ExploreSiteStep.class, steps.get(5).getClass(), "Sixth step should be an ExplorationStep");
    }

    
    @Test
    void testConstructSearch() {
        var mt = new ExplorationMeta();

        var s = buildSettlement("Test");

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.SPECIMEN_BOX, 10, EXPLORER_ROVER);

        var sites = buildSites(s, mt.getExpectedSites(s) + 1);

        var m = (VehicleMission) mt.constructInstance(crew, new CreateParameters(), sites);

        assertNotNull(m, "Exploration mission instance should not be null");
        assertFalse(m.isDone(), "Exploration mission should not be done upon construction");
        var waypoints = m.getNavpoints();
        assertEquals(sites.size() + 1, waypoints.size(), "Exploration mission should have waypoints for each site plus the settlement");
   
        assertEquals(s.getCoordinates(), waypoints.get(waypoints.size() - 1).getCoordinates(), "Last waypoint should be the settlement coordinates");

        var claimedLocns = sites.stream().map(MineralSite::getCoordinates).toList();
        for(var st = 0; st < mt.getExpectedSites(s); st++) {
            assertTrue(claimedLocns.contains(waypoints.get(st).getCoordinates()),
                            "Waypoint #" + st + " out of " + sites.size() + " should match the mineral site coordinates");
        }
    }

    private List<MineralSite> buildSites(Settlement s, int i) {
        var eMgr = s.getExplorations();

        var mineralMap = getSim().getSurfaceFeatures().getMineralMap();
        RandomMineralFactory.createLocalConcentration(mineralMap, s.getCoordinates());

        List<MineralSite> sites = new ArrayList<>();
        for(int j = 0; j < i; j++) {
            var found = mineralMap.findRandomMineralLocation(s.getCoordinates(), 20, List.of());
            assertNotNull(found, "Expected to find a nearby mineral location");

            MineralSite site = eMgr.createROI(found.getKey(), 100);
            assertNotNull(site, "Exploration manager should create a mineral site ROI");
            sites.add(site);
        }
        
        return sites;
    }
}
