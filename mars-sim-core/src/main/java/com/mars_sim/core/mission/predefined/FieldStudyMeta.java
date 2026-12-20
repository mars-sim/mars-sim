/*
 * Mars Simulation Project
 * FieldStudyMeta.java
 * @date 2025-07-06
 * @author Barry Evans
 */
package com.mars_sim.core.mission.predefined;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.mars_sim.core.data.RatingScore;
import com.mars_sim.core.goods.GoodsManager.CommerceType;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.map.location.Direction;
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
import com.mars_sim.core.person.ai.task.util.Worker;
import com.mars_sim.core.science.ScienceType;
import com.mars_sim.core.science.ScientificStudy;
import com.mars_sim.core.science.StudyStatus;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.tool.RandomUtil;
import com.mars_sim.core.vehicle.VehicleType;

/**
 * Class for field study meta missions.
 */
public class FieldStudyMeta extends AbstractMetaMission {

	private static final Set<JobType> PREFERRED_WORKER_JOBS = Set.of(JobType.AREOLOGIST, JobType.ASTRONOMER,
							JobType.ASTROBIOLOGIST, JobType.BOTANIST, JobType.CHEMIST, JobType.METEOROLOGIST, JobType.PILOT);

	private static final String PRI_STUDY_BASE = "study.primary";
	private static final String COL_STUDY_BASE = "study.collaborative";
	private static final String PROGRESS_BASE = "progress";
	private static final int WEIGHT = 5;
	private static final double BASE_SCORE = 10;

	private static final int SITE_TIME = 750;

	// Status a study can be in while it is ongoing
	public static final Set<StudyStatus> ACCEPTABLE_STUDY_STATUS = Set.of(StudyStatus.INVITATION_PHASE, StudyStatus.RESEARCH_PHASE);

	private final ScienceType scienceType;

	public static FieldStudyMeta createBiology() {
		return new FieldStudyMeta(MissionType.BIOLOGY, 
				Set.of(JobType.ASTROBIOLOGIST, JobType.BOTANIST, JobType.CHEMIST),
				ScienceType.ASTROBIOLOGY);
	}

    public static FieldStudyMeta createAreology() {
        return new FieldStudyMeta(MissionType.AREOLOGY, 
				Set.of(JobType.AREOLOGIST, JobType.CHEMIST, JobType.PHYSICIST, JobType.METEOROLOGIST, JobType.ASTROBIOLOGIST),
				ScienceType.AREOLOGY);
    }

	public static FieldStudyMeta createMeteorology() {
		return new FieldStudyMeta(MissionType.METEOROLOGY, 
    		 Set.of(JobType.METEOROLOGIST, JobType.PHYSICIST, JobType.CHEMIST, 
    				 JobType.ASTRONOMER, JobType.MATHEMATICIAN, JobType.COMPUTER_SCIENTIST, JobType.AREOLOGIST),
    		 ScienceType.METEOROLOGY);
	}

	public FieldStudyMeta(MissionType type, Set<JobType> preferredLeaderJob,
			ScienceType scienceType) {
		super(type, 3, preferredLeaderJob, PREFERRED_WORKER_JOBS);
		this.scienceType = scienceType;

		setPreferredVehicle(Set.of(VehicleType.EXPLORER_ROVER));
		setPopulationRatio(6);
		setSolThreshold(2);
	}

	/**
	 * Constructs a new instance of the Field Study mission with the given crew and review status.
	 * 
	 * @param crew the roster of crew members for the mission.
	 * @param parameters mission creation parameters.
	 * @return a new instance of the Field Study mission.
	 * @throws MissionCreationException Problem selecting sites for the mission.
	 */
	@Override
	public Mission constructInstance(Roster crew, CreateParameters parameters) throws MissionCreationException {
		var study = determineStudy(crew.leader());
		if (study == null) {
			throw new MissionCreationException("mission.collection.nostudy");
		}

		var range = MissionHelper.getCrewRange(crew, 1, SITE_TIME);
		var startLocation = crew.leader().getAssociatedSettlement().getCoordinates();
		var studyLocation = determineFieldSite(range/2, startLocation);

		// Create the mission using the selected study
		return constructInstance(crew, parameters, study, studyLocation);
	}

