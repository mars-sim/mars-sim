/*
 * Mars Simulation Project
 * GroundPropulsion.java
 * @date 2024-08-06
 * @author Manny KUng
 */
package com.mars_sim.core.vehicle;

import java.io.Serializable;
import java.util.logging.Level;

import com.mars_sim.core.logging.SimLogger;

public class GroundPropulsion extends Propulsion implements Serializable {

	/** Default serial id. */
	private static final long serialVersionUID = 1L;

	/** Default logger. */
	private static SimLogger logger = SimLogger.getLogger(GroundPropulsion.class.getName());

	private static final double TRANSMISSION_EFFICIENCY = 0.85;

	/** Force against Mars surface directly affects the normal force (N = mg) and thus the total frictional force (f = uN) */
	private static final double FORCE_GRAVITY = 3.72;
	
	/** On Mars, the in-situ measured range is 30°–37° (Sullivan et al., 2011, 
	 * from 7 wheel trenches and 20 scuffs by Spirit & Opportunity). ⁠ 
	 * The broader range across all landed missions (Viking, Sojourner, MER, Phoenix) 
	 * is 21°–38°. 
	 */
	private static final double REGOLITH_INTERNAL_FRICTION_ANGLE = (21 - 38) / 2.0; 
	
	/**
	 * Kinetic friction coeff (µ_k) itself is independent of both power and speed. 
	 * It's a property of the two surfaces in contact (tire material + regolith), not of the vehicle.
	 * However, it does sets the ceiling that power and speed must work within.
	 */
	private static final double KINETIC_FRICTION_COEFF = Math.tan(Math.toRadians(REGOLITH_INTERNAL_FRICTION_ANGLE));
	
	private static final double STATIC_FRICTION_COEFF = 0.757;
	
	private double frontalArea;
	
	private Vehicle vehicle;

	/**
	 * Constructor.
	 * 
	 * @param vehicle The vehicle implementing this propulsion
	 * 
	 */
	public GroundPropulsion(Vehicle vehicle) {
		super(vehicle);

		this.vehicle = vehicle;
		
		double width = vehicle.getWidth();
		frontalArea = width * width * .8;
	}

	/**
	 * Drives the rover and calculates overall power and forces acting on it.
	 * 
	 * @param weight
	 * @param vMS
	 * @param uMS
	 * @param airDensity
	 * 
	 * @return
	 */
	public double driveOnGround(double weight, double vMS, double uMS, double airDensity) {
		
		double averageSpeed = (vMS + uMS) / 2;  

		// Gets the terrain angle in radians
		double angle = vehicle.getTerrainGrade();

		double fNormal = weight * Math.cos(angle);
		// Assume road rolling resistance coeff of 0.075 on roads with pebbles/potholes
		// on Mars (typically 0.015 on paved roads on Earth)
		// See https://x-engineer.org/rolling-resistance/
		// The ratio between distance and wheel radius is the rolling resistance
		// coefficient
		// Calculate the force on rolling resistance
		double fRolling = 0.075 * fNormal;

		// See https://x-engineer.org/road-slope-gradient-force/
		// Calculate the gradient resistance or road slope force
		double fRoadSlope = weight * Math.sin(angle);
		
		// Assume fInitialFriction is linearly proportional to weight, 
		
		// Assume staticFriction is inversely proportionally to current average speed 
		
		// double staticFrictionCoeff = 0.757; // kineticFrictionCoeff * 1.0 / (0.5 + averageSpeed);

		// double tractionLimit = KINETIC_FRICTION_COEFF * fNormal;
		
		double fInitialFriction = fNormal * (STATIC_FRICTION_COEFF + KINETIC_FRICTION_COEFF);

		// https://x-engineer.org/aerodynamic-drag
		// Note : Aerodynamic drag force = 0.5 * air drag coeff * air density * vehicle
		// frontal area * vehicle speed ^2
		// N = kg/m3 * m2 * m/s * m/s = kg * m/s2
		double fAeroDrag = 0.5 * 0.5 * airDensity * frontalArea * averageSpeed * averageSpeed;
		// Gets the summation of all the forces acting against the forward motion of the
		// vehicle
		double constantForce = fInitialFriction + fAeroDrag + FORCE_GRAVITY + fRolling + fRoadSlope;

		// if constantForce is +ve, then vehicle must generate that much force to overcome
		// it to propel forward
		// if constantForce is -ve, then vehicle may use regen mode to absorb the force.

		double constantPower = constantForce * vMS / TRANSMISSION_EFFICIENCY;
		
		logger.log(vehicle, Level.INFO, 10_000, "driveOnGround - "
				+ "angle: " + Math.round(angle * 180/Math.PI * 10.0)/10.0 + TWO_WHITESPACES
				+ "constantPower: " + DECIMAL2_KW.format(constantPower/1000.0) + TWO_WHITESPACES
				+ "constantForce: " + DECIMAL1_N.format(constantForce) + TWO_WHITESPACES
				+ "fNormal: " + DECIMAL1_N.format(fNormal) + TWO_WHITESPACES 
				+ "fRolling: " + DECIMAL1_N.format(fRolling) + TWO_WHITESPACES 
				+ "fRoadSlope: " + DECIMAL1_N.format(fRoadSlope) + TWO_WHITESPACES 
				+ "fInitialFriction: " + DECIMAL1_N.format(fInitialFriction) + TWO_WHITESPACES 
				+ "fAeroDrag: " + DECIMAL1_N.format(fAeroDrag) + TWO_WHITESPACES 
				+ "airDensity: " +  DECIMAL3_KG_M3.format(airDensity) + TWO_WHITESPACES
				+ "fRolling: " + DECIMAL1_N.format(fRolling) + TWO_WHITESPACES 
				+ "angle: " + DECIMAL3_RAD.format(angle) + TWO_WHITESPACES
				+ "fRoadSlope: " + DECIMAL1_N.format(fRoadSlope) + TWO_WHITESPACES);

		// Assume constant speed, P = F_T * v / η
		// η, overall efficiency in transmission, normally ranging 0.85 (low gear) - 0.9
		// (direct drive)
		// F_T, forces acting on the car
		// e.g. P = ((250 N) + (400 N)) (90 km/h) (1000 m/km) (1/3600 h/s) / 0.85 =
		// 1.9118 kW

		return constantPower;
	}

	/**
	 * Flies in the air and calculate overall power and forces acting on the flyer.
	 * 
	 * @param caseText
	 * @param angle
	 * @param ascentHeight
	 * @param weight
	 * @param airDensity
	 * @param vMS
	 * @param secs
	 * @return
	 */
	public double flyInAir(String caseText, double angle, double ascentHeight, double weight, double airDensity, double vMS,
			double secs) {
		return 0;
	}
}
