/*
 * Mars Simulation Project
 * DriveGroundVehicleTest.java
 * @date 2024-07-16
 * @author Barry Evans
 */

package com.mars_sim.core.vehicle.task;
import static com.mars_sim.core.test.SimulationAssertions.assertEqualLessThan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;


import com.mars_sim.core.test.MarsSimUnitTest;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.map.location.Direction;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.person.ai.job.util.JobType;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.vehicle.StatusType;

class DriveGroundVehicleTest extends MarsSimUnitTest {
    private static final double DIST = OperateVehicle.DISTANCE_BUFFER_ARRIVING * 10;
    private static final double METHANOL_AMOUNT = 30D;
    private static final double OXYGEN_AMOUNT = METHANOL_AMOUNT * OperateVehicle.RATIO_OXIDIZER_FUEL;
    
    @Test
    void testDriveVehicle() {
        var s = buildSettlement("Test Settlement");
        var v = buildRover(s, "Test Rover", LocalPosition.DEFAULT_POSITION, EXPLORER_ROVER);
        var res = Map.of(ResourceUtil.METHANOL_ID, METHANOL_AMOUNT,
                        ResourceUtil.OXYGEN_ID, OXYGEN_AMOUNT);
        loadAmounts(v.getEquipmentInventory(), res);

        // move rover to outside
        v.transfer(getSim().getUnitManager().getMarsSurface());

        String name = "Test Driver";
        var p = buildPerson(name, s, JobType.PILOT);
        p.transfer(v);
    
        var targetDir = new Direction(0.1);
        Coordinates dest = v.getCoordinates().getNewLocation(targetDir, DIST);
        var task = new DriveGroundVehicle(p, v, dest, getSim().getMasterClock().getMarsTime(), 0D);
        
        assertFalse(task.isDone(), "Task created");
        assertEquals(p, v.getOperator(), name);

        // Execute few calls to get driver positioned and moving
        executeTask(p, task, 10);
        
        // Execute few calls to get driver positioned and moving
        executeTask(p, task, 20);
        
        // Execute few calls to get driver positioned and moving
        executeTask(p, task, 20);

        // Drive the rest
        executeTask(p, task, 25);
        
        // Drive the rest
        executeTaskUntilPhase(p, task, 100);


        assertTrue(task.isDone(), "Task complete");   
    }

    @Test
    void testDriveVehicleNoFuel() {
        var s = buildSettlement("Test Settlement");
        var v = buildRover(s, "Test Rover", LocalPosition.DEFAULT_POSITION, EXPLORER_ROVER);
        var res = Map.of(ResourceUtil.METHANOL_ID, METHANOL_AMOUNT,
                        ResourceUtil.OXYGEN_ID, OXYGEN_AMOUNT);
        var vechEO = v.getEquipmentInventory();
        loadAmounts(vechEO, res);

        // move to plant
        v.transfer(getSim().getUnitManager().getMarsSurface());

        var p = buildPerson("Test Driver", s, JobType.PILOT);
        p.transfer(v);

        var targetDir = new Direction(0.1);
        var dest = v.getCoordinates().getNewLocation(targetDir, DIST);
        var task = new DriveGroundVehicle(p, v, dest, getSim().getMasterClock().getMarsTime(),
                                    0D);

        assertFalse(task.isDone(), "Task created");
         
        // Execute few calls to get driver positioned and moving then remove fuel
        executeTask(p, task, 10);

        
        // If Battery power is used, instead of fuel
        assertEqualLessThan("Oxygen stored", OXYGEN_AMOUNT, vechEO.getSpecificAmountResourceStored(ResourceUtil.OXYGEN_ID), 0.1D);
        assertEqualLessThan("Fuel stored", METHANOL_AMOUNT, vechEO.getSpecificAmountResourceStored(ResourceUtil.METHANOL_ID), 0.1D);
        
        // Remove methanol
        vechEO.retrieveAmountResource(ResourceUtil.METHANOL_ID, vechEO.getSpecificAmountResourceStored(ResourceUtil.METHANOL_ID));
        assertEquals(0.0D, vechEO.getSpecificAmountResourceStored(ResourceUtil.METHANOL_ID), "Fuel emptied");

        var b = v.getController().getBattery();
        b.dischargeAll();

        executeTask(p, task, 10);

        // Shoudl be PARKED and out of fuel
        assertEquals(StatusType.PARKED, v.getPrimaryStatus(), "Vehicle end primary status");
        assertTrue(v.haveStatusType(StatusType.OUT_OF_FUEL), "Vehicle out of fuel");
                
        // Drive the rest
        executeTaskUntilPhase(p, task, 5000);
        
        assertTrue(task.isDone(), "Task complete");
    }
}
