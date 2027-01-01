/*
 * Mars Simulation Project
 * LoadingController.java
 * @date 2025-07-21
 * @author Barry Evans
 */
package com.mars_sim.core.vehicle.task;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mars_sim.core.building.BuildingManager;
import com.mars_sim.core.equipment.Container;
import com.mars_sim.core.equipment.Equipment;
import com.mars_sim.core.equipment.EquipmentOwner;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.logging.SimLogger;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.person.ai.NaturalAttributeType;
import com.mars_sim.core.person.ai.task.util.Worker;
import com.mars_sim.core.resource.ItemResourceUtil;
import com.mars_sim.core.resource.Part;
import com.mars_sim.core.resource.ResourceType;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.unit.UnitHolder;
import com.mars_sim.core.vehicle.Rover;
import com.mars_sim.core.vehicle.Vehicle;

/**
 * This class control the loading of a Vehicle of resources.
 * It creates a manifest that is depleted as resources are loaded.
 */
public class LoadingController implements Serializable {

	private static final long serialVersionUID = 1L;

	/**
	 * The amount of resources (kg) one person of average strength can load per
	 * millisol.
	 */
	private static final double LOAD_RATE = 20D;
		
	// Avoid transferring micro-small amount
	protected static final double SMALLEST_RESOURCE_LOAD = 0D; // 0.01;

	public static final String LOAD_EVENT = "Load Controller";

	/**
	 * Reason for a load failure
	 */
	public static final record LoadFailure(int resourceID, int failureCode) implements Serializable {
		private static final long serialVersionUID = 1L;
		
		public static final int LOAD_SHORTAGE = -1;
		public static final int LOAD_CAPACITY = -2;
	}

	/**
	 * This represents a single item that has to be loaded onto the vehicle.
	 */
	public static final class LoadItem implements Serializable {
		private final int resourceID;
		private final double required;
		private final boolean mandatory;
		private boolean failed = false;
		private double loaded = 0D;
		
		private LoadItem(int resourceID, double required, boolean mandatory) {
			this.resourceID = resourceID;
			this.required = required;
			this.mandatory = mandatory;
		}	

		/**
		 * An amount has been loaded.
		 * @param amount The amount that has been loaded
		 * @return True if the required amount has been fully loaded, false otherwise
		 */
		private boolean addLoaded(double amount) {
			loaded += amount;
			return (required - loaded) <= SMALLEST_RESOURCE_LOAD;
		}

		/**
		 * Gets the resource ID of this load item.
		 */
		public int getResourceID() {
			return resourceID;
		}

		/**
		 * Get the total required amount to load
		 */
		public double getRequired() {
			return required;
		}

		/**
		 * Gets the amount loaded so far for this item.
		 */
		public double getLoaded() {
			return loaded;
		}
		
		/**
		 * Gets the remaining amount to be loaded for this item.
		 */
		public double getRemaining() {
			return Math.max(0, required - loaded);
		}

		private void setFailed(boolean b) {
			failed = b;
		}

		/**
		 * Checks if this load item has failed to load.
		 */
		public boolean isFailed() {
			return failed;
		}

		/**
		 * Checks if this load item is mandatory.
		 */
		public boolean isMandatory() {
			return mandatory;
		}
	}

	// Resources that can be loaded in the background
	private static final Set<Integer> BACKGROUND_RESOURCES = Set.of(
			ResourceUtil.OXYGEN_ID,
			ResourceUtil.WATER_ID,
			ResourceUtil.METHANOL_ID
	);

	// Have to limit the precision of the amount loading to avoid
	// problem with the double precision
	private static final double AMOUNT_BASE = 1000000D;

	/** default logger. */
	private static SimLogger logger = SimLogger.getLogger(LoadingController.class.getName());

	private boolean targetFull = false;

	private final List<LoadItem> toLoad = new ArrayList<>();
	private final List<LoadItem> loaded = new ArrayList<>();
	
	private final EquipmentOwner sourceStore;
	private final EquipmentOwner targetStore;
	private final Settlement settlement;
	private final UnitHolder target;
	private final Vehicle vehicle;

	private final int totalItems;

	private LoadFailure failure = null;

	private final boolean isLoading;

