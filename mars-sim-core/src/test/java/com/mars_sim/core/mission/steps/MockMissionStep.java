package com.mars_sim.core.mission.steps;

import com.mars_sim.core.mission.MissionStep;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.ai.task.util.Worker;
import com.mars_sim.core.project.Stage;
import com.mars_sim.core.resource.SuppliesManifest;

/**
 * Dummy mission step for testing purposes. It is executed a specified number of times before completing.
 */
public class MockMissionStep extends MissionStep {
    private int expectedCalls;
    private final double mSolDuration;

    /**
     * Constructs a TestMissionStep with the specified project and maximum number of calls before completion.
     * @param project the mission vehicle project associated with this step
     * @param maxCalls the maximum number of times this step should be executed before completion
     */
    public MockMissionStep(MissionVehicleProject project, int maxCalls) {
        this(project, maxCalls, 0D);
    }

    /**
     * Constructs a TestMissionStep with the specified project and maximum number of calls before completion.
     * @param project the mission vehicle project associated with this step
     * @param maxCalls the maximum number of times this step should be executed before completion
     * @param mSolDuration the duration of this step in Martian sols
     */
    public MockMissionStep(MissionVehicleProject project, int maxCalls, double mSolDuration) {
        super(project, Stage.ACTIVE, "Test Step");
        this.expectedCalls = maxCalls;
        this.mSolDuration = mSolDuration;
    }

    @Override
    protected boolean execute(Worker worker) {
        expectedCalls--;
        if (expectedCalls <= 0) {
            complete(); // Mark the step as complete once the expected number of calls has been reached
        }
        return false;
    }

    
    /**
     * Gets the resources are needed for this travel. Should be vehicle fuel plus food and oxygen.
     */
    @Override
    protected void getRequiredResources(SuppliesManifest manifest, boolean addOptionals) {
        addLifeSupportResource(mSolDuration, addOptionals, manifest);
    }
}
