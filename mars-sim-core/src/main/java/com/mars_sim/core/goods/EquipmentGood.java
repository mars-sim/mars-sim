/*
 * Mars Simulation Project
 * EquipmentGood.java
 * @date 2025-07-26
 * @author Barry Evans
 */
package com.mars_sim.core.goods;

import java.util.Collection;

import com.mars_sim.core.equipment.Container;
import com.mars_sim.core.equipment.ContainerUtil;
import com.mars_sim.core.equipment.Equipment;
import com.mars_sim.core.equipment.EquipmentFactory;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.logging.SimLogger;
import com.mars_sim.core.mission.predefined.CollectIceMeta;
import com.mars_sim.core.mission.predefined.CollectRegolithMeta;
import com.mars_sim.core.mission.predefined.ExplorationMeta;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.person.ai.job.util.JobType;
import com.mars_sim.core.person.ai.job.util.JobUtil;
import com.mars_sim.core.person.ai.mission.Mission;
import com.mars_sim.core.person.ai.mission.VehicleMission;
import com.mars_sim.core.resource.AmountResource;
import com.mars_sim.core.resource.ItemResourceUtil;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.tool.MathUtils;
import com.mars_sim.core.vehicle.Vehicle;

/**
 * THis represents the attributes of how an Equipment can be traded
 */
public class EquipmentGood extends Good {
	
	private static final long serialVersionUID = 1L;
	
	/** default logger. */
	private static final SimLogger logger = SimLogger.getLogger(EquipmentGood.class.getName());

	private static final int PROJECTED_GAS_CANISTERS = 10;
	private static final int PROJECTED_THERMAL_BOTTLE = 1;
	private static final double PROJECTED_WHEELBARROW = 1;
	
	private static final double GAS_CANISTER_DEMAND = 1.5;
	private static final double SPECIMEN_BOX_DEMAND = 1.2;
	private static final double LARGE_BAG_DEMAND = 1;
	private static final double BAG_DEMAND = 1;
	private static final double BARREL_DEMAND = 0.45;
	private static final double THERMAL_BOTTLE_DEMAND = 1.5;
	private static final double WHEELBARROW_DEMAND = 1.5;
	
	private static final double INITIAL_EQUIPMENT_DEMAND = 30;
	private static final double INITIAL_EQUIPMENT_SUPPLY = 0;
	private static final double EVA_SUIT_VALUE = 0.5;
	private static final double CONTAINER_VALUE = 0.1;
	private static final double INSTRUMENT_VALUE = 0.75;
	
	private static final double EVA_SUIT_FLATTENING_FACTOR = 0.5;
	private static final double CONTAINER_FLATTENING_FACTOR = .25;
	private static final double INSTRUMENT_FLATTENING_FACTOR = .75;

	/** The fixed flatten demand for this resource. */
	private double flattenDemand;
	/** The repair demand for this resource of each refresh cycle. */
	private double repairDemand;
	
    private EquipmentType equipmentType;

	
    EquipmentGood(EquipmentType type) {
        super(type.getName(), EquipmentType.getResourceID(type));
        this.equipmentType = type;
        
		// Calculate fixed values
		flattenDemand = calculateFlattenDemand(type);
    }

    /**
	 * Calculates the flatten demand based on the equipment type.
	 * 
	 * @param equipmentType
	 * @return
	 */
	private double calculateFlattenDemand(EquipmentType equipmentType) {
		if (equipmentType == EquipmentType.EVA_SUIT) {
			return EVA_SUIT_FLATTENING_FACTOR;
        }
		else if (equipmentType == EquipmentType.DATA_RECORDER) {
			return INSTRUMENT_FLATTENING_FACTOR;
        }
		
		return CONTAINER_FLATTENING_FACTOR; 
	}
				
    /**
     * Gets the flattened demand of an equipment.
     * 
     * @return
     */
	@Override
    public double getFlattenDemand() {
    	return flattenDemand;
    }
    
    /**
     * Gets the repair demand of this resource.
     * 
     * @return
     */
	@Override
    public double getRepairDemand() {
    	return repairDemand;
    }
	
    @Override
    public GoodCategory getCategory() {
        if (equipmentType == EquipmentType.EVA_SUIT
        	|| equipmentType == EquipmentType.DATA_RECORDER) {
            return GoodCategory.EQUIPMENT;
        }
        
        return GoodCategory.CONTAINER;
    }

