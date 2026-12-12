/*
 * Mars Simulation Project
 * PartGood.java
 * @date 2025-08-08 
 * @author Barry Evans
 */
package com.mars_sim.core.goods;

import java.util.Iterator;
import java.util.Set;
import java.util.stream.Collectors;

import com.mars_sim.core.building.construction.ConstructionStageInfo;
import com.mars_sim.core.food.FoodProductionProcessInfo;
import com.mars_sim.core.food.FoodProductionUtil;
import com.mars_sim.core.goods.GoodsManager.CommerceType;
import com.mars_sim.core.logging.SimLogger;
import com.mars_sim.core.manufacture.ManufactureProcessInfo;
import com.mars_sim.core.manufacture.ManufactureUtil;
import com.mars_sim.core.person.ai.mission.Mission;
import com.mars_sim.core.person.ai.mission.VehicleMission;
import com.mars_sim.core.process.ProcessItem;
import com.mars_sim.core.resource.ItemResourceUtil;
import com.mars_sim.core.resource.ItemType;
import com.mars_sim.core.resource.Part;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.time.MarsTime;
import com.mars_sim.core.tool.MathUtils;
import com.mars_sim.core.vehicle.Vehicle;

/*
 * This class is the representation of a Part instance as a Good that is tradable.
 */
public class PartGood extends Good {
	
	private static final long serialVersionUID = 1L;
    
	/** default logger. */
	private static final SimLogger logger = SimLogger.getLogger(PartGood.class.getName());

	private static final String FIBERGLASS = "fiberglass";
	private static final String INGOT = "ingot";
	private static final String STEEL_INGOT = "Steel ingot";
	private static final String IRON_INGOT = "iron ingot";
	private static final String SHEET = "sheet";
	private static final String TRUSS = "steel truss";
	private static final String STEEL = "steel";
	private static final String BRICK = "brick";
	private static final String HEAT_PROBE = "heat probe";
	private static final String BOTTLE = "bottle";
	private static final String GLASS_TUBE = "glass tube";
	private static final String GLASS_SHEET = "glass sheet";
	private static final String DRILL = "drill";
	private static final String STACK = "stack";
	private static final String FUEL_CELL = "fuel cell";
	private static final String BOARD = "board";
	private static final String MICROCONTROLLER = "microcontroller";
	private static final String WAFER = "semiconductor wafer";
	private static final String WIRE = "wire";
	private static final String BATTERY = "battery";
	private static final String AEROGEL_TILE = "aerogel tile";
	private static final String DRILLING_RIG = "drilling rig";
	
//	private static final String PIPE = "pipe";
//	private static final String VALVE = "valve";
//	private static final String PLASTIC = "plastic";
//	private static final String TANK = "tank";
//	private static final String DUCT = "duct";
	
	private static final String GASKET = "gasket";
	private static final String LOGIC_BOARD = "logic board";
	private static final String RESISTOR = "resistor";
	private static final String CAPACITOR = "capacitor";
	private static final String DIODE = "diode";
	private static final String STEEL_WIRE = "steel wire";
	private static final String ELECTRICAL_WIRE = "electrical wire";
	private static final String POWER_CABLE = "power cable";
	private static final String PLASTIC_PIPE = "plastic pipe";
	private static final String WIRE_CONNECTOR = "wire connector";

	private static final int MAX_MANUFACTURING_DEMAND = 300;
	private static final int VEHICLE_PART_COST = 3;
	private static final int CIRCUIT_COMPONENT_DEMAND = 4;
	
	private static final double ROBOT_VALUE = .25;
	private static final double EVA_PARTS_VALUE = .4;
	private static final double FOOD_PRODUCTION_INPUT_FACTOR = 0.1;
	
	private static final double RAW_BASE_DEMAND = 1D;

	private static final double DRILL_DEMAND  = .75;
	private static final double BOTTLE_DEMAND = .075;
	private static final double FIBERGLASS_DEMAND = .00005;
	private static final double GASKET_DEMAND = .1;
	private static final double VEHICLE_PART_DEMAND = .4;
	private static final int EVA_PART_DEMAND = 1;
    private static final int KITCHEN_DEMAND = 1;
	private static final double STEEL_INGOT_DEMAND = 1.5;
	private static final double IRON_INGOT_DEMAND = 1.5;
	private static final double INGOT_METAL_DEMAND = 1;
	private static final double SHEET_METAL_DEMAND = .75;
	private static final double TRUSS_DEMAND = 1.25;
	private static final double STEEL_DEMAND = 1.25;
	private static final double BRICK_DEMAND = 1.0;
	private static final double ELECTRICAL_DEMAND = 1.25;
	private static final double ELECTRONIC_DEMAND = 1.1;
	private static final double INSTRUMENT_DEMAND = 1.2;
	private static final double METALLIC_DEMAND = 0.8;
	private static final double UTILITY_DEMAND = 0.75;
	private static final double TOOL_DEMAND = 0.75;
	
