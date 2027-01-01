/*
 * Mars Simulation Project
 * LoadingControllerTest
 * @date 2023-04-16
 * @author Scott Davis
 */

package com.mars_sim.core.vehicle.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mars_sim.core.equipment.EquipmentInventory;
import com.mars_sim.core.equipment.EquipmentOwner;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.person.ai.NaturalAttributeType;
import com.mars_sim.core.resource.ItemResourceUtil;
import com.mars_sim.core.resource.ResourceType;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.test.MarsSimUnitTest;
import com.mars_sim.core.vehicle.Rover;
import com.mars_sim.core.vehicle.StatusType;
import com.mars_sim.core.vehicle.Vehicle;
import com.mars_sim.core.vehicle.task.LoadingController.LoadFailure;
import com.mars_sim.core.vehicle.task.LoadingController.LoadItem;



/**
 * Tests the loading controller operation for vehicles.
 */
public class LoadingControllerTest extends MarsSimUnitTest {

	// Extra amount to add to resource to handle double arithmetic mismatch
	private static final String SMALL_HAMMER = "small hammer";
	private static final String FIRE_EXTINGUSHER = "fire extinguisher";
	private static final String PIPE_WRENCH = "pipe wrench";

	private Settlement settlement = null;
	private Rover vehicle;
	private Person person;
	private Integer pipeWrenchID;
	private Integer smallHammerID;
	private Integer fireExtinguisherID;

	@BeforeEach
	void setUp() {
		super.init();

		// Create test settlement.
		settlement = buildSettlement("Mock");
		vehicle = buildRover(settlement, "V", LocalPosition.DEFAULT_POSITION, CARGO_ROVER);
		person = buildPerson("Fred", settlement);
	
		// Make the person strong to get loading quicker
		person.getNaturalAttributeManager().setAttribute(NaturalAttributeType.STRENGTH, 40);

		smallHammerID = ItemResourceUtil.findIDbyItemResourceName(SMALL_HAMMER);
		fireExtinguisherID = ItemResourceUtil.findIDbyItemResourceName(FIRE_EXTINGUSHER);
		pipeWrenchID = ItemResourceUtil.findIDbyItemResourceName(PIPE_WRENCH);
    }

	/*
	 * Test method for 'com.mars_sim.simulation.person.ai.task.LoadVehicle.LoadingPhase(double)'
	 */
	@Test
	void testBackgroundLoadingSuccess() {
		var requiredResourcesMap = new SuppliesManifest();
		requiredResourcesMap.addAmount(ResourceUtil.OXYGEN_ID, 20D, true);
		requiredResourcesMap.addAmount(ResourceUtil.METHANOL_ID, 10D, true);

		loadSettlement(settlement, requiredResourcesMap);

		LoadingController controller = vehicle.setLoading(requiredResourcesMap);
		int loadingCount = 0;
		while (loadingCount < 100) {
			controller.backgroundLoad(80);
			loadingCount++;
		}
		assertTrue((loadingCount > 1), "Multiple loadings");
		assertTrue(controller.isSucessfullyCompleted(), "Loading controller complete");

		checkedStoredResources(vehicle.getEquipmentInventory(), requiredResourcesMap);

		assertFalse(vehicle.haveStatusType(StatusType.LOADING), "Vehicle clear of LOADING");
		assertNull(vehicle.getLoadingPlan(), "Vehicle loading controller cleared");
	}