	public EquipmentType getEquipmentType() {
		return equipmentType;
	}

    @Override
    public double getMassPerItem() {
        return EquipmentFactory.getUsualMass(equipmentType);
    }

    @Override
    public GoodType getGoodType() {
        if (equipmentType == EquipmentType.EVA_SUIT) {
            return GoodType.EVA;
        }
        else if (equipmentType == EquipmentType.DATA_RECORDER) {
            return GoodType.INSTRUMENT;
        }
        
        return GoodType.CONTAINER;
    }

    @Override
    protected double computeCostModifier() {
        if (equipmentType == EquipmentType.EVA_SUIT) {
			return EVA_SUIT_VALUE;
		}
        else if (equipmentType == EquipmentType.DATA_RECORDER) {
			return INSTRUMENT_VALUE;
		}
        
        return CONTAINER_VALUE;
    }

    @Override
    public double getNumberForSettlement(Settlement settlement) {
		double number = 0D;

		// Get number of the equipment in settlement storage.
		number += settlement.getEquipmentInventory().findNumEmptyContainersOfType(equipmentType, false);

		// Get number of equipment out on mission vehicles.
		for (Mission mission : settlement.getMissionControl().getActiveMissions()) {
			if (mission instanceof VehicleMission vehicleMission) {
				Vehicle vehicle = vehicleMission.getVehicle();
				if ((vehicle != null) && !settlement.equals(vehicle.getSettlement()))
					number += vehicle.getEquipmentInventory().findNumEmptyContainersOfType(equipmentType, false);
			}
		}

		// Get number of equipment carried by people on EVA.
		for (Person person : settlement.getAllAssociatedPeople()) {
			if (person.isOutside())
				number += person.getEquipmentInventory().findNumEmptyContainersOfType(equipmentType, false);
		}

		// Get the number of equipment that will be produced by ongoing manufacturing
		// processes.
		number += getManufacturingProcessOngoingOutput(settlement);

		return number;
    }

    @Override
    double calculatePrice(Settlement settlement, double value) {
    	
		// For Equipment   		
    	double mass = 0;
    	double factor = 0;
		double supply = settlement.getGoodsManager().getSupplyScore(getID());
        if (equipmentType == EquipmentType.EVA_SUIT) {
    		mass = EquipmentFactory.getUsualMass(equipmentType);
            // Need to increase the value for EVA
    		factor = 2.4 * Math.log(mass/80.0 + 1) / supply;
    	}
        else if (equipmentType == EquipmentType.DATA_RECORDER) {
    		mass = EquipmentFactory.getUsualMass(equipmentType);
    		factor = 2.3 * Math.log(mass/80.0 + 1) / supply;
    	}
    	else {
    		// For containers
    		mass = EquipmentFactory.getUsualMass(equipmentType);
    		factor = 2.0 * Math.log(mass/5 + 1) / supply;
    	}
        
        double price = getCostOutput() * (1 + factor * Math.log(Math.sqrt(value + 1) + 1)); 
        setPrice(price);
	    return price;
    }

	@Override
	double getDefaultDemandValue() {
		return INITIAL_EQUIPMENT_DEMAND;
	}

	@Override
	double getDefaultSupplyValue() {
		return INITIAL_EQUIPMENT_SUPPLY;
	}