	private static final double ATTACHMENT_DEMAND = 1.05;
	private static final double CONSTRUCTION_DEMAND = 1.2;
	private static final double GLASS_SHEET_DEMAND = 0.025;
	private static final double GLASS_TUBE_DEMAND  = 8;
	private static final double LOGIC_BOARD_DEMAND = 0.85;
	private static final double ELECTRICAL_WIRE_DEMAND = .5;
	private static final double WIRE_DEMAND = 1.05;
	
	private static final double ATTACHMENT_PARTS_DEMAND = 1.5;
	private static final double AEROGEL_TILE_DEMAND = 0.8;
	private static final double PLASTIC_PIPE_DEMAND = 0.85;

	private static final double FUEL_CELL_DEMAND = 3;
	private static final double FUEL_CELL_STACK_DEMAND = 8;
	
	private static final int PARTS_MAINTENANCE_VALUE = 2;
	public static final int CONSTRUCTION_SITE_REQUIRED_PART_FACTOR = 10;
	
	// Cost modifiers
	private static final double ITEM_COST = 1.1D;
	private static final double FC_STACK_COST = 8;
	private static final double FC_COST = 1;
	private static final double BOARD_COST = 1;
	private static final double CPU_COST = 10;
	private static final double WAFER_COST = 50;
	private static final double BATTERY_COST = 5;
	private static final double INSTRUMENT_COST = 1;
	private static final double WIRE_COST = .05;
	private static final double ELECTRONIC_COST = .5;
	
    private static final double INITIAL_PART_DEMAND = 10;
	private static final double INITIAL_PART_SUPPLY = 0;
	
	private static final double MANUFACTURING_INPUT_FACTOR = 2D;

	private static Set<Integer> kithenWare = ItemResourceUtil.convertNameArray2ResourceIDs(new String [] {
																		"autoclave", "blender", "microwave",
																		"oven", "refrigerator", "stove"});

	private static Set<Integer> attachments = ItemResourceUtil.convertNameArray2ResourceIDs(new String [] {
																		"backhoe", "bulldozer blade",
																		"crane boom", DRILLING_RIG,
																		"pneumatic drill", "soil compactor"});

	/** The manufacturing demand of each refresh cycle. */
	private double constantManufacturingDemand = -1D;
	
	/** The fixed flatten demand for this resource. */
	private double flattenDemand;
	/** The repair demand for this resource of each refresh cycle. */
	private double repairDemand;
	
	private double costModifier;

    public PartGood(Part p) {
        super(p.getName(), p.getID());
		
		// Pre-calculate the fixed values
		flattenDemand = calculateFlattenDemand(p) * calculateFlattenRawPartDemand(p);
		costModifier = calculateCostModifier(p);
    }

