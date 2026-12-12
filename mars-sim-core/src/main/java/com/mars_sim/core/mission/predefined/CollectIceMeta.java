/**
 * Mars Simulation Project
 * CollectIceMeta.java
 * @date 2026-12-02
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
 * A meta mission for the Collect resource missions.
 */
public class CollectIceMeta extends CollectResourceMeta {

	private static final Set<JobType> PREFERRED_LEADER_JOBS = Set.of(JobType.CHEMIST, JobType.ASTROBIOLOGIST,
			JobType.METEOROLOGIST, JobType.AREOLOGIST);
	
	/** Number of barrels required for the ice collection. */
	public static final int ICE_BARRELS = 6;
	
	public CollectIceMeta() {
		super(MissionType.COLLECT_ICE, PREFERRED_LEADER_JOBS, ResourceUtil.ICE_ID,
						EquipmentType.BARREL, ICE_BARRELS);
	}

	/**
	 * Gets the collection rate of ice at the specified location based on the terrain elevation.
	 * @param terrainElevation the terrain elevation at the location.
	 * @param newLocation the coordinates of the location.
	 * @return the collection rate of ice at the specified location.
	 */
	protected double getCollectionRate(TerrainElevation terrainElevation, Coordinates newLocation) {
		return terrainElevation.obtainIceCollectionRate(newLocation);
	}

	/**
	 * Gets the collection value for this type at the specified settlement.
	 * @param settlement the settlement to get the collection value for.
	 * @return the collection value for collection at the specified settlement.
	 */
	protected double getSettlementCollectionValue(Settlement settlement) {
		return settlement.getIceDigValueCache();
	}
}
