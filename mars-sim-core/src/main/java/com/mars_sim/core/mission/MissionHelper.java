/**
 * Mars Simulation Project
 * MissionHelper.java
 * @date 2026-12-01
 * @author Barry Evans
 */
package com.mars_sim.core.mission;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.mars_sim.core.SimulationConfig;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.mission.MetaMission.Roster;
import com.mars_sim.core.person.ai.task.util.Worker;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.time.MarsTime;
import com.mars_sim.core.vehicle.Rover;
import com.mars_sim.core.vehicle.Vehicle;
import com.mars_sim.core.vehicle.task.OperateVehicle;

/**
 * Static helper class to provide methods for mission-related calculations and operations.
 */
public class MissionHelper {
	// This the factor to adjust the crew's average speed for mission planning purposes.
    private static final double SPEED_FACTOR = 0.8;

	private MissionHelper() {
    /* This utility class should not be instantiated */
    }

    
	/**
	 * Calculates the maximum range the crew can travel based on the number of sites and time per site.
	 * Ig considers the driving speed of all members in the crew.
	 * 
	 * @param crew Crew undertaking the mission.
	 * @param numSites Number of visited sites.
	 * @param timePerSite Time allocated per site.
	 * @return Maximum range the crew can travel in KM
	 */
	public static double getCrewRange(Roster crew, int numSites, double timePerSite) {
		Rover rover = (Rover)crew.vehicle();	
		double theorticalMaxRange = rover.getEstimatedRange();

		// Get the maximum travel time this rover can support this crew
		double maxTripMSols = getMaxTripTime(rover, crew.members().size() + 1, true);

		// What is the average speed of this crew and vehicle
		double aveKMPH = getCrewAverageSpeed(crew) * SPEED_FACTOR;

		// Determining the actual traveling range.
		double maxDriveMSols = maxTripMSols - (numSites * timePerSite);
		double aveKMPerMSol = aveKMPH / MarsTime.MILLISOLS_PER_HOUR;
		double possibleRange = maxDriveMSols * aveKMPerMSol;
		return Math.min(theorticalMaxRange, possibleRange);
	}

	/**
	 * Short method to calculate the average speed of the crew including the leader.
	 * @param crew Crew undertaking the mission.
	 * @return Average speed of the crew including the leader.
	 */
	public static double getCrewAverageSpeed(Roster crew) {
		List<Worker> m = new ArrayList<>(crew.members());
		m.add(crew.leader());
		return getCrewAverageSpeed((Rover)crew.vehicle(), m);
	}

	/**
	 * Get the average speed of the crew based on the vehicle and its members.
	 * @param rover The vehicle used by the crew.
	 * @param members The members of the crew.
	 * @return The average speed of the crew in km/h
	 */
	private static double getCrewAverageSpeed(Rover rover, Collection<? extends Worker> members) {
		return members.stream()
			.mapToDouble(member -> OperateVehicle.getAverageVehicleSpeed(rover, member))
			.average().orElse(0D);
	}

	
	/**
	 * Gets the time limit of the trip based on life support capacity.
	 *
	 * @param useBuffer use time buffer in estimation if true.
	 * @return time (millisols) limit.
	 */
	public static double getMaxTripTime(Rover rover, int memberNum, boolean useBuffer) {

		double timeLimit = Double.MAX_VALUE;
		var roverRH = rover.getEquipmentInventory();

		var personConfig = SimulationConfig.instance().getPersonConfig();

		// Check food capacity as time limit.
		double foodConsumptionRate = personConfig.getFoodConsumptionRate();
		double foodCapacity = roverRH.getSpecificCapacity(ResourceUtil.FOOD_ID);
		double foodTimeLimit = foodCapacity / (foodConsumptionRate * memberNum);
		if (foodTimeLimit < timeLimit) {
			timeLimit = foodTimeLimit;
		}

		// Check water capacity as time limit.
		double waterConsumptionRate = personConfig.getWaterConsumptionRate();
		double waterCapacity = roverRH.getSpecificCapacity(ResourceUtil.WATER_ID);
		double waterTimeLimit = waterCapacity / (waterConsumptionRate * memberNum);
		if (waterTimeLimit < timeLimit) {
			timeLimit = waterTimeLimit;
		}

		// Check oxygen capacity as time limit.
		double oxygenConsumptionRate = personConfig.getNominalO2ConsumptionRate();
		double oxygenCapacity = roverRH.getSpecificCapacity(ResourceUtil.OXYGEN_ID);
		double oxygenTimeLimit = oxygenCapacity / (oxygenConsumptionRate * memberNum);
		if (oxygenTimeLimit < timeLimit) {
			timeLimit = oxygenTimeLimit;
		}

		// Convert timeLimit into millisols and use error margin.
		timeLimit = (timeLimit * 1000D);
		if (useBuffer) {
			timeLimit /= Vehicle.getLifeSupportRangeErrorMargin();
		}
		
		return timeLimit;
	}

