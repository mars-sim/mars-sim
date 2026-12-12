package com.mars_sim.core.mission.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MissionStep;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.PhysicalCondition;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.test.MarsSimUnitTest;

class MissionProjectStepTest extends MarsSimUnitTest {

    private MissionVehicleProject createProject(int crewSize) {
        var s = buildSettlement("Test 1");
        var r = MissionTestHelper.buildRoster(getContext(), s, crewSize-1, EXPLORER_ROVER, false);
		return new MissionVehicleProject(null, MissionType.VISIT_LANDMARK, 10, r);
    }

    @Test
    void testLifeSupport() {
        var crewNum = 2;
        var project = createProject(crewNum );

        var stepSol = 1.5D;

        var travelStep = new MockMissionStep(project, 1, stepSol*1000D);
        List<MissionStep> steps = List.of(travelStep);

        var param = new CreateParameters();
        project.setMissionSteps(steps, param);

        // Check minimum amounts
        var minimums = project.getResources(false).getAmounts(true);

        assertEquals(stepSol * crewNum * PhysicalCondition.getOxygenConsumptionRate(),
                        minimums.get(ResourceUtil.OXYGEN_ID), 0.01D, "Minimum Oxygen");
        assertEquals(stepSol * crewNum * PhysicalCondition.getWaterConsumptionRate(),
                        minimums.get(ResourceUtil.WATER_ID), 0.01D, "Minimum Water");
        assertEquals(stepSol * crewNum * PhysicalCondition.getFoodConsumptionRate(),
                        minimums.get(ResourceUtil.FOOD_ID), 0.01D, "Minimum Food");

    }
}
