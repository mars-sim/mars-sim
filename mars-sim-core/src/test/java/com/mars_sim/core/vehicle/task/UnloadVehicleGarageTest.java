package com.mars_sim.core.vehicle.task;
import static com.mars_sim.core.test.SimulationAssertions.assertGreaterThan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.test.MarsSimUnitTest;
import com.mars_sim.core.building.function.FunctionType;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.person.ai.SkillType;
import com.mars_sim.core.person.ai.job.util.JobType;
import com.mars_sim.core.resource.ItemResourceUtil;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.vehicle.StatusType;

class UnloadVehicleGarageTest extends MarsSimUnitTest {
    private static final int ITEM_AMOUNT = 10;
    private static final int RESOURCE_AMOUNT = 10;

    //@Test
    void testCreateTask() {
        var s = buildSettlement("Vehicle base");
        var g = buildGarage(s.getBuildingManager(), LocalPosition.DEFAULT_POSITION, 0D);

        // Load the vehicle
        var v = buildRover(s, "rover1", new LocalPosition(10, 10), EXPLORER_ROVER);
        var vehEO = v.getEquipmentInventory();
        vehEO.storeAmountResource(ResourceUtil.OXYGEN_ID, RESOURCE_AMOUNT);
        vehEO.storeAmountResource(ResourceUtil.FOOD_ID, RESOURCE_AMOUNT);
        vehEO.storeItemResource(ItemResourceUtil.GARMENT_ID, ITEM_AMOUNT);
        
        double mass = vehEO.getStoredMass();
        
        assertGreaterThan("Initial stored mass", 0D, mass);

        var p = buildPerson("Mechanic", s, JobType.TECHNICIAN, g.getBuilding(), FunctionType.VEHICLE_MAINTENANCE);
        p.getSkillManager().addNewSkill(SkillType.MECHANICS, 10); // Skilled

        v.setUnloading(new SuppliesManifest());
        var task = new UnloadVehicleGarage(p, v);
        assertFalse(task.isDone(), "Task created"); 

        // Do maintenance and advance to return
        executeTaskUntilPhase(p, task, 1000);

        // Return to base
        assertTrue(task.isDone(), "Task completed"); 

        mass = vehEO.getStoredMass();
        assertEquals(0.0, mass, "Final stored mass");

        var rh = s.getEquipmentInventory();
        assertEquals(RESOURCE_AMOUNT, Math.round(rh.getSpecificAmountResourceStored(ResourceUtil.OXYGEN_ID)), "Oxygen unloaded");
        assertEquals(RESOURCE_AMOUNT, Math.round(rh.getSpecificAmountResourceStored(ResourceUtil.FOOD_ID)), "Food unloaded");
        assertEquals(ITEM_AMOUNT, rh.getItemResourceStored(ItemResourceUtil.GARMENT_ID), "Garments unloaded");
        assertFalse(v.haveStatusType(StatusType.UNLOADING), "Vehicle has UNLOADING");
    }

    @Test
    void testMetaTask() {
        var s = buildSettlement("Vehicle base", true);
        buildGarage(s.getBuildingManager(), LocalPosition.DEFAULT_POSITION, 0D);
        var v = buildRover(s, "rover1", new LocalPosition(10, 10), EXPLORER_ROVER);

        var mt = new UnloadVehicleMeta();

        // Skip empty vehicle
        var tasks = mt.getSettlementTasks(s);
        assertEquals(0, tasks.size(), "Mo unload tasks found");

        // Load and make reserved
        var vehEO = v.getEquipmentInventory();
        vehEO.storeAmountResource(ResourceUtil.OXYGEN_ID, RESOURCE_AMOUNT);
        vehEO.storeAmountResource(ResourceUtil.FOOD_ID, RESOURCE_AMOUNT);
        vehEO.storeItemResource(ItemResourceUtil.GARMENT_ID, ITEM_AMOUNT);

        // Skip reserved vehicle
        tasks = mt.getSettlementTasks(s);
        assertEquals(0, tasks.size(), "Skip reserved vehicle");

         // Find vehicle with unload status
         v.setUnloading(new SuppliesManifest());
         
        tasks = mt.getSettlementTasks(s);
        assertEquals(1, tasks.size(), "Found vehicle");
        // No garages so EVA 
        var t = tasks.get(0);
        assertFalse(t.isEVA(), "Task is not EVA");
    }
}