	/**
	 * Determine the scientific study used for the mission.
	 * Selected study MUST match the science type of this mission.
	 * 
	 * @param researcher the science researcher.
	 * @return scientific study or null if none determined.
	 */
	private ScientificStudy determineStudy(Person researcher) {
		List<ScientificStudy> possibleStudies = new ArrayList<>();

		// Add primary study if in research phase.
		ScientificStudy primaryStudy = researcher.getResearchStudy().getStudy();
		
		if (primaryStudy != null && isPrimarySuitable(primaryStudy)) {
			// Primary study added twice to double chance of random selection.
			possibleStudies.add(primaryStudy);
			possibleStudies.add(primaryStudy);
		}

		// Add all collaborative studies in research phase.
		for (ScientificStudy collabStudy : researcher.getResearchStudy().getCollabStudies()) {
			
			if (collabStudy != null) {

				boolean isOngoing = ACCEPTABLE_STUDY_STATUS.contains(collabStudy.getPhase());
				if (isOngoing && !collabStudy.isCollaborativeResearchCompleted(researcher)
						&& (scienceType == collabStudy.getScience())) {
					possibleStudies.add(collabStudy);
				}
			}
		}

		// Randomly select study.
		return RandomUtil.getRandomElement(possibleStudies);
	}

	/**
	 * Determine the location of the research site.
	 * 
	 * @param limit the maximum distance of the site from the starting location.
	 * @param startingLocation the starting location for the field study.
	 * @return the coordinates of the determined field site.
	 */
	private Coordinates determineFieldSite(double limit, Coordinates startingLocation) {

		// Determine the research site.
		Direction direction = new Direction(RandomUtil.getRandomDouble(2 * Math.PI));
						
		double siteDistance = RandomUtil.getRandomDouble(limit);
		return startingLocation.getNewLocation(direction, siteDistance);
	}
	
	/**
	 * Constructs a new instance of the Field Study mission with the given crew and review status.
	 * 
	 * @param crew the roster of crew members for the mission.
	 * @param parameters mission creation parameters.
	 * @param study the scientific study associated with the mission.
	 * @param studySite the coordinates of the field study site.
	 * @return a new instance of the Field Study mission.
	 */
	public Mission constructInstance(Roster crew, CreateParameters parameters, ScientificStudy study, Coordinates studySite) {
		List<MissionStep> plan = new ArrayList<>();

		var mission = new MissionVehicleProject(null, getType(), 10, crew);
		var homeBase = crew.leader().getAssociatedSettlement();

		// Identify the study site
		var startLocation = homeBase.getCoordinates();
		var navPoint = new NavPoint(studySite, "Study site", startLocation);
    	plan.add(new MissionTravelStep(mission, navPoint));

		// Build the study step
		var studyStep = new FieldStudyStep(mission, study, SITE_TIME);
		plan.add(studyStep);

		// Return home
		plan.add(new MissionTravelStep(mission, new NavPoint(homeBase, studySite)));
        mission.setMissionSteps(plan, parameters);  
		
        return mission;
	}

	/**
	 * Get the science type for this field study meta mission.
	 */
	public ScienceType getScienceType() {
		return scienceType;
	}