	/**
	 * Calculates the flatten demand based on the part.
	 * 
	 * @param part
	 * @return
	 */
	private double calculateFlattenDemand(Part part) {
		String name = part.getName();

		switch(part.getGoodType()) {
			case ATTACHMENT:
				if (name.equalsIgnoreCase(DRILLING_RIG)) {
					return DRILL_DEMAND * 1.2;
				}
				if (name.equalsIgnoreCase("backhoe")) {
					return DRILL_DEMAND * 0.2;
				}
				if (name.equalsIgnoreCase("pneumatic drill")) {
					return DRILL_DEMAND * 0.2;
				}
				return ATTACHMENT_DEMAND;

			case CONSTRUCTION:
				if (name.equalsIgnoreCase(AEROGEL_TILE)) {
					return AEROGEL_TILE_DEMAND * CONSTRUCTION_DEMAND;
				}
				
				if (name.equalsIgnoreCase(BRICK)) {
					return BRICK_DEMAND;
				}
				
				return CONSTRUCTION_DEMAND;
				
			case ELECTRICAL: {
				if (name.contains(RESISTOR)
					|| name.contains(CAPACITOR)
					|| name.contains(DIODE)) {
					return CIRCUIT_COMPONENT_DEMAND;
				}
				if (name.equalsIgnoreCase(WIRE_CONNECTOR))
					return .2;
				if (name.equalsIgnoreCase(POWER_CABLE))
					return .75;
				if (name.equalsIgnoreCase(ELECTRICAL_WIRE))
					return ELECTRICAL_WIRE_DEMAND;
				if (name.equalsIgnoreCase(STEEL_WIRE))
					return .5;
				if (name.contains(WIRE))
					return WIRE_DEMAND;
				
				return ELECTRICAL_DEMAND;
			}

			case ELECTRONIC:
				return ELECTRONIC_DEMAND;

			case EVA:
				return EVA_PART_DEMAND;
				
			case INSTRUMENT:
//				if (name.contains(HEAT_PROBE))
//				return .02;
				
				return INSTRUMENT_DEMAND;

			case METALLIC:
				return METALLIC_DEMAND;

			case TOOL:
				if (name.contains(DRILL)) {
					return DRILL_DEMAND;
				}
				
				return TOOL_DEMAND;
				
			case UTILITY:
				if (name.contains(BOTTLE))
					return BOTTLE_DEMAND;
				if (name.contains(FIBERGLASS)) {
					return FIBERGLASS_DEMAND;
				}
				if (name.equalsIgnoreCase(GASKET)) {
					return GASKET_DEMAND;
				}
				if (name.equalsIgnoreCase(PLASTIC_PIPE)) {
					return PLASTIC_PIPE_DEMAND;
				}				
//				if (name.contains(VALVE))
//				return .02;
				
				
				return UTILITY_DEMAND;
				
			default:
		}
//		
//		if (name.contains(PIPE))
//			return .4;
//
//		if (name.contains(PLASTIC))
//			return .2;
//		
//		if (name.contains(TANK) || name.contains(DUCT))
//			return .1;
		

		
		return 1;
	}

    /**
     * Gets the flattened demand of this part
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
	
    private Part getPart() {
        return ItemResourceUtil.findItemResource(getID());
    }

    @Override
    public GoodCategory getCategory() {
        return GoodCategory.ITEM_RESOURCE;
    }

    @Override
    public double getMassPerItem() {
        return getPart().getMassPerItem();
    }

    @Override
    public GoodType getGoodType() {
        return getPart().getGoodType();
    }

    /**
	 * Computes the cost modifier for calculating output cost.
	 * 
	 * @return
	 */
    @Override
    protected double computeCostModifier() {
		return costModifier;
	}

	/**
	 * Calculate the cost modifier
	 */
	private static double calculateCostModifier(Part part) {
        String name = part.getName().toLowerCase();
        
        if (name.contains(WIRE))
            return WIRE_COST;
        
        GoodType type = part.getGoodType();
        
        if (name.contains(BATTERY))
            return BATTERY_COST;    
        if (type == GoodType.VEHICLE)
            return VEHICLE_PART_COST;     
        if (type == GoodType.ELECTRONIC)
            return ELECTRONIC_COST;      
        if (type == GoodType.INSTRUMENT)
            return INSTRUMENT_COST;
        
        if (name.equalsIgnoreCase(STACK))
            return FC_STACK_COST;
        else if (name.equalsIgnoreCase(FUEL_CELL))
            return FC_COST;
        else if (name.contains(BOARD))
            return BOARD_COST;
        else if (name.equalsIgnoreCase(MICROCONTROLLER))
            return CPU_COST;
        else if (name.equalsIgnoreCase(WAFER))
            return WAFER_COST;

        return ITEM_COST;
    }

    @Override
    public double getNumberForSettlement(Settlement settlement) {
		double number = 0D;

		// Get number of resources in settlement storage.
		number += settlement.getEquipmentInventory().getItemResourceStored(getID());

		// Get number of resources out on mission vehicles.
        number += getVehiclesOnMissions(settlement)
               .map(v -> v.getEquipmentInventory().getItemResourceStored(getID()))
               .collect(Collectors.summingInt(Integer::intValue));

		// Get number of resources carried by people on EVA.
        number += getPersonOnEVA(settlement)
                    .map(p -> p.getEquipmentInventory().getItemResourceStored(getID()))
                    .collect(Collectors.summingInt(Integer::intValue));

		// Get the number of resources that will be produced by ongoing manufacturing
		// processes.
		number += getManufacturingProcessOngoingOutput(settlement);

		return number;
    }

