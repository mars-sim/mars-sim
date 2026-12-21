/*
 * Mars Simulation Project
 * MiningMeta.java
 * @date 2025-07-06
 * @author Scott Davis
 */
package com.mars_sim.core.mission.predefined;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.mars_sim.core.Simulation;
import com.mars_sim.core.building.BuildingManager;
import com.mars_sim.core.data.RatingScore;
import com.mars_sim.core.environment.MineralSite;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.goods.GoodsManager.CommerceType;
import com.mars_sim.core.logging.SimLogger;
import com.mars_sim.core.mission.AbstractMetaMission;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MissionCreationException;
import com.mars_sim.core.mission.MissionHelper;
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
import com.mars_sim.core.vehicle.StatusType;
import com.mars_sim.core.vehicle.Vehicle;
import com.mars_sim.core.vehicle.VehicleType;
import com.mars_sim.core.vehicle.comparators.CargoRangeComparator;

/**
 * A meta mission for the Mining mission.
 */
public class MiningMeta extends AbstractMetaMission {
	
	private static final SimLogger logger = SimLogger.getLogger(MiningMeta.class.getName());

	private static final Set<JobType> PREFERRED_LEADER_JOBS = Set.of(JobType.AREOLOGIST, JobType.ENGINEER);
	private static final Set<JobType> PREFERRED_WORKER_JOBS = Set.of(JobType.AREOLOGIST, JobType.ASTRONOMER, JobType.PILOT);

	/** Starting sol for this mission to commence. */
	private static final int MIN_STARTING_SOL = 4;
	public static final int MINING_REQUIRED_PART_FACTOR = 5;

	/**
	 * The minimum number of mineral concentration estimation improvements for an
	 * exploration site for it to be considered mature enough to mine.
	 */
	public static final int MATURE_ESTIMATE_NUM = 75;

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

	/**
	 * Constructs an instance of the Mining mission which the Minig site And LUV are selecetred automatically.
	 * @param crew the roster of crew members for the mission.
	 * @param parameters the creation parameters for the mission.	
	 * @throws MissionCreationException if no suitable mining site or LUV is available.
	 */
    @Override
	public Mission constructInstance(Roster crew, CreateParameters parameters) throws MissionCreationException {
		var site = determineBestMiningSite(crew);
		if (site == null) {
			throw new MissionCreationException("mission.mining.nosites");
		}

		var luv = findLightUtilityVehicle(crew.leader().getSettlement());
		if (luv == null) {
			throw new MissionCreationException("mission.mining.noluv");
		}
		return constructInstance(crew, parameters, site, luv);
    }
	
	/**
	 * Construct a Mining mission instance that is fully specified.
	 * @param crew the roster of crew members for the mission.
	 * @param parameters the creation parameters for the mission.
	 * @param site the selected mining site.
	 * @param luv the reserved light utility vehicle.
	 * @return the constructed Mining mission instance.
	 */
	public Mission constructInstance(Roster crew, CreateParameters parameters, MineralSite site, LightUtilityVehicle luv) {
		//luv.setReservedForMission(true);
		//luv.setMission(this);

		return new Mining(getMembers(crew), site, (Rover) crew.vehicle(), luv);
	}

	/**
	 * Determines the best available mining site.
	 * 
	 * @param crew the roster of crew members for the mission.
	 * @return best explored location for mining, or null if none found.
	 */
	private static MineralSite determineBestMiningSite(Roster crew) {

		MineralSite result = null;
		double bestValue = 0D;
		var homeSettlement = crew.leader().getSettlement();
		var authority = homeSettlement.getReportingAuthority();

		// Site distance is half range to allow for return trip.
		var range = MissionHelper.getCrewRange(crew, 1, SITE_TIME)/2;

		var surfaceFeatures = Simulation.instance().getSurfaceFeatures();

		// Find a suitble site within range and owned by the home authority.
		for (MineralSite site : surfaceFeatures.getMineableSites(false)) {
			boolean isMature = (site.getNumEstimationImprovement() >= MATURE_ESTIMATE_NUM);

			if (isMature
				// Only mine from sites explored from home authority.
				&& authority.equals(site.getOwner())
				&& homeSettlement.getCoordinates().getDistance(site.getLocation()) <= range) {
					double value = Mining.getMiningSiteValue(site, homeSettlement);
					if (value > bestValue) {
						result = site;
						bestValue = value;
				}
			}
		}

		return result;
	}

	/**
	 * Finds an available light utility vehicle in the settlement.
	 * 
	 * @return available light utility vehicle or null if none.
	 */
	private LightUtilityVehicle findLightUtilityVehicle(Settlement settlement) {
		for(LightUtilityVehicle luvTemp : settlement.getLUVs()) {
			if (((luvTemp.getPrimaryStatus() == StatusType.PARKED) || (luvTemp.getPrimaryStatus() == StatusType.GARAGED))
					&& !luvTemp.isReserved()
					&& (luvTemp.getCrewNum() == 0)) {
				return luvTemp;
			}
		}

		return null;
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
			if (findLightUtilityVehicle(settlement) == null)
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
