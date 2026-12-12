/*
 * Mars Simulation Project
 * MiningMeta.java
 * @date 2025-07-06
 * @author Scott Davis
 */
package com.mars_sim.core.person.ai.mission.meta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.mars_sim.core.building.BuildingManager;
import com.mars_sim.core.data.RatingScore;
import com.mars_sim.core.environment.MineralSite;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.goods.GoodsManager.CommerceType;
import com.mars_sim.core.mission.AbstractMetaMission;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.person.ai.job.util.JobType;
import com.mars_sim.core.person.ai.mission.Mining;
import com.mars_sim.core.person.ai.mission.Mission;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.person.ai.role.RoleType;
import com.mars_sim.core.person.ai.task.util.Worker;
import com.mars_sim.core.resource.ItemResourceUtil;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.vehicle.LightUtilityVehicle;
import com.mars_sim.core.vehicle.Rover;
import com.mars_sim.core.vehicle.Vehicle;
import com.mars_sim.core.vehicle.VehicleType;
import com.mars_sim.core.vehicle.comparators.CargoRangeComparator;

/**
 * A meta mission for the Mining mission.
 */
public class MiningMeta extends AbstractMetaMission {
	
	private static final Set<JobType> PREFERRED_LEADER_JOBS = Set.of(JobType.AREOLOGIST, JobType.ENGINEER);
	private static final Set<JobType> PREFERRED_WORKER_JOBS = Set.of(JobType.AREOLOGIST, JobType.ASTRONOMER, JobType.PILOT);

	/** Starting sol for this mission to commence. */
	private static final int MIN_STARTING_SOL = 4;
	public static final int MINING_REQUIRED_PART_FACTOR = 5;

	// Will become the definative source for site time in the meta mission once converted
	public static final double SITE_TIME = Mining.MINING_SITE_TIME;
	
	/** The multiplier factor. */
	private static final double FACTOR = 5.0;
	
    public MiningMeta() {
    	super(MissionType.MINING, 6, PREFERRED_LEADER_JOBS, PREFERRED_WORKER_JOBS);

		setPreferredVehicle(Set.of(VehicleType.EXPLORER_ROVER));
		setPopulationRatio(8);
		setSolThreshold(MIN_STARTING_SOL);
    }

	/**
	 * Gets the Vehicle comparator that is based on largest cargo.
	 */
	@Override
	protected Comparator<Vehicle> getVehicleComparator() {
		return new CargoRangeComparator();
	}

    @Override
	public Mission constructInstance(Roster crew, CreateParameters parameters) {
		return new Mining(crew, parameters.needsReview());
    }

	public Mission constructInstance(Collection<Worker> members, MineralSite site,
			Rover rover, LightUtilityVehicle luv) {
		return new Mining(members, site, rover, luv);
	}

	public Mission constructInstance(Roster crew, MineralSite site, LightUtilityVehicle luv) {
		return constructInstance(getMembers(crew), site, (Rover) crew.vehicle(), luv);
	}

	private static List<Worker> getMembers(Roster crew) {
		List<Worker> members = new ArrayList<>();
		members.add(crew.leader());
		members.addAll(crew.members());
		return members;
	}

    @Override
    public RatingScore getProbability(Person person) {

    	if (!person.isInSettlement()) {
    		return RatingScore.ZERO_RATING;
    	}
    	
		RatingScore missionProbability = RatingScore.ZERO_RATING;

		Settlement settlement = person.getSettlement();
		
		RoleType roleType = person.getRole().getType();

		if (roleType.isCouncil()
				|| RoleType.CHIEF_OF_SCIENCE == roleType
				|| RoleType.CHIEF_OF_MISSION_PLANNING == roleType
				|| RoleType.CHIEF_OF_SUPPLY_RESOURCE == roleType
				|| RoleType.SCIENCE_SPECIALIST == roleType
				|| RoleType.MISSION_SPECIALIST == roleType
				|| RoleType.RESOURCE_SPECIALIST == roleType
				) {

			// Check if available light utility vehicles.
			//boolean reservableLUV =
			if (!Mining.isLUVAvailable(settlement))
				return RatingScore.ZERO_RATING;

			// Check if LUV attachment parts available.   
			var eo = settlement.getEquipmentInventory();         
			if (!Mining.areAvailableAttachmentParts(settlement)) {
				if (!eo.getItemResourceIDs().contains(ItemResourceUtil.PNEUMATIC_DRILL_ID)) {
					BuildingManager.injectPartDemand(ItemResourceUtil.findItemResource(ItemResourceUtil.PNEUMATIC_DRILL_ID),
							settlement, 1, MINING_REQUIRED_PART_FACTOR);
				}
				if (!eo.getItemResourceIDs().contains(ItemResourceUtil.BACKHOE_ID)) {
					BuildingManager.injectPartDemand(ItemResourceUtil.findItemResource(ItemResourceUtil.BACKHOE_ID),
							settlement, 1, MINING_REQUIRED_PART_FACTOR);
				}
	
				return RatingScore.ZERO_RATING;
			}

			// Check if there are enough bags at the settlement for collecting minerals.
			int stored = eo.findNumContainersOfType(EquipmentType.LARGE_BAG);
			int needed = Mining.NUMBER_OF_LARGE_BAGS;
			if (stored < needed) {
				BuildingManager.injectEquipmentDemand(EquipmentType.LARGE_BAG, settlement, stored, needed);
				return RatingScore.ZERO_RATING;
			}
			
			missionProbability = new RatingScore(1D);

			// Get available rover.
			var rover = (Rover)selectVehicle(settlement);
			if (rover != null) {
				// Find best mining site.
				missionProbability.addModifier("miningmaturity",
									Mining.getMatureMiningSitesTotalScore(rover, settlement) * FACTOR);
			}

			// Crowding modifier
			int crowding = settlement.getIndoorPeopleCount()
					- settlement.getPopulationCapacity();
			if (crowding > 0) {
				missionProbability.addModifier(OVER_CROWDING, (crowding + 1));
			}

			// Job modifier.
			missionProbability.addModifier(LEADER, getLeaderSuitability(person));
			missionProbability = applyCommerceAverage(missionProbability, settlement, CommerceType.TOURISM,
												CommerceType.RESEARCH);


			// if introvert, score  0 to  50 --> -2 to 0
			// if extrovert, score 50 to 100 -->  0 to 2
			// Reduce probability if introvert
			int extrovert = person.getExtrovertmodifier();
			missionProbability.addModifier(PERSON_EXTROVERT, (1 + extrovert/2.0));

			missionProbability.applyRange(0, LIMIT);
		}

        return missionProbability;
    }
}