	/**
	 * Unloads a Vehicle into a Settlement with a manifest.
	 *
	 * @param vehicle Vehicle to unload
	 * @param settlement Target of resources for the unload
	 * @param manifest Defines what supplies are to be unloaded
	 */
	public LoadingController(Vehicle vehicle, Settlement settlement,
							 SuppliesManifest manifest) {
		this.settlement = settlement;
		this.sourceStore = vehicle.getEquipmentInventory();
		this.vehicle = vehicle;
		this.targetStore = settlement.getEquipmentInventory();
		this.target = settlement;
		this.isLoading = false; // Unloading from vehicle to settlement

		// Convert manifest into load items
		toLoad.addAll(toLoadItems(manifest.getAmounts(true), true));
		toLoad.addAll(toLoadItems(manifest.getAmounts(false), false));
		toLoad.addAll(toLoadItems(manifest.getEquipment(true), true));
		toLoad.addAll(toLoadItems(manifest.getEquipment(false), false));
		toLoad.addAll(toLoadItems(manifest.getItems(true), true));
		toLoad.addAll(toLoadItems(manifest.getItems(false), false));

		this.totalItems = toLoad.size();
	}

	/**
	 * Loads a vehicle with a manifest from a Settlement.
	 * 
	 * @param settlement Source of resources for the load
	 * @param vehicle Vehicle to load
	 * @param manifest Defines what supplies are to be loaded
	 */
	public LoadingController(Settlement settlement, Vehicle vehicle,
							 SuppliesManifest manifest) {
		this.settlement = settlement;
		this.sourceStore = settlement.getEquipmentInventory();
		this.vehicle = vehicle;
		this.targetStore = vehicle.getEquipmentInventory();
		this.target = vehicle;
		this.isLoading = true; // Loading from settlement to vehicle

		// Reduce what is already in the Vehicle
		toLoad.addAll(removeTargetAmounts(manifest.getAmounts(true), true));
		toLoad.addAll(removeTargetAmounts(manifest.getAmounts(false), false));
		toLoad.addAll(removeTargetEquipment(manifest.getEquipment(true), true));
		toLoad.addAll(removeTargetEquipment(manifest.getEquipment(false), false));
		toLoad.addAll(removeTargetItems(manifest.getItems(true), true));
		toLoad.addAll(removeTargetItems(manifest.getItems(false), false));

		this.totalItems = toLoad.size();
	}

	/**
	 * Converts a map of item IDs to quantities into a list of LoadItem objects.
	 * @param items Map of item IDs to quantities
	 * @param required Whether the items are required for the load
	 * @return List of LoadItem objects representing the items to be loaded
	 */
	private static List<LoadItem> toLoadItems(Map<Integer, ? extends Number> items, boolean required) {
		return items.entrySet().stream()
						.map(entry -> new LoadItem(entry.getKey(), entry.getValue().doubleValue(), required))
						.toList();
	}

	private List<Equipment> getEquipmentSet(EquipmentOwner source, EquipmentType eType) {
		return source.getEquipmentSet().stream()
				.filter(e -> e.getEquipmentType() == eType)
				.toList();
	}

	/**
	 * Remove any equipment the Vehicle has from the manifest. Equipment completely loaded
	 * in the vehicle will be removed from the manifest.
	 * Return a list of LoadItem objects representing the equipment still needed.
	 * @param equipment Map of equipment IDs to quantities
	 * @param required Whether the equipment is required for the load
	 */
	private List<LoadItem> removeTargetEquipment(Map<Integer, Integer> equipment, boolean required) {
		List<LoadItem> newToLoad = new ArrayList<>();
		for (var eqm : equipment.entrySet()) {
			EquipmentType eType = EquipmentType.convertID2Type(eqm.getKey());
			int amountLoaded = getEquipmentSet(targetStore, eType).size();
			int quantity = eqm.getValue().intValue() - amountLoaded;
			if (quantity > 0) {
				newToLoad.add(new LoadItem(eqm.getKey(), quantity, required));
			}
		}

		return newToLoad;
	}

	/**
	 * Remove any amount resources the target already has from the manifest. Resource completely present
	 * in the target will be removed from the manifest.
	 * 
	 * @param resources Map of resource IDs to quantities
	 * @param required Whether the resource is required for the load
	 */
	private List<LoadItem> removeTargetAmounts(Map<Integer, Double> resources, boolean required) {
		List<LoadItem> newToLoad = new ArrayList<>();
		for (var resourceEntry : resources.entrySet()) {
			Integer resourceId = resourceEntry.getKey();
			double amountLoaded = targetStore.getAllAmountResourceStored(resourceId);
			var quantity = resources.get(resourceId).doubleValue() - amountLoaded;
			if (quantity > 0) {
				newToLoad.add(new LoadItem(resourceId, quantity, required));
			}
		}

		return newToLoad;
	}

