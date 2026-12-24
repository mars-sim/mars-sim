/*
 * Mars Simulation Project
 * MineSiteStep.java
 * @date 2026-12-14
 * @author Barry Evans
 */
package com.mars_sim.core.mission.mining;

import com.mars_sim.core.environment.MineralSite;
import com.mars_sim.core.equipment.Container;
import com.mars_sim.core.equipment.ContainerUtil;
import com.mars_sim.core.equipment.EVASuit;
import com.mars_sim.core.equipment.EVASuitUtil;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.mission.MissionObjective;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.mission.steps.EVAMissionStep;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.project.Stage;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.vehicle.LightUtilityVehicle;
import com.mars_sim.core.vehicle.Rover;

/**
 * This is a mission step for mining at a mineral site. It has 2 different tasks: collecting mined minerals and mining the site.
 * It handles both the collection of mined minerals and the actual mining process.
 */
class MineSiteStep extends EVAMissionStep {

    /** Minimum amount (kg) of a mineral to collect from the excavation pile. */
 	static final double MINERAL_COLLECT_THRESHOLD = 20;

	private static final int NUMBER_OF_LARGE_BAGS = 4;
    private final MineralSite site;
    private final MiningObjective objective;

	public MineSiteStep(MissionVehicleProject mission, MineralSite site, LightUtilityVehicle luv) {
		super(mission, Stage.ACTIVE, "Mining at site " + site.getName(), MiningMeta.SITE_TIME);
		this.site = site;

        this.objective = new MiningObjective(luv, site);
	}

    @Override
    public MissionObjective getObjective() {
        return this.objective;
    }

    @Override
    protected boolean executeEVA(Person worker) {
	    Rover rover = getRover();
		var roverEO = rover.getEquipmentInventory();
		double roverRemainingCap = roverEO.getCargoCapacity() - roverEO.getStoredMass();

		if (roverRemainingCap <= 0) {
			complete();
            getMission().addMissionLog("No remaining rover capacity", worker.getName());
			return false;
		}

        // Is there extractable minerals
		int mineralToCollect = getMineralToCollect(worker);
		if (mineralToCollect != -1) {
            return assignTask(worker, new CollectMinedMinerals(worker, objective, rover, mineralToCollect, getMission()));
        }
        
        // Nothing to collect so mine
        return assignTask(worker, new MineSite(worker, objective, rover, getMission()));
    }

	/**
	 * Gets the mineral resource to collect from the excavation pile.
	 * Select the resoruce with most available amount above the collection threshold.
	 * 
	 * @param person the person collecting.
	 * @return mineral
	 */
	private int getMineralToCollect(Person person) {
		return objective.getMineralStats().entrySet().stream()
					.filter(e -> e.getValue().getAvailable() > MINERAL_COLLECT_THRESHOLD)
					.filter(e -> canCollectMinerals(person, getRover(), e.getKey()))
					.sorted((a,b) -> Double.compare(b.getValue().getAvailable(), a.getValue().getAvailable()))
					.map(i -> i.getKey())
					.findFirst()
					.orElse(-1);
	}

    
	/**
	 * Checks if a person can perform a CollectMinedMinerals task.
	 * 
	 * @param member      the member to perform the task
	 * @param mineralType the resource to collect.
	 * @return true if person can perform the task.
	 */
	private boolean canCollectMinerals(Person member, Rover rover, int mineralType) {
		
		// Checks if available bags with remaining capacity for resource.
		Container bag = ContainerUtil.findLeastFullContainer(rover.getEquipmentInventory(),
															EquipmentType.LARGE_BAG,
															mineralType);
		boolean bagAvailable = (bag != null);

		// Check if bag and full EVA suit can be carried by person or is too heavy.
		double carryMass = 0D;
		if (bag != null) {
			carryMass += bag.getBaseMass();
		}

		EVASuit suit = EVASuitUtil.findRegisteredOrGoodEVASuit(member);
		if (suit != null) {
			var inv = suit.getResourcesInventory();
			carryMass += suit.getMass();
			carryMass += inv.getRemainingCombinedCapacity(ResourceUtil.OXYGEN_ID);
			carryMass += inv.getRemainingCombinedCapacity(ResourceUtil.WATER_ID);
		}
		double carryCapacity = member.getCarryingCapacity();
		boolean canCarryEquipment = (carryCapacity >= carryMass);

		return (bagAvailable && canCarryEquipment);
	}
    
    /**
     * Calculates what resources are needed for this step' add in containers required
     * 
     * @param includeOptionals Add optional resources to the manifest
     * @param resources Place to hold the order
     */
    @Override
    protected void getRequiredResources(SuppliesManifest resources, boolean includeOptionals) {
        super.getRequiredResources(resources, includeOptionals);

        int numMembers = getMission().getMembers().size();
		int buffer = (int)(numMembers * 1.5);
		int newContainerNum = Math.max(buffer, NUMBER_OF_LARGE_BAGS);
		
        resources.setMinEquipment(EquipmentType.LARGE_BAG.getResourceID(), newContainerNum, true);
    }

    /** 
     * When the mining completes, unreserve the site
     * @see com.mars_sim.core.project.ProjectStep#complete()
     */
    @Override
    protected void complete() {
        site.setReserved(false);
        super.complete();
    }
}