    @Override
    double calculatePrice(Settlement settlement, double value) {
        double supply = settlement.getGoodsManager().getSupplyScore(getID());
        double factor = 1.2 / (2 + supply);
        double price = getCostOutput() * (1 + factor * Math.log(value + 1));
        setPrice(price);
	    return price;
    }

    @Override
    double getDefaultDemandValue() {
        return INITIAL_PART_DEMAND;
    }

    @Override
    double getDefaultSupplyValue() {
        return INITIAL_PART_SUPPLY;
    }

    @Override
    void refreshSupplyDemandScore(GoodsManager owner) {
		int id = getID();
		
		Part part = getPart();
		// Future: find the 7 sols average of this resource
		double previousDemand = owner.getDemandScore(this);
		
		Settlement settlement = owner.getSettlement();
		var eo = settlement.getEquipmentInventory();
		
		if (constantManufacturingDemand == -1D) {
        	// At startup, compute manufacturingDemand
        	calculateConstantManufacturingDemand(owner, settlement);	
        	
            // Note: whenever a building with a higher tech level is added, 
        	// will need to figure out how to to flag and call this method 
        	// again in order to obtain a new demand value for each amount resource
        }
	       
		// Calculate total supply
		double totalSupply = owner.getAverageSupply(eo.getItemResourceStored(id));
		if (totalSupply < 1) totalSupply = .5;
		owner.setSupplyScore(this, totalSupply);
    
		// Get demand for a part.
		// NOTE: the following estimates are for each orbit (Martian year) :
		double newProjDemand = 
			// Add manufacturing demand.					
			this.constantManufacturingDemand
			// Add food production demand.
			+ getPartFoodProductionDemand(owner, settlement, part)
			// Add construction site demand.
			+ getPartConstructionSiteDemand(owner, settlement, part)
			// Calculate individual EVA suit-related part demand.
			+ getEVASuitPartsDemand(owner)
			// Calculate individual bot-related part demand.
			+ getBotPartsDemand(owner)
			// Calculate individual attachment part demand.
			+ getAttachmentPartsDemand(owner)
			// Calculate kitchen part demand.
			+ getKitchenPartDemand(owner)
			// Calculate vehicle part demand.
			+ getVehiclePartDemand(owner)
			// Calculate battery cell part demand.
			+ getFuelCellDemand()
			// Calculate maintenance part demand.
			+ getMaintenancePartsDemand(0, settlement, part, previousDemand);
		
		double projected = newProjDemand
			// Flatten certain part demand.
			* flattenDemand;
		
		double projectedCache = owner.getProjectedDemandScore(this);
		
//		if (projectedCache == INITIAL_PART_DEMAND) {
//			projected = projectedCache;
//		}
//		else {
//			projectedCache = .005 * projected + .995 * projectedCache;
			projected = .02 * projected + .98 * projectedCache;
//		}
		
		owner.setProjectedDemandScore(this, projected);		
		// Add trade demand.
		double tradeDemand = owner.determineTradeDemand(this);
		
		if (tradeDemand > projected) {
			// Limit the trade demand to the max of projected since the neighbors need
			// should not overwhelming upset the balance 
			tradeDemand = projected;
		}
		
		owner.setTradeDemandScore(this, tradeDemand);
		
		// Gets the repair part demand
		// Note: need to look into parts reliability in MalfunctionManager to derive the repair value 
		repairDemand = (owner.getMaintenanceLevel() + owner.getRepairLevel())/2.0 
				* owner.getDemandScore(this) / 20;
		
		// Note: the ceiling uses projected, not projectedCache
		double ceiling = projected + tradeDemand + repairDemand;
		
		double totalDemand = previousDemand;
		
		if (previousDemand == INITIAL_PART_DEMAND) {
			// At the start of the sim
			totalDemand = 
					  .4 * repairDemand 
					+ .4 * projected 
					+ .2 * tradeDemand;
		}

//		else {
//			// Intentionally loses a tiny percentage (e.g. 0.0008) of its value
//			// in order to counter the tendency for all goods to increase 
//			// in value over time. 
//			
//			// Warning: a lot of Goods could easily will hit 10,000 demand
//			// if not careful.
//			
//			// Allows only very small fluctuations of demand as possible
//			totalDemand = .993 * previousDemand 
//						+ .005 * projectedCache
//						+ .0002 * repairDemand 
//						+ .0002 * tradeDemand; 
//		}

		// If less than 1, graduating reach toward one 
		if (totalDemand < ceiling || totalDemand < 1) {
			// Increment projectedDemand
			totalDemand *= 1.0005;
		}
		// If less than 1, graduating reach toward one 
		else if (totalDemand > ceiling) {
			// Decrement projectedDemand
			totalDemand *= 0.9995;
		}
		
		// Save the goods demand
		owner.setDemandScore(this, totalDemand);
    }