	/**
	 * Remove any Items the target already has from the manifest. Items completely present
	 * in the target will be removed from the manifest.
	 * @param items Map of item IDs to quantities
	 * @param required Whether the item is required for the load
	 */
	private List<LoadItem> removeTargetItems(Map<Integer, Integer> items, boolean required) {
		List<LoadItem> newToLoad = new ArrayList<>();
		for (var item : items.entrySet()) {
			int amountLoaded = targetStore.getItemResourceStored(item.getKey());
			int quantity = item.getValue().intValue() - amountLoaded;
			if (quantity > 0) {
				newToLoad.add(new LoadItem(item.getKey(), quantity, required));
			}
		}

		return newToLoad;
	}

	/**
	 * A Worker executes some effort on the load plan.
	 * 
	 * @param worker Worker performing the loading task.
	 * @param time The amount of time (millisol) the worker has to perform the loading task.
	 * @return true if the load is completed, false otherwise. Stops if the target is full.
	 */
	public boolean execute(Worker worker, double time) {
		int strength = worker.getNaturalAttributeManager().getAttribute(NaturalAttributeType.STRENGTH);
		double strengthModifier = .1D + (strength * .018D);
		double amountLoading = Math.round((LOAD_RATE * strengthModifier * time / 12D) * AMOUNT_BASE) / AMOUNT_BASE;
		
		// Work through the loading process
		LoadItem lastQuantity = null;
		while(!toLoad.isEmpty() && (failure == null)) {
			var nextQuantity = toLoad.get(0);

			// Check it's Ok to carry on. Must have an amount to load and
			// not repeating the same item
			if (amountLoading <= 0D || nextQuantity.equals(lastQuantity)) {
				break;
			}
			amountLoading = loadQuantity(amountLoading, nextQuantity);
		}

		// Should the load stop for this worker? Either fully loaded or did not
		// use load amount (that means load couldn't complete it
		boolean completed = toLoad.isEmpty();
		
		// If not completed then check that the vehicle still has a capacity
		if (!completed) {
			targetFull = targetStore.getRemainingCargoCapacity() < 10D;
			if (targetFull) {
				completed = true;
				logger.warning(vehicle, "Vehicle full so loading completed");
			}
		}

		if (completed) {
			stopLoading();
		}

		return (amountLoading > 0D) || completed;
	}

	/**
	 * Stop the loading process for the vehicle.
	 * The appropriate loading or unloading status will be cleared.
	 */
	private void stopLoading() {
		if (isLoading) {
			vehicle.setLoading(null);
		}
		else {
			removeDead();
			vehicle.setUnloading(null);
		}

		logger.fine(vehicle, "Loading stopped");
	}

	/**
	 * When unloading, dead bodies must be removed.
	 * Vehicle must be at the home settlement.
	 */
	private void removeDead() {
		if (vehicle instanceof Rover r && vehicle.getAssociatedSettlement().equals(settlement)) {
	    	var deadBodies = r.getCrew().stream()
    							.filter(Person::isDeclaredDead)
    							.toList();
			if (!deadBodies.isEmpty()) {
				logger.info(r, "Unloading dead bodies:" + deadBodies.size());
    			for (Person p : deadBodies) {
					r.removePerson(p);
					if (p.transfer(settlement)) {
						BuildingManager.addPatientToMedicalBed(p, settlement);			
					}
				}
    		}
		}
	}

	/**
	 * Load a quantity of the specified item into the vehicle.
	 * @param amountLoading the amount (kg) the worker can load in this time period.
	 * @param nextQuantity the next quantity of the item to load.
	 * @return the remaining amount (kg) the worker can load in this time period.
	 */
	private double loadQuantity(double amountLoading, LoadItem nextQuantity) {

		// Determine the type of the next quantity and call the appropriate loading method
		switch (ResourceType.getType(nextQuantity.getResourceID())) {
			case ResourceType.ITEM_RESOURCE:
				return transferItemResource(amountLoading, nextQuantity);
			case ResourceType.AMOUNT_RESOURCE:
				return transferAmountResource(amountLoading, nextQuantity);
			case ResourceType.EQUIPMENT_RESOURCE:
				return transferEquipment(amountLoading, nextQuantity);
			default:
				throw new IllegalArgumentException("Unsupported resource type: " + ResourceType.getType(nextQuantity.getResourceID()));
		}
	}

