/**
 * Mars Simulation Project
 * CollectResourceMeta.java
 * @date 2026=12-02
 * @author Barry Evans
 */
package com.mars_sim.core.mission.predefined;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import com.mars_sim.core.Simulation;
import com.mars_sim.core.building.BuildingManager;
import com.mars_sim.core.data.RatingScore;
import com.mars_sim.core.environment.TerrainElevation;
import com.mars_sim.core.equipment.ContainerUtil;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.logging.SimLogger;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.map.location.Direction;
import com.mars_sim.core.mission.AbstractMetaMission;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MissionCreationException;
import com.mars_sim.core.mission.MissionHelper;
import com.mars_sim.core.mission.MissionStep;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.mission.objectives.CollectResourceObjective;
import com.mars_sim.core.mission.steps.MissionTravelStep;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.person.ai.job.util.JobType;
import com.mars_sim.core.person.ai.mission.Mission;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.person.ai.mission.NavPoint;
import com.mars_sim.core.person.ai.role.RoleType;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.tool.RandomUtil;
import com.mars_sim.core.vehicle.VehicleType;

/**
 * A meta mission for the Collect resource missions.
 */
abstract class CollectResourceMeta extends AbstractMetaMission {

	private static final SimLogger logger = SimLogger.getLogger(CollectResourceMeta.class);

	private static final Set<JobType> PREFERRED_WORKER_JOBS = Collections.emptySet();
	private static final int VALUE = 750;

	/** Starting sol for this mission to commence. */
	private static final int MIN_STARTING_SOL = 3;

	/** The estimated number of trips made for collecting resources. */
	private static final int NUM_EVA_PER_SITE = 6;

	/** The default number of collection sites for the mission. */
	public static final int DEFAULT_SITES = 3;
	private static final int MAX_SITE_TIME = 500;

	/** The maximum number of sites under consideration. */
	private static final int MAX_PRIMARY_SEARCH = 30;
	/** The maximum number of sites under consideration. */
	private static final int MAX_SECONDARY_SEARCH = 5;

	private final EquipmentType containerType; 
	private final int numContainers;
	private final int resourceID;
	
	protected CollectResourceMeta(MissionType missionType, Set<JobType> leaderJobs,
					int resourceID, EquipmentType containerType, int numContainers) {
		super(missionType, 4, leaderJobs, PREFERRED_WORKER_JOBS);

		this.containerType = containerType;
		this.numContainers = numContainers;
		this.resourceID = resourceID;

		setPreferredVehicle(VehicleType.ROVER_TYPES);
		setPopulationRatio(5);
		setSolThreshold(MIN_STARTING_SOL);
	}

    private static TerrainElevation getTerrainElevation() {
        return Simulation.instance().getSurfaceFeatures().getTerrainElevation();
    }

	/**
	 * Constructs a new instance of the CollectIce mission with the given crew and review status.
	 * 
	 * @param crew the roster of crew members for the mission.
	 * @param parameters mission creation parameters.
	 * @return a new instance of the CollectIce mission.
	 * @throws MissionCreationException Problem selecting sites for the mission.
	 */
	@Override
	public Mission constructInstance(Roster crew, CreateParameters parameters) throws MissionCreationException {
		List<Coordinates> sites = determineSites(crew, DEFAULT_SITES);
		if (sites.isEmpty()) {
			throw new MissionCreationException("mission.collection.nosites");
		}					

		return createCollectionMission(crew, parameters, sites);
	}

