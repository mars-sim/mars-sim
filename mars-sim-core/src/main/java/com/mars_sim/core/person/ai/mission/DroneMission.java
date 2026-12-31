/*
 * Mars Simulation Project
 * DroneMission.java
 * @date 2024-07-15
 * @author Manny Kung
 */
package com.mars_sim.core.person.ai.mission;

import java.util.logging.Level;

import com.mars_sim.core.logging.SimLogger;
import com.mars_sim.core.mission.MissionHelper;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.person.ai.task.util.TaskPhase;
import com.mars_sim.core.person.ai.task.util.Worker;
import com.mars_sim.core.robot.Robot;
import com.mars_sim.core.robot.ai.task.Charge;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.tool.Msg;
import com.mars_sim.core.vehicle.Drone;
import com.mars_sim.core.vehicle.StatusType;
import com.mars_sim.core.vehicle.Vehicle;
import com.mars_sim.core.vehicle.task.OperateVehicle;
import com.mars_sim.core.vehicle.task.PilotDrone;

public abstract class DroneMission extends AbstractVehicleMission {

	/** default serial id. */
	private static final long serialVersionUID = 1L;

	// default logger.
	private static final SimLogger logger = SimLogger.getLogger(DroneMission.class.getName());

	private boolean unloadStarted = false;

	/**
	 * Constructor with min people and drone. Initiated by MissionDataBean.
	 *
	 * @param missionType    the type of the mission.
	 * @param startingMember the mission member starting the mission.
	 * @param minPeople      the minimum number of people required for mission.
	 * @param drone    
	 *       the drone to use on the mission.
	 */
	protected DroneMission(MissionType missionType, Worker startingMember, Drone drone) {
		// Use VehicleMission constructor.
		super(missionType, startingMember, drone);
	}

	/**
	 * Gets the mission's drone if there is one.
	 *
	 * @return drone or null if none.
	 */
	public final Drone getDrone() {
		return (Drone) getVehicle();
	}

	/**
	 * Gets a new instance of an OperateVehicle task for the mission member.
	 *
	 * @param member the mission member operating the vehicle.
	 * @return an OperateVehicle task for the person.
	 */
	@Override
	protected OperateVehicle createOperateVehicleTask(Worker member, TaskPhase lastOperateVehicleTaskPhase) {
		
		OperateVehicle result = null;
		
		if (member instanceof Person person) {
			
			if (person.isSuperUnfit()) {
	
	        	logger.warning(person, 4_000, "Super unfit to pilot " + getVehicle() + ".");
	        	
	    		boolean areAllOthersUnfit = areAllOthersUnfit(member);	
	
	        	if (areAllOthersUnfit) {
					logger.warning(person, 4_000L, "However, as everyone was unfit to operate " + getDrone() + ", " 
						+ person + " decided to continue/step up to be the pilot.");	
				} 
	        	
	        	else {
		        	// Note: How to take care of the person if he does not have high fatigue but other health issues ?
	        		
		        	logger.warning(person, 4_000, "Super unfit to pilot " + getVehicle() + ".");
				}
			}
			else if (!isNeedsMet(person)) {
	    		// Unable to operate the vehicle
	    		return result;	
			}
		}
        
        else if (member instanceof Robot robot 
				&& robot.getSystemCondition().isLowPower()) {
			logger.warning(robot, 4_000, "Battery at " + robot.getSystemCondition().getBattery().getBatteryPercent() + " %");
			
        	boolean canCharge = assignTask(robot, new Charge(robot, Charge.findStation(robot)));
        	if (canCharge) {
        		logger.log(member, Level.INFO, 4_000,
            			"Instructed to charge up the battery before piloting " + getVehicle() + ".");
            	
    			return null;
        	}
		}
				
		Drone d = getDrone();
		if (d.haveStatusType(StatusType.OUT_OF_FUEL)
				&& d.haveStatusType(StatusType.OUT_OF_BATTERY_POWER)) {
			logger.warning(d, 4_000, "Out of fuel and battery power. Quit assigning the piloting task.");
			return null;
		}
		
		else {
			if (lastOperateVehicleTaskPhase != null) {
				result = new PilotDrone(member, d, getNextNavpoint().getLocation(),
						getCurrentLegStartingTime(), getCurrentLegDistance(), lastOperateVehicleTaskPhase);
			} else {
				result = new PilotDrone(member, d, getNextNavpoint().getLocation(),
						getCurrentLegStartingTime(), getCurrentLegDistance());
			}
		}

		return result;
	}

	/**
	 * Performs the embark from settlement phase of the mission.
	 *
	 * @param member the mission member currently performing the mission
	 */
	@Override
	protected void performDepartingFromSettlementPhase(Worker member) {
		Vehicle v = getVehicle();

		if (v == null) {
			endMission(NO_AVAILABLE_VEHICLE);
			return;
		}

		Settlement settlement = v.getSettlement();
		if (settlement == null) {
			logger.warning(Msg.getString("RoverMission.log.notAtSettlement", getPhase().getName())); //$NON-NLS-1$
			endMission(NO_AVAILABLE_VEHICLE);
			return;
		}

		// While still in the settlement, check if the beacon is turned on and and endMission()
		else if (v.isBeaconOn()) {
			endMission(VEHICLE_BEACON_ACTIVE);
			return;
		}

		// If drone is loaded and everyone is aboard, embark from settlement.
		if (!isDone()) {

			// Set the members' work shift to on-call to get ready. No deadline
			callMembersToMission(0);
			
			// Record the start mass right before departing the settlement
			recordStartingMass();

			// Embark from settlement
			if (v.transfer(unitManager.getMarsSurface())) {
				setPhaseEnded(true);
			}
			else {
				endMissionProblem(v, "Could not transfer to Mars Surface");
			}
		}
	}

	/**
	 * Performs the disembark to settlement phase of the mission.
	 *
	 * @param member              the mission member currently performing the
	 *                            mission.
	 * @param disembarkSettlement the settlement to be disembarked to.
	 */
	@Override
	protected void performDisembarkToSettlementPhase(Worker member, Settlement disembarkSettlement) {
		Vehicle v = getVehicle();
		
		if (v == null)
			return;
		
		logger.log(v, Level.INFO, 10_000,
				"Disemabarked at " + disembarkSettlement.getName() + ".");

		Drone drone = (Drone) v;

		Settlement currentSettlement = v.getSettlement();
		if ((currentSettlement == null) || !currentSettlement.equals(disembarkSettlement)) {
			// If drone has not been parked at settlement, park it.
			v.transfer(disembarkSettlement);
		}

		// Add vehicle to a garage if available.
		boolean canGarage = disembarkSettlement.getBuildingManager().addToGarage(v);
		if (!canGarage) {
			// Park in the vicinity of the settlement outside
			v.findNewParkingLoc();
		}
			
		unloadReleaseDrone(disembarkSettlement, drone);
	}
	
	/**
	 * Unloads and releases the drone.
	 * 
	 * @param disembarkSettlement
	 * @param drone
	 */
	private void unloadReleaseDrone(Settlement disembarkSettlement, Drone drone) {

		if (!unloadStarted) {
			unloadStarted = true;
			var manifest = MissionHelper.createUnloadingManifest(drone);
			drone.setUnloading(manifest);
		}
		else if (!drone.haveStatusType(StatusType.UNLOADING)) {
			// End the phase.
			// Release the drone
			releaseVehicle(drone);
			
			setPhaseEnded(true);
		}
	}
}