	/*
	 * Test method for 'com.mars_sim.simulation.person.ai.task.LoadVehicle.LoadingPhase(double)'
	 */
	@Test
	void testBackgroundLoadingFailure() {
		var availableResourcesMap = new SuppliesManifest();
		availableResourcesMap.addAmount(ResourceUtil.METHANOL_ID, 10D, true);

		loadSettlement(settlement, availableResourcesMap);

		// Add a resource that is not present
		var requiredResourcesMap = new SuppliesManifest(availableResourcesMap);
		requiredResourcesMap.addAmount(ResourceUtil.OXYGEN_ID, 20D, true);

		LoadingController controller = vehicle.setLoading(requiredResourcesMap);
		int loadingCount = 0;
		while (loadingCount < 100) {
			controller.backgroundLoad(80);
			loadingCount++;
		}
		assertTrue((loadingCount > 1), "Multiple loadings");
		assertFalse(controller.isSucessfullyCompleted(), "Loading controller complete");

		var failure = controller.getFailure();
		assertNotNull(failure, "Failure should not be null");
		assertEquals(ResourceUtil.OXYGEN_ID, failure.resourceID(), "Failed resource should be OXYGEN");
		assertEquals(LoadFailure.LOAD_SHORTAGE, failure.failureCode(), "Failure code should be settlement shortage");

		checkedStoredResources(vehicle.getEquipmentInventory(), availableResourcesMap);
	}

	/*
	 * Test method loading Equipment
	 */
	@Test
	void testLoadRequiredEquipment() {
		var manifest = new SuppliesManifest();
		manifest.setMinEquipment(EquipmentType.BARREL.getResourceID(), 10, true);
		manifest.setMinEquipment(EquipmentType.SPECIMEN_BOX.getResourceID(), 5, true);
		manifest.setMinEquipment(EquipmentType.EVA_SUIT.getResourceID(), 4, true);

		// Load the manifest
		var controller = testLoading(100, manifest);
		checkLoadedItems(controller.getLoaded(), manifest);
	}

	/*
	 * Test method loading Equipment
	 */
	@Test
	void testLoadOptionalEquipment() {
		var manifest = new SuppliesManifest();
		manifest.setMinEquipment(EquipmentType.BARREL.getResourceID(), 10, true);
		manifest.setMinEquipment(EquipmentType.SPECIMEN_BOX.getResourceID(), 5, true);
		manifest.setMinEquipment(EquipmentType.GAS_CANISTER.getResourceID(), 10, false);

		// Load the manifest
		testLoading(100, manifest);
	}

	/*
	 * Test method for 'com.mars_sim.simulation.person.ai.task.LoadVehicle.LoadingPhase(double)'
	 */
	@Test
	void testLoadFailedEquipment() {
		var requiredResourcesMap = new SuppliesManifest();
		requiredResourcesMap.setMinEquipment(EquipmentType.BAG.getResourceID(), 50, true);

		LoadingController controller = vehicle.setLoading(requiredResourcesMap);

		// Do the last load and it should fail
		controller.execute(person, 1D);

		// Vehicle is not loaded and failed
		assertEquals(0, controller.getProgress(), "Controller progress");
		assertFalse(controller.isSucessfullyCompleted(), "Vehicle loaded");

		var failure = controller.getFailure();
		assertNotNull(failure, "Failure should not be null");
		assertEquals(EquipmentType.BAG.getResourceID(), failure.resourceID(), "Vehicle load did not failed");
		assertEquals(LoadFailure.LOAD_SHORTAGE, failure.failureCode(), "Failure code should be settlement shortage");
	}

	/*
	 * Test method loading Equipment
	 */
	@Test
	void testLoadMissingOptionalEquipment() {
		var manifest = new SuppliesManifest();
		manifest.setMinEquipment(EquipmentType.BARREL.getResourceID(), 10, true);
		manifest.setMinEquipment(EquipmentType.SPECIMEN_BOX.getResourceID(), 5, true);
		manifest.setMinEquipment(EquipmentType.GAS_CANISTER.getResourceID(), 10, false);

		loadSettlement(settlement, manifest);

		// Add an extra resource that will not be present
		int missingId = EquipmentType.LARGE_BAG.getResourceID();
		var expanded = new SuppliesManifest(manifest);
		expanded.setMinEquipment(missingId, 10, false);

		var controller = loadIt(100, expanded);

		// Check the failed item presence
		var failed = controller.getLoaded().stream()
				.filter(LoadItem::isFailed)
				.findFirst()
				.orElse(null);
		assertNotNull(failed, "Failed item should be present");
		assertEquals(missingId, failed.getResourceID(), "Failed item should be the missing one");

		var valid = controller.getLoaded().stream()
				.filter(item -> !item.isFailed())
				.toList();
		checkLoadedItems(valid, manifest);

		// Check Equipment that was present in settlement
		var vechEO = vehicle.getEquipmentInventory();
		checkTargetInventory(vechEO, manifest);

		EquipmentType eType = EquipmentType.convertID2Type(missingId);
		long optionalLoaded = vechEO.getEquipmentSet().stream()
				.filter(e -> (e.getEquipmentType() == eType))
				.count();
		assertEquals(0, optionalLoaded, "Optional Equipment loaded");
	}