	/**
	 * Determine a set of coordinates for resource collection sites.
	 * @param crew the roster of crew members for the mission.
	 * @param range the maximum range for determining collection sites.
	 * @param resourceId the ID of the resource to be collected.
	 * @param numSites the number of collection sites to determine.
	 * @return a list of coordinates for the resource collection sites.
	 */
	protected List<Coordinates> determineSites(Roster crew, int numSites) {

		var startingLocation = crew.leader().getAssociatedSettlement().getCoordinates();
		List<Coordinates> sites = new ArrayList<>();

		int confidence = 3 + (int)RandomUtil.getRandomDouble(Simulation.instance().getMasterClock().getMarsTime().getMissionSol());

		Coordinates currentLocation = startingLocation;
		double remainingRange = MissionHelper.getCrewRange(crew, numSites, MAX_SITE_TIME);

		// Determine the first collection site.
		var terrainElevation = getTerrainElevation();
		double bestScore = 0;
		Coordinates bestLocation = null;
		int count = 0;
		while (count++ <= MAX_PRIMARY_SEARCH || bestScore == 0) {
			var direction = new Direction(RandomUtil.getRandomDouble(2 * Math.PI));
			var siteDistance = RandomUtil.getRandomRegressionInteger(confidence, (int)(remainingRange / 4D));
			var newLocation = startingLocation.getNewLocation(direction, siteDistance);

			double score = getCollectionRate(terrainElevation, newLocation);

			if (score > bestScore) {
				bestScore = score;
				bestLocation = newLocation;
			}
		}

		// Found best from primary search
		if (bestLocation != null) {
			if (bestLocation.equals(startingLocation)) {
				throw new IllegalStateException("First site is at starting location");
			}

			sites.add(bestLocation);
			currentLocation = bestLocation;
		}

		// Determine remaining collection sites.
		remainingRange = (remainingRange - startingLocation.getDistance(bestLocation))/2;

		for (int x = 1; x < numSites; x++) {
			double currentDistanceToSettlement = currentLocation.getDistance(startingLocation);
			if (remainingRange > currentDistanceToSettlement) {
				bestScore = 0;
				bestLocation = null;
				count = 0;
				while (count++ <= MAX_SECONDARY_SEARCH || bestScore == 0) {
					var direction = new Direction(RandomUtil.getRandomDouble(2D * Math.PI));

					double tempLimit1 = Math.pow(remainingRange, 2D) - Math.pow(currentDistanceToSettlement, 2D);
					double tempLimit2 = (2D * remainingRange)
							- (2D * currentDistanceToSettlement * direction.getCosDirection());
					var limit = tempLimit1 / tempLimit2;

					var siteDistance = RandomUtil.getRandomRegressionInteger(confidence, (int)limit);
					var newLocation = currentLocation.getNewLocation(direction, siteDistance);

					double score = getCollectionRate(terrainElevation, newLocation);

					if (score > bestScore) {
						bestScore = score;
						bestLocation = newLocation;
					}
				}

				sites.add(bestLocation);
				remainingRange -= currentLocation.getDistance(bestLocation);
				currentLocation = bestLocation;
			}
		}

		logger.info("Found collection sites: " + sites.size());

		// Original used route optimisation
		sites = MissionHelper.getMinimalPath(startingLocation, sites, c -> c);

		return sites;
	}

	/**
	 * Create a collection mission for the given crew, parameters, and mineral sites.
	 * @param crew the roster of crew members for the mission.
	 * @param parameters mission creation parameters.
	 * @param sites the list of mineral sites to be explored.
	 * @return a new instance of the collection mission.
	 */
	public Mission constructInstance(Roster crew, CreateParameters parameters, List<Coordinates> sites) {
		return createCollectionMission(crew, parameters, sites);
	}