	/**
	 * Record a load operation being performed for a specific quantity.
	 * @param amountLoaded the amount (kg) attempted to load.
	 * @param failureCode reason the load operation failed.
	 * @param quantity the load item being processed.
	 */
	private void recordLoad(double amountLoaded, int failureCode, LoadItem quantity) {
		boolean loadComplete = false;
		if (quantity.addLoaded(amountLoaded)) {
			loadComplete = true;
			logger.fine(vehicle, "Completed full loading " + ResourceType.getName(quantity.getResourceID()));
		}
		else if (failureCode != 0) {
			var failText = switch(failureCode) {
				case LoadFailure.LOAD_SHORTAGE -> "Source shortage";
				case LoadFailure.LOAD_CAPACITY -> "Target capacity reached";
				default -> "Unknown failure";
			};
			var resourceName = ResourceType.getName(quantity.getResourceID());
			if (quantity.isMandatory()) {
				failure = new LoadFailure(quantity.getResourceID(), failureCode);
				logger.severe(vehicle, "Failed to fully load mandatory " + resourceName + " due to " + failText);
				stopLoading();
			}
			else {
				logger.warning(vehicle, "Failed to fully load optional " + resourceName + " due to " + failText);
				loadComplete = true;
			}
			quantity.setFailed(true);
		}

		if (loadComplete && toLoad.remove(quantity)) {
			loaded.add(quantity);

			if (toLoad.isEmpty()) {
				stopLoading();
			}
			vehicle.fireUnitUpdate(LOAD_EVENT, quantity);
		}
	}

	/**
	 * Transfers the amount resource from the source store into the target store.
	 *
	 * @param amountLoading the amount (kg) the person can load in this time period.
	 * @param quantity the load item containing the resource and quantity information.
	 * @return the remaining amount (kg) the person can load in this time period.
	 */
	private double transferAmountResource(double amountLoading, LoadItem quantity) {

		int id = quantity.getResourceID();

		// Determine amount to load.
		var loadFailed = 0;
		double amountNeeded = quantity.getRemaining();
		double amountToLoad = Math.min(amountNeeded, amountLoading);

		if (amountToLoad > 0) {
			// Check if enough resource in source inventory.
			double sourceStored = sourceStore.getAllAmountResourceStored(id);

			// Does the source store have enough stored resource ?
			if (sourceStored < amountToLoad) {
				loadFailed = LoadFailure.LOAD_SHORTAGE;
				amountToLoad = sourceStored;
			}

			// Check remaining capacity in target store.
			double remainingCapacity = targetStore.getRemainingSpecificCapacity(id);
			if (remainingCapacity < amountToLoad) {
				loadFailed = LoadFailure.LOAD_CAPACITY;
				amountToLoad = remainingCapacity;
			}

			// Load resource from source store to target store.
			if (amountToLoad > 0) {
				// Take resource from the source store
				sourceStore.retrieveAmountResource(id, amountToLoad);
				// Store resource in the target store
				targetStore.storeAmountResource(id, amountToLoad);
			}
		}

		// Check if this resource is complete
		recordLoad(amountToLoad, loadFailed, quantity);

		// Return remaining amount that can be loaded by person this time period.
		return amountLoading - amountToLoad;
	}


	/**
	 * Transfers the item resource from the source store into the target store.
	 *
	 * @param amountLoading the amount (kg) the person can load in this time period.
	 * @param mandatory      true if the item resource is required to load, false if
	 *                      optional.
	 * @return the remaining amount (kg) the person can load in this time period.
	 */
	private double transferItemResource(double amountLoading, LoadItem quantity) {

		int id = quantity.getResourceID();
		Part p = ItemResourceUtil.findItemResource(id);
		int loadFailed = 0;
		
		// Determine number to load. Could load at least one
		// Part if needed
		int amountNeeded = (int)quantity.getRemaining();
		int amountCouldLoad = Math.max(1, (int)(amountLoading/p.getMassPerItem()));
		int amountToLoad = Math.min(amountNeeded, amountCouldLoad);
		if (amountToLoad > 0) {
			// Check if enough resource in source inventory.
			int sourceStored = sourceStore.getItemResourceStored(id);

			// Has enough stored resource?
			if (sourceStored < amountToLoad) {
				amountToLoad = sourceStored;
				loadFailed = LoadFailure.LOAD_SHORTAGE;
			}

			// Check remaining capacity in target inventory.
			double remainingMassCapacity = targetStore.getRemainingCargoCapacity();
			if (remainingMassCapacity < 0D) {
				remainingMassCapacity = 0D;
			}
			double loadingMass = amountToLoad * p.getMassPerItem();
			if (remainingMassCapacity < loadingMass) {
				amountToLoad = (int) Math.floor(remainingMassCapacity/p.getMassPerItem());
				loadFailed = LoadFailure.LOAD_CAPACITY;
			}

			// Take resource from the source store
			sourceStore.retrieveItemResource(id, amountToLoad);
			// Store resource in the target store
			targetStore.storeItemResource(id, amountToLoad);
		}

		// Check if this resource is complete
		recordLoad(amountToLoad, loadFailed, quantity);

		// Return remaining amount that can be loaded by person this time period.
		return amountLoading - (amountToLoad * p.getMassPerItem());
	}