	/*
	 * Test method loading Resource Items
	 */
	@Test
	 void testLoadRequiredItemResources() {
		var manifest = new SuppliesManifest();
		manifest.setMinItem(fireExtinguisherID, 1, true);
		manifest.setMinItem(smallHammerID, 2, true);

		// Load the manifest
		var controller = testLoading(100, manifest);
		checkLoadedItems(controller.getLoaded(), manifest);

	}

	/*
	 * Test method loading Resource Items
	 */
	@Test
	void testLoadOptionalItemResources() {
		var manifest = new SuppliesManifest();
		manifest.setMinItem(fireExtinguisherID, 1, true);
		manifest.setMinItem(smallHammerID, 2, true);

		manifest.setMinItem(pipeWrenchID, 10, false);

		// Load the manifest
		testLoading(100,manifest);
	}

	/*
	 * Load with optional resource present
	 */
	@Test
	void testLoadMissingOptionalItemResources() {
		var manifest = new SuppliesManifest();
		manifest.setMinItem(fireExtinguisherID, 1, true);
		manifest.setMinItem(smallHammerID, 2, true);

		manifest.setMinItem(pipeWrenchID, 10, false);

		testLoadOptionalResources(100, manifest,
								  ItemResourceUtil.SLS_3D_PRINTER_ID);
	}

	/*
	 * Test method for 'com.mars_sim.simulation.person.ai.task.LoadVehicle.LoadingPhase(double)'
	 */
	@Test
	void testLoadRequiredAmountResources() {
		var manifest = new SuppliesManifest();
		manifest.addAmount(ResourceUtil.FOOD_ID, 30D, true);
		manifest.addAmount(ResourceUtil.WATER_ID, 10D, true);

		// Load the manifest
		var controller = testLoading(200, manifest);
		checkLoadedItems(controller.getLoaded(), manifest);

	}

	/*
	 * Test method for 'com.mars_sim.simulation.person.ai.task.LoadVehicle.LoadingPhase(double)'
	 */
	@Test
	void testLoadFailedAmountResources() {
		var requiredResourcesMap = new SuppliesManifest();
		// Add 50kg food to the manifest
		requiredResourcesMap.addAmount(ResourceUtil.FOOD_ID, 50D, true);

		LoadingController controller = vehicle.setLoading(requiredResourcesMap);

		// Do the last load and it should fail
		controller.execute(person, 1D);

		// Vehicle is not loaded and failed
		assertFalse(controller.isSucessfullyCompleted(), "Vehicle loaded");

		var failure = controller.getFailure();
		assertNotNull(failure, "Failure should not be null");
		assertEquals(LoadFailure.LOAD_SHORTAGE, failure.failureCode(), "Failure code should be settlement");
		assertEquals(ResourceUtil.FOOD_ID, failure.resourceID(), "Vehicle load did not failed");
	}

