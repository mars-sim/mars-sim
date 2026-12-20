/*
 * Mars Simulation Project
 * FieldStudyStep.java
 * @date 2026-12-15
 * @author Barry Evans
 */
package com.mars_sim.core.mission.predefined;

import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.logging.SimLogger;
import com.mars_sim.core.mission.MissionObjective;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.mission.objectives.FieldStudyObjectives;
import com.mars_sim.core.mission.steps.EVAMissionStep;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.project.Stage;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.science.ScienceType;
import com.mars_sim.core.science.ScientificStudy;
import com.mars_sim.core.science.task.MeteorologyStudyFieldWork;
import com.mars_sim.core.science.task.ScientificStudyFieldWork;
import com.mars_sim.core.vehicle.Rover;

/**
 * This represents a mission step for conducting a field study as part of a scientific research project on Mars.
 */
public class FieldStudyStep extends EVAMissionStep {

    private static final SimLogger logger = SimLogger.getLogger(FieldStudyStep.class);

    private static final long serialVersionUID = 1L;

	/** How many specimen boxes per mission member */
	private static final int SPECIMEN_BOX_MEMBER = 4;

    private final FieldStudyObjectives objective;
    private final ScientificStudy study;

    /**
     * Constructor for the FieldStudyStep.
     * @param parent The parent mission vehicle project
     * @param study The scientific study associated with this field study step
     * @param siteMSols The time allocated for the visit in mSols
     */
    public FieldStudyStep(MissionVehicleProject parent, ScientificStudy study, int siteMSols) {
        super(parent, Stage.ACTIVE, "Study " + study.getName(), siteMSols);

        this.study = study;
        objective = new FieldStudyObjectives(study, study.getScience(), siteMSols);
    }

    /**
     * A Worker wants to execute some work for this mission step.
     * @param worker The Worker that is active
     * @return true if the Worker did some work, false if there was nothing to do
     */
    @Override
    protected boolean executeEVA(Person worker) {
        // Must be a Person
        var leadResearcher = study.getPrimaryResearcher();
        var vehicle = (Rover)getVehicle();

        // Do EVA to perform study
        var scienceType = study.getScience();
        var newTask = switch(scienceType) {
            case ASTROBIOLOGY, AREOLOGY -> ScientificStudyFieldWork.createFieldStudy(scienceType, worker, leadResearcher,
                                                    study, vehicle);
            case METEOROLOGY -> new MeteorologyStudyFieldWork(worker, leadResearcher, study, vehicle);
            default -> {
                logger.warning(worker, "Unsupported science type: " + scienceType);
                yield null;
                }
        };
                           
        if (newTask == null) {
            return false;
        }
        return assignTask(worker, newTask);
    }

    /**
     * Calculates what resources are needed for this study.
     * 
     * @param includeOptionals Add optional resources to the manifest
     * @param resources Place to hold the order
     */
    @Override
    protected void getRequiredResources(SuppliesManifest resources, boolean includeOptionals) {
        if (study.getScience() == ScienceType.METEOROLOGY) {
            resources.setMinEquipment(EquipmentType.SPECIMEN_BOX.getResourceID(),
						            getMission().getMembers().size() * SPECIMEN_BOX_MEMBER, true);
        }
        super.getRequiredResources(resources, includeOptionals);
    }

    /**
     * Return the objective for visiting a site.
     */
    @Override
    public MissionObjective getObjective() {
        return objective;
    }
}