	@Override
	void refreshSupplyDemandScore(GoodsManager owner) {
		
		Settlement settlement = owner.getSettlement();

		double previousDemand = owner.getDemandScore(this);
		
		// Determine projected demand for this cycle
		double newProjDemand = determineEquipmentDemand(owner, settlement);

		newProjDemand = MathUtils.between(newProjDemand, LOWEST_PROJECTED_VALUE, HIGHEST_PROJECTED_VALUE);
	
		double projected = newProjDemand * flattenDemand;
		
		double projectedCache = owner.getProjectedDemandScore(this);
//		if (projectedCache == INITIAL_EQUIPMENT_DEMAND) {
//			projected = projectedCache;
//		}
//		else {
			projected = .02 * projected + .98 * projectedCache;
//		}
		
		owner.setProjectedDemandScore(this, projected);
		
		double totalSupply = owner.getAverageSupply(settlement.getEquipmentInventory().findNumContainersOfType(equipmentType));
		if (totalSupply < 1) totalSupply = .5;
		owner.setSupplyScore(this, totalSupply);
		
		// This method is not using cache
		double tradeDemand = owner.determineTradeDemand(this);

		if (tradeDemand > projected) {
			// Limit the trade demand to the max of projected since the neighbors need
			// should not overwhelming upset the balance 
			tradeDemand = projected;
		}
		
		owner.setTradeDemandScore(this, tradeDemand);
		
		// Gets the repair demand
		// Note: need to look into parts and equipment reliability in MalfunctionManager 
		// to derive the repair value 
		if (equipmentType == EquipmentType.EVA_SUIT) {
			repairDemand = owner.getEVASuitLevel() * owner.getDemandScore(this) / 20;
		}
		else {
			repairDemand = (owner.getMaintenanceLevel() + owner.getRepairLevel()) / 2.0 
					* owner.getDemandScore(this) / 20;
		}
		
		// Note: the ceiling uses projected, not projectedCache
		double ceiling = projected + tradeDemand + repairDemand;	

		double totalDemand = previousDemand;
		
		if (previousDemand == INITIAL_EQUIPMENT_DEMAND) {
			totalDemand = .5 * projected 
						+ .2 * repairDemand
						+ .3 * tradeDemand;
		}
//		else {
//			// Intentionally lose some values over time
//			totalDemand = .993 * previousDemand 
//						+ .005 * projectedCache
//						+ .0004 * repairDemand
//						+ .0004 * tradeDemand;
//		}
				
		// If less than 1, graduating reach toward one 
		if (totalDemand < ceiling || totalDemand < 1) {
			// Increment projectedDemand
			totalDemand *= 1.01;
		}
		// If less than 1, graduating reach toward one 
		else if (totalDemand > ceiling) {
			// Decrement projectedDemand
			totalDemand *= 0.99;
		}
				
		owner.setDemandScore(this, totalDemand);
	}

	/**
	 * Determines the demand for a type of equipment.
	 *
	 * @param settlement the location of this demand
	 * @return demand
	 */
	private double determineEquipmentDemand(GoodsManager owner, Settlement settlement) {
		double baseDemand = 1;
		var rh = settlement.getEquipmentInventory();
		
		double areologistFactor = (1 + JobUtil.numJobs(JobType.AREOLOGIST, settlement)) / 3.0;

		// Determine the EVA suits demand
		if (equipmentType == EquipmentType.EVA_SUIT) {
			// Add the specific demand from parts
			baseDemand += getEVASuitPartsDemand(owner);

			return baseDemand * owner.getEVASuitMod() * EVA_SUIT_VALUE;
		}

		// Determine the data recorder demand
		if (equipmentType == EquipmentType.DATA_RECORDER) {
			// Add the specific demand from parts
			baseDemand += getDataRecorderPartsDemand(owner);

			return baseDemand * INSTRUMENT_VALUE;
		}
				
		// Determine the number of containers that are needed.
		double containerCapacity = ContainerUtil.getContainerCapacity(equipmentType);
		double totalPhaseOverfill = 0D;

		// Scan resources that can be held in this Container
		
		// Future: create a map at startup, instead of having to scan it every time
		
		for (AmountResource resource : ResourceUtil.getAmountResources()) {
			if (ContainerUtil.getEquipmentTypeForContainer(resource.getID()) == equipmentType) {
				double settlementCapacity = rh.getSpecificCapacity(resource.getID());

				double resourceDemand = owner.getDemandScoreWithID(resource.getID());

				if (resourceDemand > settlementCapacity) {
					double resourceOverfill = resourceDemand - settlementCapacity;
					totalPhaseOverfill += resourceOverfill;
				}
			}
		}

		baseDemand += totalPhaseOverfill * containerCapacity / settlement.getLogEPopFactor();

		double ratio = computeUsageFactor(settlement);

		switch (equipmentType) {
			case BAG:
				return Math.max(baseDemand * ratio * ( 1 + settlement.getRegolithCollectionRate()) / 1_000, 10) * (1 + areologistFactor) * BAG_DEMAND;

			case LARGE_BAG:
				return Math.max(baseDemand * ratio * CollectRegolithMeta.REQUIRED_LARGE_BAGS, 10) * LARGE_BAG_DEMAND;

			case BARREL:
				return Math.max(baseDemand * ratio * CollectIceMeta.ICE_BARRELS, 10) * (0.1 + areologistFactor) * BARREL_DEMAND;

			case SPECIMEN_BOX:
				return Math.max(baseDemand * ratio * ExplorationMeta.REQUIRED_SPECIMEN_CONTAINERS, 10) * (1 + areologistFactor) * SPECIMEN_BOX_DEMAND;

			case GAS_CANISTER:
				return Math.max(baseDemand * ratio * PROJECTED_GAS_CANISTERS, 10) * GAS_CANISTER_DEMAND;

			case THERMAL_BOTTLE:
				return Math.max(baseDemand * ratio * PROJECTED_THERMAL_BOTTLE, 10) * THERMAL_BOTTLE_DEMAND;

			case WHEELBARROW:
				return Math.max(baseDemand * ratio * PROJECTED_WHEELBARROW, 10) * WHEELBARROW_DEMAND;
							
			default:
				throw new IllegalArgumentException("Do not know how to calculate demand for " + equipmentType + ".");
		}
	}

	
	/**
	 * Computes the usage factor (the used number of container / the total number)
	 * of a type of container.
	 *
	 * @param containerType
	 * @return the usage factor
	 */
	private double computeUsageFactor(Settlement settlement) {
		int numUsed = 0;

		Collection<Container> equipmentList = settlement.getEquipmentInventory().findContainersOfType(equipmentType);

		for (Mission mission : settlement.getMissionControl().getActiveMissions()) {
			if (mission instanceof VehicleMission vehicleMission) {
				Vehicle vehicle = vehicleMission.getVehicle();
				if ((vehicle != null) && (vehicle.getSettlement() == null)) {
					equipmentList.addAll(vehicle.getEquipmentInventory().findContainersOfType(equipmentType));
				}
			}
		}

		double total = equipmentList.size();
		for(Container c: equipmentList) {
			if (!((Equipment)c).isEmpty(false))
				numUsed++;
		}

		return  (1 + numUsed) / (1 + total);
	}

