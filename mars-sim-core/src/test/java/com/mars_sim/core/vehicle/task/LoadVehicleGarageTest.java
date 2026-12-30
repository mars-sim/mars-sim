package com.mars_sim.core.vehicle.task;
import static com.mars_sim.core.test.SimulationAssertions.assertGreaterThan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.test.MarsSimUnitTest;
import com.mars_sim.core.building.function.FunctionType;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.person.ai.NaturalAttributeType;
import com.mars_sim.core.person.ai.SkillType;
import com.mars_sim.core.person.ai.job.util.JobType;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;

class LoadVehicleGarageTest extends MarsSimUnitTest {
	
    @Test
    void testCreateForLoad() {
        var s = buildSettlement("Vehicle base");
        var g = buildGarage(s.getBuildingManager(), LocalPosition.DEFAULT_POSITION, 0D);

        // Load the vehicle
        var v = buildRover(s, "rover1", new LocalPosition(10, 10), EXPLORER_ROVER);
        var p = buildPerson("Mechanic", s, JobType.TECHNICIAN, g.getBuilding(), FunctionType.VEHICLE_MAINTENANCE);
        p.getNaturalAttributeManager().setAttribute(NaturalAttributeType.STRENGTH, 100);

        // Create a loading plan and preload Settlement
        var resources = new SuppliesManifest();
        resources.addAmount(ResourceUtil.OXYGEN_ID, 10D, true);
        resources.addAmount(ResourceUtil.WATER_ID, 10D, true);
        resources.addAmount(ResourceUtil.FOOD_ID, 10D, true);
        LoadingControllerTest.loadSettlement(s, resources);
        v.setLoading(resources);

        var task = new LoadVehicleGarage(p, v);
        assertFalse(task.isDone(), "Task created"); 

        // Do maintenance and advance to return
        executeTaskUntilPhase(p, task, 1000);
        assertGreaterThan("Final stored mass", 0D, v.getEquipmentInventory().getStoredMass());

        // Return to base
        assertTrue(task.isDone(), "Task completed"); 
    }

    @Test
    void testCreateForUnload() {
        var s = buildSettlement("Vehicle base");
        var g = buildGarage(s.getBuildingManager(), LocalPosition.DEFAULT_POSITION, 0D);

        // Load the vehicle
        var v = buildRover(s, "rover1", new LocalPosition(10, 10), EXPLORER_ROVER);
        var p = buildPerson("Mechanic", s, JobType.TECHNICIAN, g.getBuilding(), FunctionType.VEHICLE_MAINTENANCE);
        p.getNaturalAttributeManager().setAttribute(NaturalAttributeType.STRENGTH, 100);

        // Create a loading plan and preload Settlement
        var resources = new SuppliesManifest();
        resources.addAmount(ResourceUtil.OXYGEN_ID, 10D, true);
        resources.addAmount(ResourceUtil.WATER_ID, 10D, true);
        resources.addAmount(ResourceUtil.FOOD_ID, 10D, true);
        LoadingControllerTest.loadVehicle(v, resources);
        v.setUnloading(resources);
        LoadingControllerTest.setResourcesCapacity(s.getEquipmentInventory(), resources.getAmounts(true));

        var task = new LoadVehicleGarage(p, v);
        assertFalse(task.isDone(), "Task created"); 

        // Do unloading
        var left = executeTaskUntilPhase(p, task, 1000);
        assertNotEquals(0, left, "Task did not advance");
        assertEquals(0D, v.getEquipmentInventory().getStoredMass(), 0.5D,"Vehicle unloaded");

        // Return to base
        assertTrue(task.isDone(), "Task completed"); 
    }
}
