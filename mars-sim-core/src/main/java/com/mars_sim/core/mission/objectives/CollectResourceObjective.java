/*
 * Mars Simulation Project
 * CollectResourceObjective.java
 * @date 2025-06-15
 * @author Barry Evans
 */
package com.mars_sim.core.mission.objectives;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

import com.mars_sim.core.mission.MissionObjective;

/**
 *  This class represents an objective for collecting resources during a mission.
 *  It tracks the amount of resources collected at various sites and cumulatively.
 */
@SuppressWarnings("serial")
public class CollectResourceObjective implements MissionObjective {
	
    private final String name;
    private final double siteGoal;

    /** 
     * Statistics for a specific site, including the number of visits and the amount collected.
     */
    public record SiteStat(int visits, double collected) implements Serializable {
        private SiteStat addCollected(double collected) {
            return new SiteStat(this.visits + 1, this.collected + collected);
        }
    }

	/** The cumulative amount (kg) of resources collected per site */
	private final Map<String, SiteStat> amountCollectedBySite = new HashMap<>();

	/** The cumulative amount (kg) of resources collected across all sites. */
	private final Map<Integer, Double> cumulativeCollectedByID = new HashMap<>();

    /**
     * Constructor.
     * 
     * @param siteResourceGoal 
     */
    public CollectResourceObjective(double siteResourceGoal) {
        this.name = "Collect Resources";
        this.siteGoal = siteResourceGoal;
    }

    @Override
    public String getName() {
        return name;
    }

    /**
     * Gets the cumulative amount of resources collected so far.
     * 
     * @return
     */
    public Map<Integer, Double> getResourcesCollected() {
        return cumulativeCollectedByID;
    }

    /**
     * Gets the cumulative amount of resources collected at each site.
     * 
     * @return
     */
    public Map<String, SiteStat> getCollectedAtSites() {
        return amountCollectedBySite;
    }

    /**
     * Records the amount of resources collected at a specific site. This updates the perSite and perResource totals.
     * 
     * @param site Site where the resources were collected.
     * @param resourceId  ID of the resource collected.
     * @param collected  Amount of resources collected (in kg).
     */
    public void recordResourceCollected(String site, int resourceId, double collected) {
        var newStats = amountCollectedBySite.get(site);
        if (newStats == null) {
            newStats = new SiteStat(1, collected);
        }
        else {
            newStats = newStats.addCollected(collected);
        }
        amountCollectedBySite.put(site, newStats);

		cumulativeCollectedByID.merge(resourceId, collected, Double::sum);

    }

    /**
     * Gets the collection goal (resources in [kg]) at each site.
     * 
     * @return
     */
    public double getSiteResourceGoal() {
        return siteGoal;
    }

    /**
     * How much more of the resource is needed at the specified site.
     * @param siteName Site name to check
     * @return The amount of the resource still needed at the specified site.  
     */
    public double getResourceNeeded(String siteName) {
        var stat = amountCollectedBySite.get(siteName);
        double collected = stat == null ? 0D : stat.collected();
        double remaining = siteGoal - collected;
        return Math.max(remaining, 0D);
    }
}