		/*
	 * Test method for 'com.mars_sim.simulation.person.ai.task.LoadVehicle.LoadingPhase(double)'
	 */
	@Test
	void testLoadCapacityAmountResources() {
		var requiredResourcesMap = new SuppliesManifest();

		var vehicleCapacity = vehicle.getEquipmentInventory().getCargoCapacity();
		// Add too much water to the manifest
		requiredResourcesMap.addAmount(ResourceUtil.WATER_ID, vehicleCapacity + 10, true);
		
		// Add resources to Settlement
		loadSettlement(settlement, requiredResourcesMap);

		LoadingController controller = vehicle.setLoading(requiredResourcesMap);

		// Do the last load and it should fail. Assume worse of 1kg loaded per call
		LoadFailure failure = null;
		for(int i = 0; i < vehicleCapacity; i++) {
			controller.execute(person, 10D);
			failure = controller.getFailure();
			if (failure != null) {
				break;
			}
		}

		// Vehicle is not loaded and failed
		assertFalse(controller.isSucessfullyCompleted(), "Vehicle loaded");

		assertNotNull(failure, "Failure should not be null");
		assertEquals(LoadFailure.LOAD_CAPACITY, failure.failureCode(), "Failure code should be capacity");
		assertEquals(ResourceUtil.WATER_ID, failure.resourceID(), "Vehicle load did not failed");
	}


	/*
	 * Test method for 'com.mars_sim.simulation.person.ai.task.LoadVehicle.LoadingPhase(double)'
	 */
	@Test
	void testLoadOptionalAmountResources() {
		var manifest = new SuppliesManifest();
		manifest.addAmount(ResourceUtil.FOOD_ID, 20D, true);
		manifest.addAmount(ResourceUtil.WATER_ID, 10D, true);

		manifest.addAmount(ResourceUtil.CO2_ID, 4D, false);

		// Load the manifest
		testLoading(200, manifest);
	}

	/*
	 * Load with optional resource present
	 */
	@Test
	void testLoadMissingOptionalAmountResources() {
		var manifest = new SuppliesManifest();
		manifest.addAmount(ResourceUtil.FOOD_ID, 100D, true);

		manifest.addAmount(ResourceUtil.CO2_ID, 4D, false);

		testLoadOptionalResources(100, manifest,
								  ResourceUtil.NITROGEN_ID);
	}

	/*
	 * Test method loading Equipment
	 */
	@Test
	void testLoadFull() {
		var manifest = new SuppliesManifest();
		manifest.setMinEquipment(EquipmentType.getResourceID(EquipmentType.BARREL), 5, true);
		manifest.setMinEquipment(EquipmentType.getResourceID(EquipmentType.SPECIMEN_BOX), 5, true);

		manifest.setMinEquipment(EquipmentType.getResourceID(EquipmentType.GAS_CANISTER), 5, false);

		manifest.addAmount(ResourceUtil.FOOD_ID, 100D, true);
		manifest.setMinItem(fireExtinguisherID, 1, true);
		manifest.setMinItem(smallHammerID, 2, true);

		manifest.addAmount(ResourceUtil.CO2_ID, 4D, false);
		manifest.setMinItem(pipeWrenchID, 5, false);

		// Load the manifest
		var controller = testLoading(200, manifest);
		checkLoadedItems(controller.getLoaded(), manifest);
		assertEquals(100, controller.getProgress(), "Controller progress");
		assertFalse(vehicle.haveStatusType(StatusType.LOADING), "Vehicle cleared of LOADING");
	}

	/*
	 * Test method loading Equipment
	 */
	@Test
	void testUnloadFull() {
		var manifest = new SuppliesManifest();
		manifest.setMinEquipment(EquipmentType.getResourceID(EquipmentType.BARREL), 5, true);
		manifest.setMinEquipment(EquipmentType.getResourceID(EquipmentType.SPECIMEN_BOX), 5, true);

		manifest.setMinEquipment(EquipmentType.getResourceID(EquipmentType.GAS_CANISTER), 5, false);

		manifest.addAmount(ResourceUtil.FOOD_ID, 100D, true);
		manifest.setMinItem(fireExtinguisherID, 1, true);
		manifest.setMinItem(smallHammerID, 2, true);

		manifest.addAmount(ResourceUtil.CO2_ID, 4D, false);
		manifest.setMinItem(pipeWrenchID, 5, false);

		// Load the manifest
		// Add resources to Settlement
		loadVehicle(vehicle, manifest);

		var targetEO = settlement.getEquipmentInventory();

		// Load the manifest
		LoadingController controller = vehicle.setUnloading(manifest);
		assertTrue(vehicle.haveStatusType(StatusType.UNLOADING), "Vehicle has of UNLOADING");

		executeController(controller, 200);
		checkTargetInventory(targetEO, manifest);

		checkLoadedItems(controller.getLoaded(), manifest);
		assertEquals(100, controller.getProgress(), "Controller progress");
		assertFalse(vehicle.haveStatusType(StatusType.UNLOADING), "Vehicle cleared of UNLOADING");
	}