	/**
	 * Limits the demand for a particular raw material part.
	 *
	 * @param part   the part.
	 */
	private static double calculateFlattenRawPartDemand(Part part) {
		double base = RAW_BASE_DEMAND; 
		String name = part.getName();
		// Reduce the demand on the steel/aluminum scrap metal
		// since they can only be produced by salvaging a vehicle
		// therefore it's not reasonable to have high VP

		if (name.equalsIgnoreCase(STEEL_INGOT))
			return base * STEEL_INGOT_DEMAND;
		
		if (name.equalsIgnoreCase(IRON_INGOT))
			return base * IRON_INGOT_DEMAND;

		if (name.contains(INGOT))
			return base * INGOT_METAL_DEMAND;

		if (name.contains(GLASS_SHEET))
			return base * GLASS_SHEET_DEMAND;
		
		if (name.contains(GLASS_TUBE))
			return base * GLASS_TUBE_DEMAND;
		
		if (name.contains(SHEET))
			return base * SHEET_METAL_DEMAND;

		if (name.contains(TRUSS))
			return base * TRUSS_DEMAND;

		if (name.contains(STEEL))
			return base * STEEL_DEMAND;

		if (name.contains(FIBERGLASS))
			return base * FIBERGLASS_DEMAND;

		if (name.equalsIgnoreCase(BRICK))
			return base * BRICK_DEMAND;
		
		if (name.equalsIgnoreCase(LOGIC_BOARD))
			return base * LOGIC_BOARD_DEMAND;
		
		
		return base;
	}

	/**
	 * Gets the attachment part demand.
	 *
	 * @param part the part.
	 * @return demand
	 */
	private double getAttachmentPartsDemand(GoodsManager owner) {
		if (attachments.contains(getID())) {
			return ATTACHMENT_PARTS_DEMAND * (1 + owner.getDemandScore(this) / 3);
		}
		return 0;
	}


	/**
	 * Gets the EVA related demand for a part.
	 *
	 * @param part the part.
	 * @return demand
	 */
	private double getEVASuitPartsDemand(GoodsManager owner) {
		var evaSuitPartIDs = ItemResourceUtil.getEVASuitParts();
		if (evaSuitPartIDs != null && evaSuitPartIDs.contains(getID())) {
			
			Set<Mission> missions = owner.getSettlement().getMissionControl().getActiveMissions();
			
			int totalMembers = 1;
			
			for (Mission m: missions) {
				if (m instanceof VehicleMission vm) {
					Vehicle v = vm.getVehicle();
					if (!v.isInSettlement()) {
						totalMembers += vm.getMembers().size();
					}
				}
			}
			
			return totalMembers * owner.getEVASuitMod() * EVA_PARTS_VALUE * owner.getDemandScore(this);
		}
		return 0;
	}

	/**
	 * Gets the bot related demand for a part.
	 *
	 * @param part the part.
	 * @return demand
	 */
	private double getBotPartsDemand(GoodsManager owner) {
		var botPartIDs = ItemResourceUtil.getBotParts();
		if (botPartIDs != null && botPartIDs.contains(getID())) {
			return owner.getBotMod() * ROBOT_VALUE * owner.getDemandScore(this) / 3;
		}
		return 0;
	}
	
