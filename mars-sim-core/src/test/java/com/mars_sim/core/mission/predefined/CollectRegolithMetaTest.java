package com.mars_sim.core.mission.predefined;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MissionCreationException;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.ai.mission.VehicleMission;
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