	protected Mission createCollectionMission(Roster crew, CreateParameters parameters, List<Coordinates> sites) {

        Settlement base = crew.leader().getAssociatedSettlement();
        Coordinates lastLocation = base.getCoordinates();

		var crewSize = crew.members().size() + 1;
		int buffer = (int)(crewSize * 1.5);
		var refinedNumContainers = Math.min(buffer, numContainers);

		var mission = new MissionVehicleProject(null, getType(), 10, crew);
		var objectives = createObjectives(crewSize, containerType, refinedNumContainers, sites.size());

        List<MissionStep> plan = new ArrayList<>();
		int siteId = 1;
		for (Coordinates siteLocn : sites) {
			var navPoint = new NavPoint(siteLocn, "Site #" + siteId++, lastLocation);
        	plan.add(new MissionTravelStep(mission, navPoint));

			// Get teh collection rate and add a bit of random variation
        	var collectionRate = getCollectionRate(getTerrainElevation(), siteLocn)
								* (1 + RandomUtil.getRandomDouble(-.2, .2));
        	plan.add(new CollectResourceStep(mission, objectives, resourceID, containerType, refinedNumContainers,
													navPoint, collectionRate, MAX_SITE_TIME));

        	lastLocation = siteLocn;
		}

		// Return home
		plan.add(new MissionTravelStep(mission, new NavPoint(base, lastLocation)));
        mission.setMissionSteps(plan, parameters);  
		
        return mission;
	}

	private CollectResourceObjective createObjectives(int numMembers, EquipmentType containerID, int containerNum, int numberSites) {	
		double containerCap = ContainerUtil.getContainerCapacity(containerID);
		var siteResourceGoal = numMembers * NUM_EVA_PER_SITE * containerCap * containerNum / numberSites;

		return new CollectResourceObjective(siteResourceGoal);
	}

	/**
	 * Gets the collection rate of ice at the specified location based on the terrain elevation.
	 * @param terrainElevation the terrain elevation at the location.
	 * @param newLocation the coordinates of the location.
	 * @return the collection rate of ice at the specified location.
	 */
	protected abstract double getCollectionRate(TerrainElevation terrainElevation, Coordinates newLocation);

	/**
	 * Gets the collection value for this type at the specified settlement.
	 * @param settlement the settlement to get the collection value for.
	 * @return the collection value for collection at the specified settlement.
	 */
	protected abstract double getSettlementCollectionValue(Settlement settlement);

	@Override
	public RatingScore getProbability(Person person) {

    	if (!person.isInSettlement()) {
    		return RatingScore.ZERO_RATING;
    	}
    	
		Settlement settlement = person.getSettlement();

		RoleType roleType = person.getRole().getType();
		if (roleType.isCouncil()
				|| person.getMind().getJobType() == JobType.AREOLOGIST
				|| person.getMind().getJobType() == JobType.CHEMIST
				|| person.getMind().getJobType() == JobType.ASTROBIOLOGIST
				|| person.getMind().getJobType() == JobType.METEOROLOGIST
				|| RoleType.CHIEF_OF_MISSION_PLANNING == roleType
				|| RoleType.CHIEF_OF_SUPPLY_RESOURCE == roleType
				|| RoleType.MISSION_SPECIALIST == roleType
				|| RoleType.RESOURCE_SPECIALIST == roleType
				) {

			// Check if there are enough barrel at the settlement for collecting ice.
			int stored = settlement.getEquipmentInventory().findNumContainersOfType(containerType);
			if (stored < numContainers) {
				BuildingManager.injectEquipmentDemand(containerType, settlement, stored, numContainers);
				return RatingScore.ZERO_RATING;
			}
								
			// Get available rover.
			var rover = selectVehicle(settlement);
			if (rover == null) {
				return RatingScore.ZERO_RATING;
			}

			var missionProbability = new RatingScore(1);
			missionProbability.addModifier(DEMAND_PROBABILITY, getSettlementCollectionValue(settlement)/ VALUE);

			// Job modifier.
			missionProbability.addModifier(LEADER, getLeaderSuitability(person));

			// if introvert, score  0 to  50 --> -2 to 0
			// if extrovert, score 50 to 100 -->  0 to 2
			// Reduce probability if introvert
			int extrovert = person.getExtrovertmodifier();
			missionProbability.addModifier(PERSON_EXTROVERT, (1 + extrovert/2.0));

			missionProbability.applyRange(0D, LIMIT);

			return missionProbability;
		}

		return RatingScore.ZERO_RATING;
	}
}