	@Override
	public RatingScore getProbability(Person person) {

		// Check if mission is possible for person based on their circumstance.
		Settlement settlement = person.getAssociatedSettlement();
		
		JobType jobType = person.getMind().getJobType();

		if (determineStudy(person) == null
			|| !person.isInSettlement()
			|| !getPreferredLeaderJob().contains(jobType)) {
			return RatingScore.ZERO_RATING;
		}
		
		// Get available rover.
		var rover = selectVehicle(settlement);
		if (rover == null) {
			return RatingScore.ZERO_RATING;
		}
		
		RatingScore missionProbability = null;
		
		// Add probability for researcher's primary study (if any).
		ScientificStudy primaryStudy = person.getResearchStudy().getStudy();
		
		if (primaryStudy != null && isPrimarySuitable(primaryStudy)) {
			double newBase = BASE_SCORE + WEIGHT;
			
			missionProbability = new RatingScore(PRI_STUDY_BASE, newBase);
			switch(primaryStudy.getPhase()) {
				case INVITATION_PHASE -> missionProbability.addModifier(PROGRESS_BASE, 1.5);
				case RESEARCH_PHASE -> missionProbability.addModifier(PROGRESS_BASE, 2);
				case PAPER_PHASE -> missionProbability.addModifier(PROGRESS_BASE, 1.5);
				default -> {
					// No modifier for other phases
				}
			}
		}
		
		// Add probability for each study researcher is collaborating on.
		var collabStudies = getSuitableCollaborativeStudies(person);
		if (!collabStudies.isEmpty()) {
			var newBase =  BASE_SCORE + (collabStudies.size() * (WEIGHT/2D));
		
			if (missionProbability == null)
				missionProbability = new RatingScore(COL_STUDY_BASE, newBase);
			else
				missionProbability.addBase(COL_STUDY_BASE, newBase);
		}
		
		if (missionProbability == null) {
			return RatingScore.ZERO_RATING;
		}

		// Crowding modifier
		int crowding = settlement.getIndoorPeopleCount() - settlement.getPopulationCapacity();
		if (crowding > 0) missionProbability.addModifier(OVER_CROWDING, crowding + 1D);

		// Job modifier.
		missionProbability.addModifier(LEADER, getLeaderSuitability(person));
		missionProbability = applyCommerceAverage(missionProbability, settlement, CommerceType.TOURISM,
													CommerceType.RESEARCH);

		// if introvert, score  0 to  50 --> -2 to 0
		// if extrovert, score 50 to 100 -->  0 to 2
		// Reduce probability if introvert
		int extrovert = person.getExtrovertmodifier();
		missionProbability.addModifier(PERSON_EXTROVERT, (1D + extrovert/2.0));

		missionProbability.applyRange(0, LIMIT);
		
	    return missionProbability;
	}

	/**
	 * Checks if the given scientific study is suitable as the primary study for the researcher.
	 * @param study The scientific study to check.
	 * @return true if the study is suitable as the primary study for the researcher, false otherwise.
	 */
	private boolean isPrimarySuitable(ScientificStudy study) {
		return ACCEPTABLE_STUDY_STATUS.contains(study.getPhase())
					&& !study.isPrimaryResearchCompleted()
					&& (scienceType == study.getScience());
	}

	/**
	 * Gets the list of collaborative studies suitable for the researcher.
	 * @param researcher The researcher to check for suitable collaborative studies.
	 * @return A list of suitable collaborative studies for the researcher.
	 */
	private List<ScientificStudy> getSuitableCollaborativeStudies(Person researcher) {
		return researcher.getResearchStudy().getCollabStudies().stream()
			.filter(collabStudy -> ACCEPTABLE_STUDY_STATUS.contains(collabStudy.getPhase()))
			.filter(collabStudy -> !collabStudy.isCollaborativeResearchCompleted(researcher))
			.filter(collabStudy -> scienceType == collabStudy.getScience())
			.toList();
	}

	@Override
	public double getWorkerSuitability(Worker member) {
		double result = super.getWorkerSuitability(member);

		if ((result > 0D) && (member instanceof Person person)) {
			// Add modifier based on their knowledhe of the specific science
			var knowledge = person.getResearchStudy().getScientificAchievement(scienceType);
			result *= 1 + (knowledge/100.0);
		}

		return result;
	}
}