	@Test
	void testUnloadDead() {
		var manifest = new SuppliesManifest();
		manifest.setMinItem(fireExtinguisherID, 1, true);

		var dead = buildPerson("Dead Person", settlement);
		dead.transfer(vehicle);
		assertTrue(vehicle.getCrew().contains(dead), "Dead person added to vehicle crew");

		var com = getConfig().getMedicalConfiguration().getComplaintByID("STARVATION");
		var pc = dead.getPhysicalCondition();
		var problem = pc.addMedicalComplaint(com);
		pc.recordDead(problem, true, ALPHA_BASE_1);

		// Load the manifest
		// Add resources to Settlement
		loadVehicle(vehicle, manifest);

		// Load the manifest
		LoadingController controller = vehicle.setUnloading(manifest);
		assertTrue(vehicle.haveStatusType(StatusType.UNLOADING), "Vehicle has of UNLOADING");

		executeController(controller, 200);

		assertEquals(100, controller.getProgress(), "Controller progress");
		assertFalse(vehicle.haveStatusType(StatusType.UNLOADING), "Vehicle cleared of UNLOADING");
		assertFalse(vehicle.getCrew().contains(dead), "Dead person removed from vehicle crew");
	}


	/*
	 * Executes a loading for a manifest and a batch of tests.
	 */
	private LoadingController testLoading(int maxCycles, SuppliesManifest manifest) {

		// Add resources to Settlement
		loadSettlement(settlement, manifest);

		var vechEO = vehicle.getEquipmentInventory();

		// Make sure Vehicle has capacity
		setTargetCapacity(vechEO, manifest);

		// Load the manifest
		var controller = loadIt(maxCycles, manifest);
		checkTargetInventory(vechEO, manifest);

		// Reload the same manifest which should complete immediately
		reload(manifest);

		return controller;
	}

	private void checkTargetInventory(EquipmentOwner v, SuppliesManifest manifest) {
		checkStoredEquipment(v, manifest);
		checkedStoredResources(v, manifest);
	}

	private void setTargetCapacity(EquipmentOwner v, SuppliesManifest manifest) {
		setResourcesCapacity(v, manifest.getAmounts(true));
		setResourcesCapacity(v, manifest.getAmounts(false));
	}

	/**
	 * Test loading optional resources where one is missiing
	 * @param maxCycles
	 * @param manifest
	 * @param missingId Missing resource that should not be loaded
	 */
	private void testLoadOptionalResources(int maxCycles,
			SuppliesManifest manifest, int missingId) {

		loadSettlement(settlement, manifest);

		var vehEO = vehicle.getEquipmentInventory();
		setTargetCapacity(vehEO, manifest);

		// Add an extra resource that will not be present
		var extraOptionalResources = new SuppliesManifest(manifest);
		extraOptionalResources.addAmount(missingId, 10D, false);

		loadIt(maxCycles, manifest);

		checkTargetInventory(vehEO, manifest);

		double optionalLoaded;
		if (ResourceType.getType(missingId) == ResourceType.AMOUNT_RESOURCE) {
			optionalLoaded = vehEO.getSpecificAmountResourceStored(missingId);
		}
		else {
			optionalLoaded = vehEO.getItemResourceStored(missingId);
		}

		assertEquals(0D, optionalLoaded, "Optional resource loaded");
	}