    /**
	 * Gets the demand for a part from construction sites.
	 * 
	 * @param owner
	 * @param settlement
	 * @param part
	 * @return
	 */
	private double getPartConstructionSiteDemand(GoodsManager owner, Settlement settlement, Part part) {
		double base = 0D;
		int id = getID();
		for (var s : settlement.getConstructionManager().getConstructionSites()) {
			if (s.isConstruction()) {
				double need = s.getCurrentConstructionStage().getPartNeeded(id);
				int missing = (int)need;
				if (missing > 0) {
//					logger.info(settlement, 10_000L, "Case 1 for " + part);
					if (part != null) {
						// Inject demand need immediately here
						double newDemand = calculateInjectPartDemand(part, owner, missing, CONSTRUCTION_SITE_REQUIRED_PART_FACTOR);
						
						base += newDemand;
						// Update the demand now
//						settlement.getGoodsManager().setDemandScore(this, newDemand);
					}
				}
			}
			else {
				// If construction has not started, should anticipate the need
				double need = s.getCurrentConstructionStage().getPartNeeded(id);
				int missing = (int)need;
				if (missing > 0) {
//					logger.info(settlement, 10_000L, "Case 2 for " + part);
					if (part != null) {
						// Inject demand need immediately here
						double newDemand = calculateInjectPartDemand(part, owner, missing, CONSTRUCTION_SITE_REQUIRED_PART_FACTOR / 5.0);
						
						base += newDemand;
						// Update the demand now
//						settlement.getGoodsManager().setDemandScore(this, newDemand);
					}
				}
			}

			// Anticipate the need for the next stage
			ConstructionStageInfo info = s.getNextConstructionStageInfo();
			if (info != null) {
				double need = info.getPartRequired(id) / 2;
				int missing = (int)need;
				if (missing > 0) {
//					logger.info(settlement, 10_000L, "Case 3 for " + part);
					if (part != null) {
						// Inject demand need immediately here
						base += calculateInjectPartDemand(part, owner, missing, CONSTRUCTION_SITE_REQUIRED_PART_FACTOR / 10.0);
					}
				}
			}
		}

		return Math.min(GoodsManager.MAX_DEMAND, base);
	}

	/**
	 * Calculates inject part demand.
	 * Note: will need to call separately to update immediately without waiting.
	 * 
	 * @param part
	 * @param owner
	 * @param missing
	 * @return
	 */
	public double calculateInjectPartDemand(Part part, GoodsManager owner, int missing, double factor) {
		double previousDemand = owner.getDemandScore(this);
		
		int storedNum = owner.getSettlement().getEquipmentInventory().getItemResourceStored(getID());

		double constructionDemand = computeNewConstructionDemand(storedNum, missing, factor, previousDemand);
		
		double maintDemand = getMaintenancePartsDemand(storedNum, owner.getSettlement(), part, previousDemand);
	
		double finalDemand = maintDemand + constructionDemand - previousDemand;
		
		// Output a detailed message	
		logger.info(owner.getSettlement(), 1_000L,
				"Calculated new Part inject demand for "
				+ part.getName() + ": "
				+ Math.round(previousDemand * 1000.0)/1000.0 
				+ " -> " 
				+ Math.round(finalDemand * 1000.0)/1000.0 
				+ " (Construction: " + Math.round(constructionDemand * 1000.0)/1000.0 
				+ " + Maint: " + Math.round(maintDemand * 1000.0)/1000.0 
				+ " - Previous: "
				+ Math.round(previousDemand * 1000.0)/1000.0 
				+ "). Quantity: " + missing
				+ "/" + storedNum + " (missing/stored).");	
		
		return finalDemand;
	}
	
	
	/**
	 * Gets the new demand from maintenance parts from a particular settlement.
	 * 
	 * @param previousNum
	 * @param settlement
	 * @param part
	 * @param previousDemand
	 * @return new demand
	 */
	double getMaintenancePartsDemand(int previousNum, Settlement settlement, Part part, double previousDemand) {
		int numMaintRequest = settlement.getBuildingManager().getMaintenanceDemand(part);
		
		return computeNewDemand(previousNum, numMaintRequest, PARTS_MAINTENANCE_VALUE, previousDemand);
	}
	
	/**
	 * Computes the new demand.
	 * 
	 * @param storedNum
	 * @param requestNum
	 * @param value
	 * @param previousDemand
	 * @return
	 */
	double computeNewDemand(int storedNum, int requestNum, double value, double previousDemand) {
		return Math.max(100, Math.max(previousDemand * 3, 1 + previousDemand * (value * Math.sqrt(requestNum / (1.0 + storedNum)))));
	}
	
	/**
	 * Computes the new construction demand.
	 * 
	 * @param storedNum
	 * @param request
	 * @param value
	 * @param previousDemand
	 * @return
	 */
	double computeNewConstructionDemand(int storedNum, int request, double value, double previousDemand) {
		return computeNewDemand(storedNum, request, value, previousDemand);
	}
	
