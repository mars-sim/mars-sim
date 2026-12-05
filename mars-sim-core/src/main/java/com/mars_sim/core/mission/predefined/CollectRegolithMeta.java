/*
 * Mars Simulation Project
 * CollectRegolithMeta.java
 * @date 2026-12-05
 * @author Barry Evans
 */
package com.mars_sim.core.mission.predefined;

import java.util.Set;

import com.mars_sim.core.environment.TerrainElevation;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.person.ai.job.util.JobType;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.structure.Settlement;

/**
 * A meta mission for the CollectRegolith mission.
 */
public class CollectRegolithMeta extends CollectResourceMeta {

	private static final Set<JobType> PREFERRED_LEADER_JOBS = Set.of(JobType.ARCHITECT, JobType.CHEMIST, JobType.ENGINEER);
	
	/** Number of large bags required for the mission. */
	public static final int REQUIRED_LARGE_BAGS = 6;

	public CollectRegolithMeta() {
		super(MissionType.COLLECT_REGOLITH, PREFERRED_LEADER_JOBS, ResourceUtil.REGOLITH_ID,
						EquipmentType.BAG, REQUIRED_LARGE_BAGS);
	}

	/**	(non-Javadoc)
	 * Get the collection rate for regolith at the specified location.
	 * @param terrainElevation The terrain elevation at the location.
	 * @param newLocation The coordinates of the location.
	 * @return The collection rate for regolith at the location.
	 */
	@Override
	protected double getCollectionRate(TerrainElevation terrainElevation, Coordinates newLocation) {
		return terrainElevation.obtainRegolithCollectionRate(newLocation);
	}

	/**
	 * Score for the settlement's regolith collection potential.
	 * @param settlement The settlement to evaluate.
	 * @return The collection value for regolith at the settlement.
	 */
	@Override
	protected double getSettlementCollectionValue(Settlement settlement) {
		return settlement.getRegolithDigValueCache();
	}
}
