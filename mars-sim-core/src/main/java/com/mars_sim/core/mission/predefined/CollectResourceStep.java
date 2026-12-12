/*
 * Mars Simulation Project
 * CollectResourceStep.java
 * @date 2026-11-30
 * @author Barry Evans
 */
package com.mars_sim.core.mission.predefined;

import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.mission.MissionObjective;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.mission.objectives.CollectResourceObjective;
import com.mars_sim.core.mission.steps.EVAMissionStep;
import com.mars_sim.core.mission.task.CollectResources;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.person.ai.mission.NavPoint;
import com.mars_sim.core.person.ai.task.EVAOperation;
import com.mars_sim.core.project.Stage;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.tool.RandomUtil;
import com.mars_sim.core.vehicle.Rover;

/**
 * A predefined mission step for collecting resources at a mineral site.
 */
public class CollectResourceStep extends EVAMissionStep {

    private final CollectResourceObjective objective;
    private final EquipmentType containerType;
    private final int numContainers;
    private final NavPoint site;
    private final int resourceId;
    private final double collectionRate;

    /**
     * Constructs a mission step for collecting resources at a site.
     * @param mission The mission vehicle project this step belongs to
     * @param objectives The resource collection objective associated with this step
     * @param resourceId The ID of the resource to collect
     * @param containerType The type of container to use for collection
     * @param numContainers The number of containers required
     * @param navPoint The navigation point representing the collection site
     * @param collectionRate The rate at which resources are collected
     */
    public CollectResourceStep(MissionVehicleProject mission, CollectResourceObjective objectives, int resourceId,
            EquipmentType containerType, int numContainers, NavPoint navPoint, double collectionRate, int timeOnSite) {
        super(mission, Stage.ACTIVE, "Collect Resources at " + navPoint.getName(), timeOnSite);

        this.objective = objectives;
        this.containerType = containerType;
        this.numContainers = numContainers;
        this.site = navPoint;
        this.resourceId = resourceId;
        this.collectionRate = collectionRate;
    }

    private Rover getRover() {
        return (Rover) ((MissionVehicleProject)getMission()).getVehicle();
    }

    /**
     * Calculates containers needed for collection
     * 
     * @param includeOptionals Add optional resources to the manifest
     * @param resources Place to hold the order
     */
    @Override
    protected void getRequiredResources(SuppliesManifest resources, boolean includeOptionals) {
        super.getRequiredResources(resources, includeOptionals);
      
        resources.setMinEquipment(containerType.getResourceID(), numContainers, true);
    }

    /**
     * Executes the EVA task for collecting resources at the site.
     */
    @Override
    protected boolean executeEVA(Person worker) {
        var rover = getRover();

        // Check remaining capacity
        if (rover.getEquipmentInventory().getRemainingCargoCapacity() < 0
                || objective.getResourceNeeded(site.getName()) <= 0) {  
            endAllEVAs();
            return false;
        }  

		// If person can collect resources, start him/her on that task.
		if (!CollectResources.canCollectResources(worker, rover, containerType, resourceId)) {
            return false;
        }	

        // Fire an event to trigger a refresh
        getMission().fireMissionUpdate(MissionObjective.CHANGE_EVENT, site.getName());

		// Set the type of resource
		var resIdToCollect = selectResourceToCollect();			
        EVAOperation collectResources = new CollectResources(worker,
                rover, resIdToCollect, collectionRate,
                containerType, site.getName(), objective);
        
        return assignTask(worker, collectResources);
    }

    /**
     * Selects the specific resource to collect for a Collect Task created by this step.
     * If the resource is regolith, it randomly selects one of the regolith subtypes. Otherwise, it returns the original resource ID.
     * @return The resource ID to collect.
     */
    private int selectResourceToCollect() {
        if (resourceId == ResourceUtil.REGOLITH_ID) {
            // For regolith, randomly pick one of the 4 regolith subtypes
            int rand = RandomUtil.getRandomInt(ResourceUtil.REGOLITH_TYPES_IDS.length - 1);
            return ResourceUtil.REGOLITH_TYPES_IDS[rand];
        }

        return resourceId;
    }

    /**
     * Notify the mission that the resource collection step is complete.
     */
    @Override
    protected void complete() {
        getMission().fireMissionUpdate(MissionObjective.CHANGE_EVENT, site.getName());
        super.complete();
    }

    /**
     * Get the exploration objective associated with this step.
     */
    @Override
    public MissionObjective getObjective() {
        return objective;
    }
}