    /**
     * Calculates the constant manufacturing demand.
     * 
     * @Note: if a new building is being put in place, must call this method again
     * to update constantManufacturingDemand
     * 
     * @param owner
     * @param settlement
     */
    private void calculateConstantManufacturingDemand(GoodsManager owner, Settlement settlement) {
    	constantManufacturingDemand = getConstantManufacturingDemand(owner, settlement);	
    }
    
    
    /**
	 * Gets the manufacturing demand for a part.
	 *
	 * @param part the part.
	 * @return demand (# of parts)
	 */
	private double getConstantManufacturingDemand(GoodsManager owner, Settlement settlement) {
		double base = 0D;

		// Get highest manufacturing tech level in settlement.
		int techLevel = ManufactureUtil.getHighestManufacturingTechLevel(settlement);
		for (int i = 0; i <= techLevel; i++) {
			for (ManufactureProcessInfo found : ManufactureUtil.getManufactureProcessesForTechLevel(techLevel)) {
				double manufacturingDemand = getPartManufacturingProcessDemand(owner, settlement, found);
				base += manufacturingDemand * (.5 + i * 1.25);
			}
		}
		
		
		return MathUtils.between(Math.sqrt(base + 0.1), 0.0, MAX_MANUFACTURING_DEMAND);
	}

	/**
	 * Gets the demand of an input part in a manufacturing process.
	 * @note: if a part serves as an input resource for a manu process, it will show up having
	 * a demand here. In case of 'Airleak patch', it will have zero demand.
	 * 
	 * @param owner
	 * @param settlement
	 * @param process
	 * @return
	 */
	private double getPartManufacturingProcessDemand(GoodsManager owner, Settlement settlement,
													ManufactureProcessInfo process) {
		Part part = getPart();
		double demand = 0D;
		double totalInputNum = 0D;

		ProcessItem partInput = null;
		for (var item : process.getInputList()) {
			if (part.getName().equalsIgnoreCase(item.getName())) {
				partInput = item;
			}
			totalInputNum += item.getAmount();
		}

		if (partInput != null) {

			double outputsValue = 0D;
			
			for (var item : process.getOutputList()) {
				if (!process.getInputList().contains(item)) {
					outputsValue += ManufactureUtil.getManufactureProcessItemGoodValuePoint(item, settlement, true);
				}
			}

			// Determine value of required process power.
			double powerHrsRequiredPerMillisol = process.getPowerRequired() * MarsTime.HOURS_PER_MILLISOL;
			double powerValue = powerHrsRequiredPerMillisol * settlement.getPowerGrid().getPowerValue();

			// Obtain the value of this resource
			double totalInputsValue = (outputsValue - powerValue);

			CommerceType cType = null;
			GoodType type = part.getGoodType();
			switch (settlement.getObjective()) {
				case BUILDERS_HAVEN: {
					if (GoodType.UTILITY == type
					|| GoodType.TOOL == type
					|| GoodType.RAW == type
					|| GoodType.CONSTRUCTION == type
					|| GoodType.ELECTRICAL == type
					|| GoodType.METALLIC == type
					|| GoodType.ATTACHMENT == type) {
						cType = CommerceType.BUILDING;
					}
				} break;

				case CROP_FARM: {
					if (GoodType.KITCHEN == type) {
						cType = CommerceType.CROP;
					}
				} break;

				case MANUFACTURING_DEPOT:
					cType = CommerceType.MANUFACTURING;
				break;

				case RESEARCH_CAMPUS: {
					if (GoodType.INSTRUMENT == type
					|| GoodType.ELECTRICAL == type
					|| GoodType.ELECTRONIC == type) {
						cType = CommerceType.RESEARCH;

					}
				} break;

				case TRADE_CENTER: {
					if (type == GoodType.VEHICLE) {
						cType = CommerceType.TRADE;
					}
				} break;

				case TRANSPORTATION_HUB: {
					if (type == GoodType.VEHICLE) {
						cType = CommerceType.TRANSPORT;

					}
				} break;

				case TOURISM: {
					if (GoodType.EVA == type
							|| GoodType.VEHICLE_HEAVY == type
							|| GoodType.VEHICLE == type
							|| GoodType.GEMSTONE == type) {
						cType = CommerceType.TOURISM;
					}
				} break;
			}

			if (cType != null) {
				totalInputsValue *= owner.getCommerceFactor(cType);
			}

			// Modify by other factors
			totalInputsValue *= MANUFACTURING_INPUT_FACTOR;
			if (totalInputsValue > 0D) {
				double partNum = partInput.getAmount();

				demand = totalInputsValue * partNum / totalInputNum;
			}
		}

		return demand;
	}

