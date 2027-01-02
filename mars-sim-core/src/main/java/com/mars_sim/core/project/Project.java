/**
 * Mars Simulation Project
 * Project.java
 * @date 2023-05-05
 * @author Barry Evans
 */
package com.mars_sim.core.project;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mars_sim.core.logging.SimLogger;
import com.mars_sim.core.person.ai.task.util.Worker;

/**
 * Represents a project that has a number of steps
 */
public class Project<T extends ProjectStep> implements Serializable {
    private static final long serialVersionUID = 1L;

	private static final SimLogger logger = SimLogger.getLogger(Project.class.getName());

    private String name;
    private List<T> steps = new ArrayList<>();
    private int currentStepIdx = -1; // Hold the index to make it easier
    private T currentStep = null;
    private boolean isDone = false;
    private String abortReason = null;

    public Project(String name) {
        this.name = name;
    }

    /**
     * Get the name of the Project
     * @return
     */
    public String getName() {
        return name;
    }

    
    /**
     * Chnage the name of the project
     * @param name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Get the current stage
     * @return
     */
    public Stage getStage() {
        Stage stage = Stage.WAITING;
        if (isDone) {
            stage = Stage.DONE;
        }
        else if (abortReason != null) {
            stage = Stage.ABORTED;
        }
        else if (currentStep != null) {
            stage = currentStep.getStage();
        }
        return stage;
    }

    /**
     * A worker executes the project
     * @param worker
     * @return Step has allocated a Task
     */
    public boolean execute(Worker worker) {
        if (steps.isEmpty()) {
            // Mission is still building
            logger.warning("Project " + getName() + " has no steps to execute.");
            return false;
        }
        if (currentStep == null) {
            advanceStep();
        }
        return currentStep.execute(worker);
    }

    /**
     * Move on the the next step
     */
    void advanceStep() {
        currentStepIdx++;
        
        if (currentStepIdx >= steps.size()) {
            isDone = true;
            completed(true);
        }
        else {
            currentStep = steps.get(currentStepIdx);
            currentStep.start();
            stepStarted(currentStep);
        }
    }

    /**
     * Callback that this project has completed
     * @param successful
     */
    protected void completed(boolean successful) {
        // Default implementation does nothing. Override to provide notification
    }

    /**
     * Notification that a step has been started. This can be override for notification
     * @param activeStep Step started
     */
    protected void stepStarted(T activeStep) {
        // Default implementation does nothing. Override to provide notification
    }

    /**
     * Notification that a step has been completed. This can be override for notification
     * @param completedStep Step completed
     */
    protected void stepCompleted(T completedStep) {
        // Default implementation does nothing. Override to provide notification
    }

    /**
     * Abort the project
     * @param reason Reason for aborting
     */
    public void abort(String reason) {
        // There should always be a reason
        abortReason = (reason == null ? "No reason" : reason);

        if ((currentStep != null) && !currentStep.isCompleted()) {
            currentStep.complete();
        }
        completed(false);
    }

    /** 
     * Add a step to this project
     * @param step
     * @see ProjectStep#setParent(Project)
     */
    public void addStep(T step) {
        // Check the Stage is now regressing
        if (!steps.isEmpty()) {
            int lastStage = steps.get(steps.size()-1).getStage().ordinal();
            if (lastStage > step.getStage().ordinal()) {
                throw new IllegalArgumentException("The step can not move the Stage backwards" + step.getStage());
            }
        }

        steps.add(step);
        step.setParent(this);
    }

    /**
     * Remove the unexecuted steps and add a new step to the project.
     * @param newSteps Step to replace unexecuted
     */
    public void replanSteps(List<T> newSteps) {
        // Remove all uncompleted steps
        int currentIdx = (currentStepIdx < 0 ? 0 : currentStepIdx);
        steps = new ArrayList<>(steps.subList(0, currentIdx+1));

        // Add the new step
        steps.addAll(newSteps);
    }

    /**
     * Removes a registered step. Can not be a step already executed.
     * 
     * @param oldStep
     * @return Returns false is the step has already been executed
     */
    public boolean removeStep(ProjectStep oldStep) {
        int oldIdx = steps.indexOf(oldStep);
        if (oldIdx >= 0 && (currentStep != null)) {
            int currentIdx = steps.indexOf(currentStep);
            if (oldIdx <= currentIdx) {
                return false;
            }
        }

        return steps.remove(oldStep);
    }

    /**
     * What is the active step currently ?
     * 
     * @return
     */
    public T getCurrentStep() {
        return currentStep;
    }

    /**
     * Is the project finished; either completed or aborted ?
     * 
     * @return Finished
     */
    public boolean isDone() {
        return (isDone || (abortReason != null));
    }

    /**
     * Reason the project was aborted
     * @return Description of the abort reason
     */
    public String getAbortReason() {
        return abortReason;
    }

    /**
     * Gets the steps of the project.
     * @return All steps defined
     */
    public List<T> getSteps() {
        return Collections.unmodifiableList(steps);
    }

    /**
     * Gets the remaining steps of the project.
     * 
     * @return
     */
    public List<T> getRemainingSteps() {
        int start = (currentStepIdx < 0 ? 0 : currentStepIdx);
        return steps.subList(start, steps.size());
    }

    /**
     * A step has completed.
     * 
     * @param completedStep
     */
    void completeStep(T completedStep) {
        stepCompleted(completedStep); // Notify

        // Check not abnormal shutdown of the project
        if (abortReason == null) {
            advanceStep();
        }
    }

    /**
     * Aborts the current step. Marks it as complete and advance.
     */
    public void abortStep() {
       currentStep.complete(); 
    }
}