	/**
	 * Run a reload controller to load this manifest. This expects teh manifest
	 * to be already satisified by the Vehicle
	 * @param manifest
	 * @return
	 */
	private LoadingController reload(SuppliesManifest manifest) {

		LoadingController controller = vehicle.setLoading(manifest);

		// Vehicle should already be loaded
		assertTrue(controller.isSucessfullyCompleted(), "Vehicle already loaded");
		assertTrue(controller.execute(person, 1), "Reload completes on first attempt");

		return controller;
	}

	private LoadingController loadIt(int maxCycles, SuppliesManifest manifest) {

		LoadingController controller = vehicle.setLoading(manifest);
		assertTrue(vehicle.haveStatusType(StatusType.LOADING), "Vehicle has of LOADING");

		executeController(controller, maxCycles);
		return controller;
	}

	private LoadingController executeController(LoadingController controller, int maxCycles) {
		assertEquals(vehicle, controller.getVehicle(), "Vehicle of the controller");

		int loadingCount = 0;
		boolean loaded = false;
		while (!loaded && (loadingCount < maxCycles)) {
			loaded  = controller.execute(person, 1);
			loadingCount++;
		}
		assertTrue((loadingCount > 0), "Multiple loadings");
		assertTrue(loaded, "Load operation stopped on load complete");
		assertNull(controller.getFailure(), "Loading controller no failure");
		assertTrue(controller.isSucessfullyCompleted(), "Loading controller completed successfully");
		assertFalse(vehicle.haveStatusType(StatusType.LOADING), "Vehicle clear of LOADING");

		return controller;
	}

	private void checkLoadedItems(List<LoadItem> loadedItems, SuppliesManifest manifest) {
		// Check the loaded items in the controller
		var totalItems = manifest.getAmounts(true).size() + manifest.getAmounts(false).size() +
				manifest.getEquipment(true).size() + manifest.getEquipment(false).size() +
				manifest.getItems(true).size() + manifest.getItems(false).size();
		assertEquals(totalItems, loadedItems.size(), "Total loaded items match expected");

		checkLoaded(manifest.getAmounts(true), true, loadedItems);
		checkLoaded(manifest.getAmounts(false), false, loadedItems);
		checkLoaded(manifest.getEquipment(true), true, loadedItems);
		checkLoaded(manifest.getEquipment(false), false, loadedItems);
		checkLoaded(manifest.getItems(true), true, loadedItems);
		checkLoaded(manifest.getItems(false), false, loadedItems);
	}

	private void checkLoaded(Map<Integer,? extends Number> items, boolean mandatory, List<LoadItem> loadedItems) {
		for(var entry : items.entrySet()) {
			int resourceId = entry.getKey();
			double requiredAmount = entry.getValue().doubleValue();
			var loaded = loadedItems.stream()
					.filter(li -> li.getResourceID() == resourceId)
					.findFirst().orElse(null);

			assertEquals(requiredAmount, loaded.getLoaded(), LoadingController.SMALLEST_RESOURCE_LOAD, "Loaded amount for resource " + resourceId);
			assertEquals(requiredAmount, loaded.getRequired(), "Requiredamount for resource " + resourceId);
			assertFalse(loaded.isFailed(), "Load item not failed for resource " + resourceId);
			assertEquals(mandatory, loaded.isMandatory(), "Mandatory for resource " + resourceId);
		}
	}

	/**
	 * Check if a vehicle has the required Equipment
	 * @param source
	 * @param equipmentManifest
	 */
	private void checkStoredEquipment(EquipmentOwner source, SuppliesManifest manifest) {
		var eqm = new HashMap<>(manifest.getEquipment(true));
		eqm.putAll(manifest.getEquipment(false));

		for(Entry<Integer, Integer> item : eqm.entrySet()) {
			EquipmentType eType = EquipmentType.convertID2Type(item.getKey());
			long stored = source.getEquipmentSet().stream()
					.filter(e -> (e.getEquipmentType() == eType))
					.count();
			assertEquals(item.getValue().intValue(), stored, "Equipment in vehicle " + eType.name());
		}
	}


