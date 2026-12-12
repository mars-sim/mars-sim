/**
 * Mars Simulation Project
 * VisitLandmarkStep.java
 * @date 2026-07-18
 * @author Barry Evans
 */
package com.mars_sim.core.mission.predefined;

import com.mars_sim.core.environment.Landmark;
import com.mars_sim.core.mission.MissionObjective;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.mission.objectives.LandmarkObjective;
import com.mars_sim.core.mission.steps.EVAMissionStep;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.project.Stage;

/**
 * Mission step that involves visiting a Landmark and allowing the crew to explore it.
 * The step will be complete when all crew members have completed their EVA to the Landmark 
 * or the time limit for the step has been reached.
 */
class VisitLandmarkStep extends EVAMissionStep {

    private static final long serialVersionUID = 1L;
    private final LandmarkObjective objective;

    /**
     * Constructor for the VisitLandmarkStep.
     * @param parent The parent mission vehicle project
     * @param landmark The landmark to visit
     * @param visitMSols The time allocated for the visit in mSols
     */
    public VisitLandmarkStep(MissionVehicleProject parent, Landmark landmark, int visitMSols) {
        super(parent, Stage.ACTIVE, "Explore " + landmark.getName(), visitMSols);

        objective = new LandmarkObjective(landmark, getMaxSiteTime(), (int)(visitMSols*0.3D));
    }

    @Override
    protected void start() {
        super.start();

        // Add a zero entry for each member
        var m = getMission();
        m.getMembers().forEach(w -> objective.recordEVA(w, 0D));
        m.fireMissionUpdate(MissionObjective.CHANGE_EVENT, null);
    }

    /**
     * A Worker wants to execute some work for this mission step.
     * @param worker The Worker that is active
     * @return true if the Worker did some work, false if there was nothing to do
     */
    @Override
    protected boolean executeEVA(Person worker) {
        // Must be a Person
        if (!objective.isEVADone(worker)) {
            // Do EVA to visit the landmark
            var newTask = new LandmarkEVA(worker, getMission(), objective);
            return assignTask(worker, newTask);
        }

        // nothing to do
        return false;
    }
    
    /**
     * Return the objective for visiting a site.
     */
    @Override
    public MissionObjective getObjective() {
        return objective;
    }
}