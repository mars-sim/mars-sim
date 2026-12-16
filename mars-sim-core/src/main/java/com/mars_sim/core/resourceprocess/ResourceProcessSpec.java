/*
 * Mars Simulation Project
 * ResourceProcessSpec.java
 * @date 2026-09-27
 * @author Barry Evans
 */
package com.mars_sim.core.resourceprocess;

import java.io.Serializable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.apache.commons.math3.util.Precision;

/**
 * The ResourceProcessSpec class represents the specification of a process of converting one set of
 * resources to another. This object is shared amongst ResourceProcess of the same type.
 */
public class ResourceProcessSpec implements Serializable{

	private static final long serialVersionUID = 1L;

	private static final double MIN_PERC = 0.25;

	private boolean defaultOn;
	/** How long does it take to complete the process */
	private int processTime = 750;
	/** The work time required to toggle this process on or off. */
	private int workTime = 10;
	
	private double kWRequired;
	
	private double weight;

	private String name;
	
	private Map<Integer, Double> baseInputRates;
	private Map<Integer, Double> baseOutputRates;
	private Map<Integer, Double> minimumInputs;

	// Cache some aggregate values
	private Set<Integer> ambientResources;
	private Set<Integer> wasteResources;
	private Set<Integer> coreResources;

	/**
	 * Constructor.
	 * 
	 * @param name
	 * @param kWRequired
	 * @param processTime
	 * @param workTime
	 * @param defaultOn
	 */
	ResourceProcessSpec(String name, double kWRequired, double weight, int processTime, int workTime, boolean defaultOn) {
		this.defaultOn = defaultOn;
		this.name = name;
		this.baseInputRates = new HashMap<>();
		this.baseOutputRates = new HashMap<>();
		this.minimumInputs = new HashMap<>();

		this.wasteResources = new HashSet<>();
		this.ambientResources = new HashSet<>();
		this.coreResources = new HashSet<>();
		
		this.kWRequired = kWRequired;
		this.weight = weight;
		this.processTime = processTime;
		this.workTime = workTime;
	}

	/**
	 * Adds a base input resource rate.
	 *
	 * @param resource the amount resource.
	 * @param rate     base input resource rate (kg/millisol)
	 * @param ambient  is resource from available from surroundings? (air)
	 * 
	 * @apiNote Already converted the RATE from kg/sol to rate to kg/millisol
	 */
	void addBaseInputResourceRate(Integer resource, double rate, boolean ambient) {
		if (ambient) {
			ambientResources.add(resource);
		}
		else {
			double minAmount = rate * (processTime/1000D) * MIN_PERC;
			minAmount = Precision.round(minAmount, 4);
			minimumInputs.put(resource, minAmount);
		}

		baseInputRates.put(resource, rate);
	}

	/**
	 * Adds a base output resource rate.
	 *
	 * @param resource the amount resource.
	 * @param rate     base output resource rate (kg/millisol)
	 * @param waste    is resource waste material not to be stored?
	 * @param core	   is this a core output resource ?
	 * 
	 * @apiNote Already converted the RATE from kg/sol to rate to kg/millisol
	 */
	void addBaseOutputResourceRate(Integer resource, double rate, boolean waste, boolean core) {
		if (waste) {
			wasteResources.add(resource);
		}
		if (core) {
			coreResources.add(resource);
		}

		baseOutputRates.put(resource, rate);
	}

	
	
	public String getName() {
		return name;
	}

	/**
	 * Gets a set of input resources for this process.
	 * 
	 * @return
	 */
	public Set<Integer> getInputResources() {
		return baseInputRates.keySet();
	}

	/**
	 * Gets the base input resource rate for a given resource.
	 *
	 * @return rate in kg/millisol.
	 */
	public double getBaseInputRate(Integer resource) {
		return baseInputRates.get(resource);
	}
	
	/**
	 * Gets the minimum input resource rate for a given resource.
	 *
	 * @return Amount required
	 */
	public Map<Integer, Double> getMinimumInputs() {
		return minimumInputs;
	}

	/**
	 * Checks if resource is an ambient input.
	 *
	 * @param resource the resource to check.
	 * @return true if ambient resource.
	 */
	public boolean isAmbientInputResource(Integer resource) {
		return ambientResources.contains(resource);
	}

	/**
	 * Gets a set of output resources from this process.
	 * 
	 * @return
	 */
	public Set<Integer> getOutputResources() {
		return baseOutputRates.keySet();
	}
	
	/**
	 * Gets the base output resource rate for a given resource.
	 *
	 * @return rate in kg/millisol.
	 */
	public double getBaseOutputRate(Integer resource) {
		var value = baseOutputRates.get(resource);
		if (value != null) {
			return value.doubleValue();
		}
		return 0D;
	}

	/**
	 * Checks if resource is a waste output.
	 *
	 * @param resource the resource to check.
	 * @return true if waste output.
	 */
	public boolean isWasteOutputResource(Integer resource) {
		return wasteResources.contains(resource);
	}

	/**
	 * Checks if resource is a core output.
	 *
	 * @param resource the resource to check.
	 * @return true if core output.
	 */
	public boolean isCoreOutputResource(Integer resource) {
		return coreResources.contains(resource);
	}
	
	/**
	 * Gets the kW required for this process.
	 * 
	 * @return
	 */
	public double getkWRequired() {
		return kWRequired;
	}

	/**
	 * Gets the weight for this process.
	 * 
	 * @return
	 */
	public double getWeight() {
		return weight;
	}
	
    /**
     * Sets the weight of this process.
     * 
     * @param newWeight
     */
    public void setWeight(double newWeight) {
    	if (weight > 1)
    		weight = 1.0;
    	else 
    		weight = newWeight;
    }
    
	/**
	 * Gets the time to complete this process.
	 * 
	 * @return Number of msol
	 */
	public int getProcessTime() {
		return processTime;
	}

	/**
	 * Gets the work time needed on this process.
	 * 
	 * @return
	 */
	public int getWorkTime() {
		return workTime;
	}

	/**
	 * Is this process on by default ?
	 * 
	 * @return
	 */
	public boolean getDefaultOn() {
		return defaultOn;
	}
	
	/**
	 * Set this process to be on by default.
	 * 
	 * @param value
	 */
	public void setDefault(boolean value) {
		defaultOn = value;
	}
}
