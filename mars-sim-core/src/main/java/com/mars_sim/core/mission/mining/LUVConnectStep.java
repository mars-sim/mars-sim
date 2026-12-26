/*
 * Mars Simulation Project
 * LUVConnectStep.java
 * @date 2026-12-14
 * @author Barry Evans
 */
package com.mars_sim.core.mission.mining;

import com.mars_sim.core.equipment.ItemHolder;
import java.util.Set;
import com.mars_sim.core.logging.SimLogger;
import com.mars_sim.core.mission.MissionStep;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.ai.task.util.Worker;
import com.mars_sim.core.project.Stage;
import com.mars_sim.core.resource.ItemResourceUtil;
import com.mars_sim.core.vehicle.LightUtilityVehicle;
import com.mars_sim.core.vehicle.Rover;

/**
 * This is a mission step that can attach or detach a Light Utility Vehicle (LUV) to/from a rover.
 */
class LUVConnectStep extends MissionStep {

    private static final SimLogger logger = SimLogger.getLogger(LUVConnectStep.class);

    // The Parts needed by the LUV to be connected
    static final Set<Integer> REQUIRED_PARTS = Set.of(
        ItemResourceUtil.PNEUMATIC_DRILL_ID,
        ItemResourceUtil.BACKHOE_ID
    );

    private final LightUtilityVehicle luv;
    private final boolean attach;

    LUVConnectStep(MissionVehicleProject mission, LightUtilityVehicle luv, boolean b) {
        super(mission, Stage.ACTIVE, (b ? "Attach " : "Detach ") + luv.getName());
        this.luv = luv;
        this.attach = b;
    }

    /**
     * Execute the step to attach or detach the LUV. A toime period is simulated before the action is performed.
     */
    @Override
    protected boolean execute(Worker worker) {
        // Simulate some time to attach
        if (worker.equals(getMission().getStartingPerson())) {
            if (attach) {
                attachLUV();
            } else {
                detachLUV();
            }
            complete();
        }
        return false;
    }

    /**
     * Attach the LUV to the rover and transfer its equipment from the base to the LUV.
     */
    private void attachLUV() {
        var mvp = (MissionVehicleProject)getParent();
        Rover rover = (Rover) mvp.getVehicle();
        rover.setTowedVehicle(luv);
        luv.setTowingVehicle(rover);

        var base = mvp.getAssociatedSettlement();
        base.removeParkedNGaragedVehicle(luv);
        var luvIH = luv.getEquipmentInventory();
        var setIH = base.getEquipmentInventory();
        
        REQUIRED_PARTS.forEach(partID -> transferPart(partID, setIH, luvIH));
    }

    /**
     * Detach the LUV from the rover and transfer its equipment back to the base.
     */
    private void detachLUV() {
        var mvp = (MissionVehicleProject)getParent();
        Rover rover = (Rover) mvp.getVehicle();
        rover.setTowedVehicle(null);
        luv.setTowingVehicle(null);

        var base = mvp.getAssociatedSettlement();
        base.addParkedNGaragedVehicle(luv);

        var luvIH = luv.getEquipmentInventory();
        var setIH = base.getEquipmentInventory();
        
        REQUIRED_PARTS.forEach(partID -> transferPart(partID, luvIH, setIH));
    }
    
    /**
     * Transfer parts between 2 ItemHolders
     * @param partID The ID of the part to transfer
     * @param fromIH The ItemHolder to transfer the part from
     * @param toIH The ItemHolder to transfer the part to
     */
    private void transferPart(int partID, ItemHolder fromIH, ItemHolder toIH) { 
        if (fromIH.retrieveItemResource(partID, 1) > 0) {
            // Should not happen but log a warning
            logger.warning(getParent() + ": Could not retrieve part " + partID + " from " + fromIH);
        }
        else {
            toIH.storeItemResource(partID, 1);
        }
    }
}
