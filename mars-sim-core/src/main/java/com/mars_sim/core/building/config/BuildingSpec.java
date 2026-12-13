/*
 * Mars Simulation Project
 * BuildingSpec.java
 * @date 2024-07-12
 * @author Barry Evans
 */
package com.mars_sim.core.building.config;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.mars_sim.core.building.BuildingCategory;
import com.mars_sim.core.building.ConstructionType;
import com.mars_sim.core.building.function.FunctionType;
import com.mars_sim.core.map.location.BoundedObject;

/**
 * The specification of a certain Building Type.
 *
 */
public class BuildingSpec {
	
	
	public static final String HABITABLE = "habitable";
	public static final String METALLIC_ELEMENT = "metallic element";
	
	/** is the building non-habitable. */
	private boolean isInhabitable = true;
	private boolean isCircular = false;
	
	private final int baseLevel;
	private final int maintenanceTime;
	private final int wearLifeTime;
	
	private final int powerPriority;
	private final double baseFullPowerLoad;
	private final double baseLowPowerLoad;
	private final double presetTemperature;

	private final double length;
	private final double width;
	private double area;
	private String shape;
	
	private final String alignment;
	private final String buildingType;
	private final String description;
	
	/** A set of system scopes affected by malfunction incidents. */
	private final Set<String> systemScopes = new HashSet<>();

	/**
	 * The type of material use for the construction of the wall of a building.
	 * Solid by default 
	 */
	private final ConstructionType constructionType;

	private final Map<FunctionType, FunctionSpec> supportedFunctions;

	private final BuildingCategory category;
	private final String buildingPrefix;
	
	/**
	 * The constructor for BuildingSpecs.
	 * 
	 * @param buildingType
	 * @param description
	 * @param category
	 * @param isCircular
	 * @param width
	 * @param length
	 * @param alignment
	 * @param scopeNames 
	 * @param constructionType2 
	 * @param baseLevel
	 * @param presetTemperature
	 * @param maintenanceTime
	 * @param wearLifeTime
	 * @param powerPriority
	 * @param baseFullPower
	 * @param baseLowPower
	 * @param supportedFunctions
	 */
	BuildingSpec(String buildingType, String description, BuildingCategory category, boolean isCircular,
			double width, double length, String alignment, ConstructionType constructionType, 
			Set<String> scopeNames, int baseLevel,
			double presetTemperature, int maintenanceTime, int wearLifeTime, 
			int powerPriority, double baseFullPower, double baseLowPower,
			Map<FunctionType, FunctionSpec> supportedFunctions, String buildingPrefix) {
		
		super();
		
		this.buildingType = buildingType;
		this.description = description;
		this.category = category;
		this.isCircular = isCircular;
		this.width = width;
		this.length = length;
		this.alignment = alignment;
		this.constructionType = constructionType;
		this.baseLevel = baseLevel;
		this.presetTemperature = presetTemperature;
		this.maintenanceTime = maintenanceTime;
		this.wearLifeTime = wearLifeTime;
		this.powerPriority = powerPriority;
		this.baseFullPowerLoad = baseFullPower;
		this.baseLowPowerLoad = baseLowPower;
		this.supportedFunctions = supportedFunctions;
		this.buildingPrefix = buildingPrefix;
		
		if (supportedFunctions.containsKey(FunctionType.LIFE_SUPPORT)) {
			isInhabitable = false;
			systemScopes.add(HABITABLE);
		}
		
		// Add 'building' as a scope name
		systemScopes.add("building");
		// Add the building type as a scope name
		systemScopes.add(buildingType);

		// Add all the system scopes pre-defined in buildings.xml for a particular building type
		systemScopes.addAll(scopeNames);
	}

	/**
	 * Gets the system scopes
	 */
	public Set<String> getSystemScopes() {	
		return systemScopes;
	}

	/**
	 * Checks if this building is isInhabitable.
	 * 
	 * @return
	 */
	public boolean isInhabitable() {
		return isInhabitable;
	}
	
	/**
	 * Checks if this building is circular.
	 * 
	 * @return
	 */
	public boolean isCircular() {
		return isCircular;
	}

	
	/**
	 * What functions are supported by this building type.
	 * 
	 * @return
	 */
	public Set<FunctionType> getFunctionSupported() {
		return supportedFunctions.keySet();	
	}
	
	/**
	 * Gets the function details for this building type.
	 * 
	 * @param function
	 * @return
	 */
	public FunctionSpec getFunctionSpec(FunctionType function) {
		return supportedFunctions.get(function);
	}
	
	public int getBaseLevel() {
		return baseLevel;
	}
	
	public String getName() {
		return buildingType;
	}

	public String getDescription() {
		return description;
	}

	public BuildingCategory getCategory() {
		return category;
	}

	public int getPowerPriority() {
		return powerPriority;
	}
	
	public double getBaseFullPower() {
		return baseFullPowerLoad;
	}

	public double getBaseLowPower() {
		return baseLowPowerLoad;
	}
	
	public int getWearLifeTime() {
		return wearLifeTime;
	}

	public int getMaintenanceTime() {
		return maintenanceTime;
	}

	public double getPresetTemperature() {
		return presetTemperature;
	}

	public double getLength() {
		return length;
	}

	public double getWidth() {
		return width;
	}

	public double getArea() {
		return area;
	}
	
	public void setArea(double area) {
		this.area = area;
	}

	public String getShape() {
		return shape;
	}
	
	public void setShape(String shape) {
		this.shape = shape;
	}
	
    /**
     * Gets the north-south alignment info.
     * 
     * @return
     */
	public String getAlignment() {
		return alignment;
	}
	
	public ConstructionType getConstruction() {
		return constructionType;
	}

	public String toString() {
		return buildingType;
	}
	
	/**
	 * Combines a custom bound definition with what is validate for this building.
	 * 
	 * @param bound Request bound
	 * @return Combined valid bound
	 */
    public BoundedObject getValidBounds(BoundedObject bound) {
		var newWidth = width;
		if (newWidth < 0) {
			newWidth = bound.getWidth();
		}
		var newLength = length;
		if (newLength < 0) {
			newLength = bound.getLength();
		}
		
        return new BoundedObject(bound.getPosition(), bound.isCircular(), newWidth, newLength, bound.getFacing());
    }

	/**
	 * Get the prefix for the name of any Building of this spec
	 * @return
	 */
    public String getBuildingPrefix() {
       return buildingPrefix != null ? buildingPrefix : (buildingType + " ");
    }
}
