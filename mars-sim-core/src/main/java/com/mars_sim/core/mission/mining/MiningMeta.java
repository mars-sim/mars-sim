/*
 * Mars Simulation Project
 * MiningMeta.java
 * @date 2025-07-06
 * @author Scott Davis
 */
package com.mars_sim.core.mission.mining;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.mars_sim.core.Simulation;
import com.mars_sim.core.building.BuildingManager;
import com.mars_sim.core.data.RatingScore;
import com.mars_sim.core.environment.MineralSite;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.goods.GoodsManager.CommerceType;
import com.mars_sim.core.mission.AbstractMetaMission;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MissionCreationException;
import com.mars_sim.core.mission.MissionHelper;
import com.mars_sim.core.mission.MissionStep;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.mission.steps.MissionTravelStep;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.person.ai.job.util.JobType;
import com.mars_sim.core.person.ai.mission.Mission;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.person.ai.mission.NavPoint;
import com.mars_sim.core.person.ai.role.RoleType;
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
	
	private static final Set<JobType> PREFERRED_LEADER_JOBS = Set.of(JobType.AREOLOGIST, JobType.ENGINEER);
	private static final Set<JobType> PREFERRED_WORKER_JOBS = Set.of(JobType.AREOLOGIST, JobType.ASTRONOMER, JobType.PILOT);

	/** Starting sol for this mission to commence. */
	private static final int MIN_STARTING_SOL = 4;
	public static final int MINING_REQUIRED_PART_FACTOR = 5;

	/** The good value factor of a site. */
	public static final double MINERAL_GOOD_VALUE_FACTOR = 500;
	
	/** The average good value of a site. */
	private static final double AVERAGE_RESERVE_GOOD_VALUE = 50_000;

	/**
	 * The minimum number of mineral concentration estimation improvements for an
	 * exploration site for it to be considered mature enough to mine.
	 */
	public static final int MATURE_ESTIMATE_NUM = 75;

	// Will become the definative source for site time in the meta mission once converted
	public static final int SITE_TIME = 4000;

	/** Number of large bags needed for mission. */
	public static final int NUMBER_OF_CONTAINERS = 4;
	public static final EquipmentType CONTAINER_TYPE = EquipmentType.LARGE_BAG;
	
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
			throw new MissionCreationException("mission.nosites");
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
		luv.setReservedForMission(true);

  		Settlement base = crew.leader().getAssociatedSettlement();

		var mission = new MissionVehicleProject(null, getType(), 10, crew) {
			// Hmmmh, not perfect. SHould implement a callback method
			@Override
			protected void clearDown() {
				luv.setMission(null);
				site.setReserved(false);
				super.clearDown();
			}
		};
		var plan = new ArrayList<MissionStep>();

		// Get LUV
		plan.add(new LUVConnectStep(mission, luv, true));

		// Travel to site
		var navPoint = new NavPoint(site.getCoordinates(), "Mine " + site.getName(), base.getCoordinates());
        plan.add(new MissionTravelStep(mission, navPoint));
		plan.add(new MineSiteStep(mission, site, luv));
		plan.add(new MissionTravelStep(mission, new NavPoint(base, site.getCoordinates())));
		plan.add(new LUVConnectStep(mission, luv, false));
        mission.setMissionSteps(plan, parameters);  

		// A bit messy
		luv.setMission(mission);
		site.setReserved(true);

        return mission;
	}

	/**
	 * Determines the best available mining site.
	 * 
	 * @param crew the roster of crew members for the mission.
	 * @return best explored location for mining, or null if none found.
	 */
	private static MineralSite determineBestMiningSite(Roster crew) {
		var scoredSites = getSitesScores(crew);

		if (scoredSites.isEmpty()) {
			return null;
		}

		// Sort them in descending order of value and take first one as the best site.
		scoredSites.sort((a, b) -> Double.compare(b.value, a.value));
		return scoredSites.get(0).site;
	}

	private record SiteScore(MineralSite site, double value) {}

	/**
	 * Score the available mining sites for the given crew.
	 * @param crew the roster of crew members for the mission.
	 * @return list of scored mining sites within range and owned by the home authority.
	 */
	private static List<SiteScore> getSitesScores(Roster crew) {
		var scoredSites = new ArrayList<SiteScore>();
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
					double value = getMiningSiteValue(site, homeSettlement);
					scoredSites.add(new SiteScore(site, value));
			}
		}

		return scoredSites;
	}

	/**
	 * Gets the estimated mineral value of a mining site.
	 * 
	 * @param site       the mining site.
	 * @param settlement the settlement valuing the minerals.
	 * @return estimated value of the minerals at the site (VP).
	 */
	private static double getMiningSiteValue(MineralSite site, Settlement settlement) {

		double result = 0D;
		int num = site.getMinerals().size();

		for (var conc : site.getMinerals().entrySet()) {
			int mineralResource = conc.getKey();
			double mineralValue = settlement.getGoodsManager().getGoodValuePoint(mineralResource);
			double mineralAmount = site.getEstimatedMineralAmount(mineralResource) / AVERAGE_RESERVE_GOOD_VALUE * MINERAL_GOOD_VALUE_FACTOR;
			result += mineralValue * mineralAmount;
		}

		return Math.min(3000D, result / num);		
	}

	/**
	 * Determines the total mature mining sites score.
	 * @param person 		potential crew member for the mission.
	 * @param rover          the mission rover.
	 * @return the total score
	 */
	private static double getMatureMiningSitesTotalScore(Person person, Rover rover) {
		// Create a temp crew with the person as the leader and no additional members.
		var sites = getSitesScores(new Roster(person, Collections.emptyList(), rover));
		return sites.stream().mapToDouble(siteScore -> siteScore.value).sum();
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

	/**
	 * Checks if the required attachment parts are available.
	 * 
	 * @param settlement the settlement to check for attachment parts.
	 * @return true if available attachment parts.
	 */
	static boolean areAvailableAttachmentParts(Settlement settlement) {
		var eo = settlement.getEquipmentInventory();
		for(var p : LUVConnectStep.REQUIRED_PARTS) {
			if (!eo.getItemResourceIDs().contains(p)) {
				BuildingManager.injectPartDemand(ItemResourceUtil.findItemResource(p),
						settlement, 1, MINING_REQUIRED_PART_FACTOR);
				return false;
			}
		}
		return true;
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
			if (!areAvailableAttachmentParts(settlement)) {
				return RatingScore.ZERO_RATING;
			}

			// Check if there are enough bags at the settlement for collecting minerals.
			int stored = eo.findNumContainersOfType(CONTAINER_TYPE);
			int needed = NUMBER_OF_CONTAINERS;
			if (stored < needed) {
				BuildingManager.injectEquipmentDemand(CONTAINER_TYPE, settlement, stored, needed);
				return RatingScore.ZERO_RATING;
			}
			
			missionProbability = new RatingScore(1D);

			// Get available rover.
			var rover = (Rover)selectVehicle(settlement);
			if (rover != null) {
				// Find best mining site.
				missionProbability.addModifier("miningmaturity",
									getMatureMiningSitesTotalScore(person, rover) * FACTOR);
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