	/**
	 * Moves the equipment out of a manifest from the source store into the target.
	 *
	 * @param amountLoading the amount (kg) the person can load in this time period.
	 * @param quantity the load item being processed.
	 * @return the remaining amount (kg) the person can load in this time period.
	 */
	private double transferEquipment(double amountLoading, LoadItem quantity) {

		var loadFailed = 0;
		int eqmLoaded = 0;
		int eqmNeeded = (int)quantity.getRemaining();
		if (eqmNeeded > 0) {
			// How many available ?
			EquipmentType eType = EquipmentType.convertID2Type(quantity.getResourceID());

			// Take equipment from the settlement with empty ones prioritized
			List<Equipment> list = getEquipmentSet(sourceStore, eType).stream()
								.sorted((a,b) -> compareEmptyEquipment(a, b))
								.toList();

			// Load as much as possible
			for (Equipment eq : list) {
				// Put this equipment into the target store
				boolean done = eq.transfer(target);

				if (!done) {
					logger.warning(target, "Cannot store Equipment " + eq.getName());
					loadFailed = LoadFailure.LOAD_CAPACITY;
					break;
				}
				else {
					amountLoading -= eq.getMass();
					eqmLoaded++;

					// Check can still keep going
					if ((eqmLoaded == eqmNeeded) || (amountLoading <= 0D)) {
						break;
					}
				}

				// Unload contents as well
				if (!isLoading && eq instanceof Container gc) {
					gc.transferContents(targetStore);
				}
			}
		}

		// If worker had capacity left then mark load as failed otherwise they would have exhausted
		// their capacity
		if ((loadFailed == 0) && (eqmLoaded != eqmNeeded) && amountLoading > 0D) {
			loadFailed = LoadFailure.LOAD_SHORTAGE;
		}
		recordLoad(eqmLoaded, loadFailed, quantity);

		// Return remaining amount that can be loaded by person this time period.
		return amountLoading;
	}

	/**
	 * Compares two pieces of equipment based on whether they are empty.
	 * Empty equipment comes before non-empty equipment.
	 */
	private static int compareEmptyEquipment(Equipment a, Equipment b) {
		var emptyA = a.isEmpty(true);
		var emptyB = b.isEmpty(true);
		if (emptyA == emptyB) {
			return 0;
		}
		// Is A is empty then it comes before B because the latter mhst be full
		return emptyA ? -1 : 1;
	}

	/**
	 * This is called in the background from the Drone/Rover time pulse method
	 * to load resources. But why is it different to the loadResources above,
	 * it uses a different definition of resources needed.
	 * 
	 * @param amountLoading
	 */
	public void backgroundLoad(double amountLoading) {

		if (failure != null) {
			return;
		}

		var backgroundQuantities = toLoad.stream()
										  .filter(item -> BACKGROUND_RESOURCES.contains(item.getResourceID()))
										  .toList();
		for (var item : backgroundQuantities) {
			// Load this resource
			if (transferAmountResource(amountLoading, item) <= 0D) {
				return;
			}
		}
	}

	/**
	 * Is the loading plan completed successfully for the mandatory details ?
	 */
	public boolean isSucessfullyCompleted() {
		// Manifest is empty so complete
		return failure == null && (toLoad.isEmpty() || targetFull);
	}

	/**
	 * Gets the list of items that are still to be loaded into the vehicle.
	 */
	public List<LoadItem> getToLoad() {
		return toLoad;
	}

	/**
	 * Gets the list of items that have been successfully loaded into the vehicle.
	 */
	public List<LoadItem> getLoaded() {
		return loaded;
	}

	/**
	 * Get the first failed mandatory resource.
	 */
	public LoadFailure getFailure() {
		return failure;
	}

	/**
	 * Returns the settlement providing the resources for the load.
	 * 
	 * @return
	 */
	public Settlement getSettlement() {
		return settlement;
	}

	/**
	 * Gets the vehicle that is the target of this loading plan.
	 * 
	 * @return
	 */
    public Vehicle getVehicle() {
		return vehicle;
    }

	/**
	 * Get the percent progress of the loading. The percentage is based on the number of items loaded.
	 * @return Number between 0 and 100
	 */
    public int getProgress() {
		if (totalItems == 0) {
			return 100;
		}
        return (100 * loaded.size()) / totalItems;
    }

	/**
	 * Is this plan loading the Vehicle. 
	 * @return true if loading, false if unloading.
	 */
    public boolean isLoading() {
        return isLoading;
    }
}