	/**
	 * Gets the EVA suit demand from its part.
	 *
	 * @param owner Owner of Goods
	 * @return demand
	 */
	private static double getEVASuitPartsDemand(GoodsManager owner) {		
		if (ItemResourceUtil.evaSuitPartIDs != null && !ItemResourceUtil.evaSuitPartIDs.isEmpty()) {
			double demand = 0;
			for (int id : ItemResourceUtil.evaSuitPartIDs) {
				demand += owner.getDemandScoreWithID(id);
			}
			return demand / ItemResourceUtil.evaSuitPartIDs.size();

		}
		return 0;
	}
	
	/**
	 * Gets the data recorder demand from its part.
	 *
	 * @param owner Owner of Goods
	 * @return demand
	 */
	private static double getDataRecorderPartsDemand(GoodsManager owner) {
	
		if (ItemResourceUtil.dataRecordIDs != null && !ItemResourceUtil.dataRecordIDs.isEmpty()) {
			double demand = 0;
			for (int id : ItemResourceUtil.dataRecordIDs) {
				demand += owner.getDemandScoreWithID(id);
			}
			return demand / ItemResourceUtil.dataRecordIDs.size();
		}
		return 0;
	}
	
	/**
	 * Calculates inject equipment demand.
	 * Note: will need to separately call setDemand to immediately update it without waiting.
	 * 
	 * @param type
	 * @param owner
	 * @param stored
	 * @param needNum
	 * @return
	 */
	public double calculateInjectEquipmentDemand(EquipmentType type, GoodsManager owner, int stored, int needNum) {
		double previousDemand = owner.getDemandScore(this);
		
		int storedNum = stored;
		if (stored == -1) {
			storedNum = owner.getSettlement().getEquipmentInventory().findNumContainersOfType(type);
		}
		
		double newDemand = previousDemand * (1 + 0.01 * (needNum - stored));
		
		owner.setDemandScore(this, newDemand);
		
		// Output a detailed message	
		logger.info(owner.getSettlement(), 30_000L, 
				type.getName()
				+ " - Injecting Part Demand: "
				+ Math.round(previousDemand * 1000.0)/1000.0 
				+ " -> " + Math.round(newDemand * 1000.0)/1000.0 
				+ "  Quantity: " + needNum
				+ "/" + storedNum + " (needed/stored).");	
		
		return newDemand;
	}
	
	public void destroy() {
		equipmentType = null;
	}
	
	/**
	 * Is this object the same as another object ?
	 */
	@Override
	public boolean equals(Object obj) {
		return super.equals(obj);
	}
	
	/**
	 * Gets the hash code value.
	 *
	 * @return hash code
	 */
	@Override
	public int hashCode() {
		return super.hashCode();
	}
}