	/**
	 * Limit the demand for kitchen parts.
	 *
	 * @param part   the part.
	 * @param demand the original demand.
	 * @return the flattened demand
	 */
	private double getKitchenPartDemand(GoodsManager owner) {
		if (kithenWare.contains(getID())) {
			return owner.getDemandScore(this) * KITCHEN_DEMAND;
		}
		return 0D;
	}

	/**
	 * Gets the vehicle part factor for part demand.
	 * 
	 * @param owner
	 * @return
	 */
	private double getVehiclePartDemand(GoodsManager owner) {
		GoodType type = getGoodType();
		if (type == GoodType.VEHICLE) {
			return (1 + owner.getCommerceFactor(CommerceType.TOURISM)/30.0) * VEHICLE_PART_DEMAND;
		}
		return 0D;
	}

	/**
	 * Adjusts the fuel cell factor for part demand.
	 * 
	 * @param owner
	 * @return
	 */
	private double getFuelCellDemand() {
		int id = getID();
		if (id == ItemResourceUtil.METHANE_FUEL_CELL_ID
				|| id == ItemResourceUtil.METHANOL_FUEL_CELL_ID) {
			return FUEL_CELL_DEMAND;
		}
		if (id == ItemResourceUtil.METHANE_FUEL_CELL_STACK_ID
				|| id == ItemResourceUtil.METHANOL_FUEL_CELL_STACK_MEDIUM_ID
				|| id == ItemResourceUtil.METHANOL_FUEL_CELL_STACK_LARGE_ID) {
			return FUEL_CELL_STACK_DEMAND; 
		}

		return 0D;
	}
	
    /**
	 * Gets the Food Production demand for a part.
	 * 
	 * @param owner
	 * @param settlement
	 * @param part
	 * @return
	 */
	private static double getPartFoodProductionDemand(GoodsManager owner, Settlement settlement, Part part) {
		double demand = 0D;

		// Get highest Food Production tech level in settlement.
		if (FoodProductionUtil.doesSettlementHaveFoodProduction(settlement)) {
			int techLevel = FoodProductionUtil.getHighestFoodProductionTechLevel(settlement);
			Iterator<FoodProductionProcessInfo> i = FoodProductionUtil.getProcessesForTechSkillLevel(techLevel)
					.iterator();
			while (i.hasNext()) {
				double foodProductionDemand = getPartFoodProductionProcessDemand(owner, settlement, part, i.next());
				demand += foodProductionDemand;
			}
		}

		return demand;
	}
    
    	/**
	 * Gets the demand of an input part in a Food Production process.
	 *
	 * @param part    the input part.
	 * @param process the Food Production process.
	 * @return demand (# of parts)
	 */
	private static double getPartFoodProductionProcessDemand(GoodsManager owner, Settlement settlement,
															 Part part, FoodProductionProcessInfo process) {
		double demand = 0D;
		double totalInputNum = 0D;

		ProcessItem partInput = null;
		Iterator<ProcessItem> i = process.getInputList().iterator();
		while (i.hasNext()) {
			ProcessItem item = i.next();
			if ((ItemType.PART == item.getType()) && part.getName().equalsIgnoreCase(item.getName())) {
				partInput = item;
			}
			totalInputNum += item.getAmount();
		}

		if (partInput != null) {

			double outputsValue = 0D;
			Iterator<ProcessItem> j = process.getOutputList().iterator();
			while (j.hasNext()) {
				ProcessItem item = j.next();
				if (!process.getInputList().contains(item)) {
					outputsValue += FoodProductionUtil.getProcessItemValue(item, settlement, true);
				}
			}

			// Determine value of required process power.
			double powerHrsRequiredPerMillisol = process.getPowerRequired() * MarsTime.HOURS_PER_MILLISOL;
			double powerValue = powerHrsRequiredPerMillisol * settlement.getPowerGrid().getPowerValue();

			double totalInputsValue = (outputsValue - powerValue) * owner.getCommerceFactor(CommerceType.TRADE)
										* owner.getCommerceFactor(CommerceType.CROP)
										* FOOD_PRODUCTION_INPUT_FACTOR;
			if (totalInputsValue > 0D) {
				double partNum = partInput.getAmount();
				demand = totalInputsValue * (partNum / totalInputNum);
			}
		}

		return demand;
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
