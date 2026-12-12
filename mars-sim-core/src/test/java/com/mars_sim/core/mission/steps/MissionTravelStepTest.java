package com.mars_sim.core.mission.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.map.location.Direction;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MissionStep;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.PhysicalCondition;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.person.ai.mission.NavPoint;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.test.MarsSimUnitTest;

class MissionTravelStepTest extends MarsSimUnitTest {

    private MissionVehicleProject createProject(int crewSize) {
        var s = buildSettlement("Test 1");
        var r = MissionTestHelper.buildRoster(getContext(), s, crewSize-1, EXPLORER_ROVER, false);
		return new MissionVehicleProject(null, MissionType.VISIT_LANDMARK, 10, r);
    }

    @Test
    void testDistanceTravelled() {
        var crewNum = 2;
        var project = createProject(crewNum );

        var distance = 10D;
        var dir = new Direction(0);

        // Starting poiont is not at the current Vehicle
        var rover = project.getVehicle();
        rover.transfer(getContext().getSim().getUnitManager().getMarsSurface());
        var startPoint = rover.getLocation().getNewLocation(dir, 15);
        var endPoint = startPoint.getNewLocation(dir, distance);
        var destination = new NavPoint(endPoint, "Travel 1", startPoint);

        var travelStep = new MissionTravelStep(project, destination);
        List<MissionStep> steps = List.of(travelStep);

        var param = new CreateParameters();
        project.setMissionSteps(steps, param);

        assertEquals(0D, travelStep.getDistanceCovered(), "No Distance Covered");

        // Start travel
        travelStep.start();
        assertEquals(0D, travelStep.getDistanceCovered(), "No Distance Covered at start of travel");

        // Move rover halfway to the destination
        rover.setCoordinates(rover.getCoordinates().getNewLocation(dir, distance/2));
        assertEquals(distance/2, travelStep.getDistanceCovered(), 0.1, "Distance Covered after moving halfway");

        // Move rover to the destination
        rover.setCoordinates(rover.getCoordinates().getNewLocation(dir, distance/2));
        assertEquals(distance, travelStep.getDistanceCovered(), 0.1, "Distance Covered after reaching destination");
    }

    @Test
    void testLifeSupport() {
        var crewNum = 2;
        var project = createProject(crewNum );

        var distance = 10D;
        var startPoint = project.getVehicle().getLocation();
        var endPoint = startPoint.getNewLocation(new Direction(0), distance);
        var destination = new NavPoint(endPoint, "Travel 1", startPoint);

        var travelStep = new MissionTravelStep(project, destination);
        List<MissionStep> steps = List.of(travelStep);

        var param = new CreateParameters();
        project.setMissionSteps(steps, param);

        // Check travel time estimate
        var expectedSolTime =  project.getEstimateTravelTime(distance)/1000D;
        assertTrue(expectedSolTime > 0D);

        // Check minimum amounts
        var minimums = project.getResources(false).getAmounts(true);

        assertEquals(expectedSolTime * crewNum * PhysicalCondition.getFoodConsumptionRate(),
                        minimums.get(ResourceUtil.FOOD_ID), 0.1, "Minimum Food");
        assertEquals(expectedSolTime * crewNum * PhysicalCondition.getWaterConsumptionRate(),
                        minimums.get(ResourceUtil.WATER_ID), 0.1, "Minimum Water");

        // Oxygen was affect by fuel consumption                
        assertTrue(expectedSolTime * crewNum * PhysicalCondition.getOxygenConsumptionRate() <
                        minimums.get(ResourceUtil.OXYGEN_ID), "Oxygen is more than life support");
    }
}
