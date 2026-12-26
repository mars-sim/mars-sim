package com.mars_sim.core.mission.mining;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.test.MarsSimUnitTest;
import com.mars_sim.core.vehicle.Rover;

public class LUVConnectStepTest extends MarsSimUnitTest {
    @Test
    void testAttachLUV() {
        var s = buildSettlement("Test");
        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BARREL, 10, EXPLORER_ROVER);
        var p = new MissionVehicleProject("Test", MissionType.MINING, 0, crew);
        var luv = buildLUV(s, "luv", null);
        
        var parts = new HashMap<Integer, Integer>();
        LUVConnectStep.REQUIRED_PARTS.forEach(pt -> parts.put(pt, 1));
        loadItems(s.getEquipmentInventory(), parts);

        var step = new LUVConnectStep(p, luv, true);
        
        step.execute(crew.leader());

        var r = (Rover) crew.vehicle();
        assertTrue(step.isCompleted(), "LUV should be connected successfully");
        assertEquals(r, luv.getTowingVehicle(), "LUV should be connected to the correct vehicle");
        assertEquals(luv, r.getTowedVehicle(), "Vehicle should have the LUV attached");

        for(var pt : LUVConnectStep.REQUIRED_PARTS) {
            assertEquals(1, luv.getEquipmentInventory().getItemResourceStored(pt), "LUV should have part " + pt);
        }
    }

    @Test
    void testDetachLUV() {
        var s = buildSettlement("Test");
        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BARREL, 10, EXPLORER_ROVER);
        var p = new MissionVehicleProject("Test", MissionType.MINING, 0, crew);
        var luv = buildLUV(s, "luv", null);
        var r = (Rover) crew.vehicle();
        r.setTowedVehicle(luv);
        luv.setTowingVehicle(r);
        for(var pt : LUVConnectStep.REQUIRED_PARTS) {
            luv.getEquipmentInventory().storeItemResource(pt, 1);
        }
                
        var step = new LUVConnectStep(p, luv, false);
        
        step.execute(crew.leader());

        assertTrue(step.isCompleted(), "LUV should be disconnected successfully");
        assertEquals(null, luv.getTowingVehicle(), "LUV should not be connected to any vehicle");
        assertEquals(null, r.getTowedVehicle(), "Vehicle should not have the LUV attached");

        for(var pt : LUVConnectStep.REQUIRED_PARTS) {
            assertEquals(0, luv.getEquipmentInventory().getItemResourceStored(pt), "LUV should not have part " + pt);
        }
    }
}

