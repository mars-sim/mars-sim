/**
 * Mars Simulation Project
 * MissionHelper.java
 * @date 2026-12-01
 * @author Barry Evans
 */
package com.mars_sim.core.mission;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.mission.MetaMission.Roster;
import com.mars_sim.core.time.MarsTime;
import com.mars_sim.core.vehicle.Rover;
import com.mars_sim.core.vehicle.task.OperateVehicle;

/**
 * Static helper class to provide methods for mission-related calculations and operations.
 */
public class MissionHelper {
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
	 * @return Maximum range the crew can travel.
	 */
	public static double getCrewRange(Roster crew, int numSites, double timePerSite) {
		Rover rover = (Rover)crew.vehicle();	
		double theorticalMaxRange = rover.getEstimatedRange();
		double theoreticalMaxTripTime = rover.getTotalTripTimeLimit(true);

		double totalDriveSpeed = OperateVehicle.getAverageVehicleSpeed(rover, crew.leader());
		totalDriveSpeed += crew.members().stream()
				.mapToDouble(member -> OperateVehicle.getAverageVehicleSpeed(rover, member))
				.sum();
		double aveDriveSpeed = totalDriveSpeed / (crew.members().size() + 1);

		// Determining the actual traveling range.
		double possibleRange = getTripTimeRange(numSites, timePerSite, theoreticalMaxTripTime, aveDriveSpeed);
		return Math.min(theorticalMaxRange, possibleRange);
	}

	/**
	 * Gets the range of a trip based on its time limit and exploration sites.
	 *
	 * @param numSites
	 * @param currentSiteTime
	 * @param tripTimeLimit time (millisols) limit of trip.
	 * @param averageSpeed  the average speed of the vehicle.
	 * @return range (km) limit.
	 */
	private static double getTripTimeRange(int numSites, double timePerSite, double tripTimeLimit, double averageSpeed) {
		double tripTimeTravellingLimit = tripTimeLimit - (numSites * timePerSite);
		double millisolsInHour = MarsTime.convertSecondsToMillisols(60D * 60D);
		double averageSpeedMillisol = averageSpeed / millisolsInHour;
		return tripTimeTravellingLimit * averageSpeedMillisol;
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
}