	/**
	 * Check if the Vehicle has the Resources defined by a manifest
	 * @param source
	 * @param manifest
	 */
	private void checkedStoredResources(EquipmentOwner source, SuppliesManifest manifest) {

		var requiredResourcesMap = new HashMap<>(manifest.getAmounts(true));
		requiredResourcesMap.putAll(manifest.getAmounts(false));
		for (Entry<Integer, Double> resource : requiredResourcesMap.entrySet()) {
			int key = resource.getKey();
			if (ResourceType.getType(key) == ResourceType.AMOUNT_RESOURCE) {
				String resourceName = ResourceUtil.findAmountResourceName(key);

				double stored = source.getSpecificAmountResourceStored(key);
				double expected = resource.getValue().doubleValue();
				assertLessThan("Vehicle amount resource stored " + resourceName, expected, stored);
			}
			else {
				int stored = source.getItemResourceStored(key);
				int expected = resource.getValue().intValue();
				String itemName = ItemResourceUtil.findItemResourceName(key);
				assertEquals(expected, stored, "Vehicle item resource stored " + itemName);
			}
		}
	}

	private static void assertLessThan(String message, double expected, double stored) {
		boolean test = expected <= stored;
		if (!test) {
			assertTrue(test, message + ":" + expected + " <= " + stored);
		}
	}

	/**
	 * Set the capacity of the Vehicle to support the manifest
	 * @param target
	 * @param requiredResourcesMap
	 */
	public static void setResourcesCapacity(EquipmentOwner target, Map<Integer, Double> requiredResourcesMap) {
		
		// Not nice, EquipmentOwner needs to support capacity changes
		if (target instanceof EquipmentInventory inv) {
			var adjustedResourcesMap = requiredResourcesMap.entrySet().stream()
				.collect(Collectors.toMap(
					Entry::getKey,
					e -> e.getValue().doubleValue() * 1.01D
				));

			inv.setResourceCapacityMap(adjustedResourcesMap, false);
		}
		else {
			assertTrue(false, "EquipmentOwner is not an EquipmentInventory");
		}

	}

	/**
	 * Load up a Settlements Amount Resources from a manifest
	 * @param target
	 * @param requiredResourcesMap
	 */
	public static void loadSettlement(Settlement target, SuppliesManifest requiredResourcesMap) {
		var settlementEO = target.getEquipmentInventory();
		loadAmounts(settlementEO, requiredResourcesMap.getAmounts(true));
		loadAmounts(settlementEO, requiredResourcesMap.getAmounts(false));
		loadEquipment(target, requiredResourcesMap.getEquipment(true));
		loadEquipment(target, requiredResourcesMap.getEquipment(false));
		loadItems(settlementEO, requiredResourcesMap.getItems(true));
		loadItems(settlementEO, requiredResourcesMap.getItems(false));
	}

	/**
	 * Load up a Vehicle's Amount Resources from a manifest
	 * @param target Inventory to load the resources into
	 * @param s 
	 * @param requiredResourcesMap Supplies manifest containing the resources to load into the vehicle
	 */
	public static void loadVehicle(Vehicle target, SuppliesManifest requiredResourcesMap) {
		var vehicleEO = target.getEquipmentInventory();
		loadAmounts(vehicleEO, requiredResourcesMap.getAmounts(true));
		loadAmounts(vehicleEO, requiredResourcesMap.getAmounts(false));
		loadEquipmentInVehicle(target, requiredResourcesMap.getEquipment(true));
		loadEquipmentInVehicle(target, requiredResourcesMap.getEquipment(false));
		loadItems(vehicleEO, requiredResourcesMap.getItems(true));
		loadItems(vehicleEO, requiredResourcesMap.getItems(false));
	}

}