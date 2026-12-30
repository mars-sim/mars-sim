package com.mars_sim.core.vehicle.task;
import static com.mars_sim.core.test.SimulationAssertions.assertGreaterThan;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.person.ai.SkillType;
import com.mars_sim.core.person.ai.job.util.JobType;
import com.mars_sim.core.person.ai.task.EVAOperationTest;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.test.MarsSimUnitTest;

class LoadVehicleEVATest extends MarsSimUnitTest {
    @Test
    void testCreateForLoad() {
        var s = buildSettlement("Vehicle base");

        // Load the vehicle
        var v = buildRover(s, "rover1", new LocalPosition(10, 10), EXPLORER_ROVER);
        var p = buildPerson("Mechanic", s, JobType.TECHNICIAN);
        p.getSkillManager().addNewSkill(SkillType.AREOLOGY, 10); // Skilled
        var eva = EVAOperationTest.prepareForEva(getContext(), p);

        // Create a loading plan and preload Settlement
        var resources = new SuppliesManifest();
        resources.addAmount(ResourceUtil.OXYGEN_ID, 10D, true);
        resources.addAmount(ResourceUtil.WATER_ID, 10D, true);
        resources.addAmount(ResourceUtil.FOOD_ID, 10D, true);
        LoadingControllerTest.loadSettlement(s, resources);
        v.setLoading(resources);

        var task = new LoadVehicleEVA(p, v);
        assertFalse(task.isDone(), "Task created"); 

        // Move onsite
        EVAOperationTest.executeEVAWalk(getContext(), eva, task);

        // Do maintenance and advance to return
        executeTaskUntilPhase(p, task, 1000);
        assertGreaterThan("Final stored mass", 0D, v.getEquipmentInventory().getStoredMass());

        // Return to base
        EVAOperationTest.executeEVAWalk(getContext(), eva, task);
        assertTrue(task.isDone(), "Task completed"); 

    }
}
