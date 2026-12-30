package com.mars_sim.core.vehicle.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.test.MarsSimUnitTest;

class LoadVehicleMetaTest extends MarsSimUnitTest {

    @Test
    void testGarageTaskForLoad() {
        var s = buildSettlement("Vehicle base", true);
        buildGarage(s.getBuildingManager(), LocalPosition.DEFAULT_POSITION, 0D);

        // Load the vehicle
        var v = buildRover(s, "rover1", new LocalPosition(10, 10), EXPLORER_ROVER);
        buildRover(s, "rover2", new LocalPosition(10, 13), EXPLORER_ROVER);

        var mt = new LoadVehicleMeta();

        // Check with no loading
        var tasks = mt.getSettlementTasks(s);
        assertTrue(tasks.isEmpty(), "No load tasks found");

        // Set rover to be loading
        var resources = new SuppliesManifest();
        resources.addAmount(ResourceUtil.OXYGEN_ID, 10D, true);
        v.setLoading(resources);

        tasks = mt.getSettlementTasks(s);
        assertEquals(1, tasks.size(), "One load tasks found");
        var t = tasks.get(0);
        assertFalse(t.isEVA(), "Load in not eva");
        assertEquals(v, t.getFocus(), "Correct vehicle selected");
    }

    
    @Test
    void testEVATaskForLoad() {
        var s = buildSettlement("Vehicle base", true);

        // Load the vehicle
        var v = buildRover(s, "rover1", new LocalPosition(10, 10), EXPLORER_ROVER);
        buildRover(s, "rover2", new LocalPosition(10, 13), EXPLORER_ROVER);

        var mt = new LoadVehicleMeta();

        // Check with no loading
        var tasks = mt.getSettlementTasks(s);
        assertTrue(tasks.isEmpty(), "No load tasks found");

        // Set rover to be loading
        var resources = new SuppliesManifest();
        resources.addAmount(ResourceUtil.OXYGEN_ID, 10D, true);
        v.setLoading(resources);

        tasks = mt.getSettlementTasks(s);
        assertEquals(1, tasks.size(), "One load tasks found");
        var t = tasks.get(0);
        assertTrue(t.isEVA(), "Load in eva");
        assertEquals(v, t.getFocus(), "Correct vehicle selected");
    }

    @Test
    void testGarageTaskForUnload() {
        var s = buildSettlement("Vehicle base", true);
        buildGarage(s.getBuildingManager(), LocalPosition.DEFAULT_POSITION, 0D);

        // Load the vehicle
        var v = buildRover(s, "rover1", new LocalPosition(10, 10), EXPLORER_ROVER);
        buildRover(s, "rover2", new LocalPosition(10, 13), EXPLORER_ROVER);

        var mt = new LoadVehicleMeta();

        // Set rover to be loading
        var resources = new SuppliesManifest();
        resources.addAmount(ResourceUtil.OXYGEN_ID, 10D, true);
        v.setUnloading(resources);

        LoadingControllerTest.setResourcesCapacity(v.getEquipmentInventory(), resources.getAmounts(true));

        var tasks = mt.getSettlementTasks(s);
        assertEquals(1, tasks.size(), "One load tasks found");
        var t = tasks.get(0);
        assertFalse(t.isEVA(), "Load in not eva");
        assertEquals(v, t.getFocus(), "Correct vehicle selected");
    }
}