    /**
     * This take a list of object <T> and returns a minimal path based on the home location and the function f.
     * @param <T> The object that represents a location to be considered in the minimal path calculation.
     * @param startLocation The starting & ending location for the minimal path calculation.
     * @param origList The original list of objects to be considered for the minimal path.
     * @param resolver A function that maps an object of type T to its corresponding Coordinates.
     * @return A list of objects representing the minimal path based on the home location and the function f.
     */
    public static <T> List<T> getMinimalPath(Coordinates startLocation, List<T> origList,
            Function<T, Coordinates> resolver) {
    

		List<T> unorderedSites = new ArrayList<>(origList);
		List<T> orderedSites = new ArrayList<>(unorderedSites.size());
		Coordinates currentLocation = startLocation;
		while (!unorderedSites.isEmpty()) {
            T closestSite = null;
            Coordinates closestCoord = null;
            if (unorderedSites.size() == 1) {
                // Only one site left, add it to the ordered list and break.
                closestSite = unorderedSites.get(0);
                closestCoord = resolver.apply(closestSite);
            }
            else {
                double shortestDistance = 0D;
                for(T site : unorderedSites) {
                    Coordinates siteCoord = resolver.apply(site);
                    double distance = siteCoord.getDistance(currentLocation);
                    if ((closestSite == null) || distance < shortestDistance) {
                        closestSite = site;
                        closestCoord = siteCoord;
                        shortestDistance = distance;
                    }
                }
            }
           
            // Move the next closest site to the ordered list.
			unorderedSites.remove(closestSite);
			orderedSites.add(closestSite);
			currentLocation = closestCoord;
		}

		return orderedSites;
    }

	/**
	 * How log does it take this crew to travel a given distance
	 * @param vehicle The vehicle being used for travel.
	 * @param members The crew members traveling in the vehicle.
	 * @param distance The distance to be traveled in Km
	 * @return The estimated travel time in mSols.
	 */
	public static double getTimeToTravel(Vehicle vehicle, Collection<Worker> members, double distance) {
		double aveKMPH;

        if (vehicle instanceof Rover rover) {
            aveKMPH = getCrewAverageSpeed(rover, members);
        }
        else {
            aveKMPH = vehicle.getVehicleSpec().getBaseSpeed();
        }
        
		if (aveKMPH > 0) {
			return (distance / (aveKMPH * SPEED_FACTOR)) * MarsTime.MILLISOLS_PER_HOUR;
		}
        return 0D;
	}

	/**
	 * Convert a vehicle's inventory into a Supplies manifest. 
	 * All contents except oxygen and the vehicle's fuel type will be included.
	 * They are added as non-mandatory items in the manifest.
	 * @param v Vehicle whose inventory is to be converted into a Supplies manifest.
	 * @return A SuppliesManifest representing the vehicle's inventory excluding oxygen and fuel.
	 */
    public static SuppliesManifest createUnloadingManifest(Vehicle v) {
		var manifest = new SuppliesManifest();

        var vo = v.getEquipmentInventory();

		// Exclude oxygen and the vehicle's fuel type from unloading
		Set<Integer> excludedResources = Set.of(ResourceUtil.OXYGEN_ID,
												v.getVehicleSpec().getFuelType());

        // Add Amounts
        vo.getAllAmountResourceStoredIDs().stream()
            .filter(id -> !excludedResources.contains(id))
            .forEach(id -> manifest.addAmount(id, vo.getAllAmountResourceStored(id), false));
            
        // Add Equipment
        vo.getEquipmentSet().stream()
            .map(id -> id.getEquipmentType().getResourceID())
            .collect(Collectors.toMap(s -> s, s -> 1, Integer::sum))
            .forEach((id, count) -> manifest.setMinEquipment(id, count, false));

		// Add all items
		vo.getItemResourceIDs().stream()
			.filter(id -> !excludedResources.contains(id))
			.forEach(id -> manifest.setMinItem(id, vo.getItemResourceStored(id), false));
		return manifest;
    }
}
