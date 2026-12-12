/**
 * Mars Simulation Project
 * TestDriveMetaMissionTest.java
 * @date 2023-06-03
 * @author Barry Evans
 */
package com.mars_sim.core.mission.predefined;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.mars_sim.core.test.MarsSimUnitTest;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MetaMission;
import com.mars_sim.core.mission.MetaMissionRegistry;
import com.mars_sim.core.mission.MissionCreationException;
import com.mars_sim.core.mission.MissionProject;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.person.ai.task.util.Worker;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.time.ClockPulse;
import com.mars_sim.core.vehicle.Vehicle;
import com.mars_sim.core.vehicle.task.LoadingController;

class TestDriveMetaMissionTest extends MarsSimUnitTest {

    @Test
    void testCreation() throws MissionCreationException {
        Settlement home = buildSettlement("mock", true, 5);
        buildGarage(home.getBuildingManager(), new LocalPosition(0,0), BUILDING_LENGTH);
        var rover = buildRover(home, "Rover 1", null, EXPLORER_ROVER);
        Person leader = buildPerson("Leader", home);
        var meta = MetaMissionRegistry.getMetaMission(MissionType.TEST_DRIVE);

        List<Person> recruits = new ArrayList<>();
        // Create other members; allow for the leader alreadsy counted
        for(int i = 0; i < meta.getMinimumMembers() -1; i++) {
            recruits.add(buildPerson("Support" + i, home));
        }

        var roster = new MetaMission.Roster(leader, recruits, rover);
        MissionVehicleProject mp = (MissionVehicleProject) meta.constructInstance(roster, new CreateParameters());

        // Check vehicle details
        assertFalse(mp.isDone(), "Mission active");
        Vehicle assigned = mp.getVehicle();
        assertNotNull(assigned, "Assign Vehicle");
        assertEquals(mp, assigned.getMission(), "Vehicle mission");

        // Check route
        assertEquals(2, mp.getNavpoints().size(), "Mission navpoints");
        assertEquals(TestDriveMetaMission.TRAVEL_DIST * 2, mp.getTotalDistanceProposed(), 0.01D, "Mission distance");

        // Check Members
        Collection<Worker> members = mp.getMembers();
        assertEquals(meta.getMinimumMembers(), members.size(), "Mission members");
        assertTrue(members.contains(leader), "Member " + leader.getName());

        // Run to the loading stage
        assertTrue(executeMission(leader, assigned, mp, 10), "Initial stage completed");

        // Check the plan has content
        LoadingController plan = assigned.getLoadingPlan();
        assertNotNull(plan, "Loading plan created");
        var oxyItem = plan.getToLoad().stream()
                        .filter(item -> item.getResourceID() == ResourceUtil.OXYGEN_ID)
                        .findFirst()
                        .orElse(null);
        assertNotNull(oxyItem, "Plan has Oxygen item");
        assertTrue(oxyItem.isMandatory(), "Oxygen is mandatory");
    }

    /**
     * Apply the time pulses to a Settlement until the mission phase changes.
     * @param leader The leader to do the work
     * @param v Vehicle to simulate
     * @param mp Mission being checked
     * @param maxSteps Maximum steps
     * @return True is the phase changed
     */
    private boolean executeMission(Person leader, Vehicle v, MissionProject mp, int maxSteps) {
        String starting = mp.getPhaseDescription();
        // Leader execute once to get next phase started
        mp.performMission(leader);

        int count = 0;
        ClockPulse pulse = createPulse(1, 1, false, false, false);
        while(starting.equals(mp.getPhaseDescription()) && (count < maxSteps)) {
            pulse = pulse.addElapsed(0.1D); // Must use a big pulse
            
            leader.timePassing(pulse);
            v.timePassing(pulse);

            count++;
        }
        return (count != maxSteps);
    }
}