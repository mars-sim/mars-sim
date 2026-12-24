/*
 * Mars Simulation Project
 * StartingSettlementPanel.java
 * @date 2023-04-16
 * @author Scott Davis
 */

package com.mars_sim.ui.swing.tool.missionwizard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.mars_sim.core.Simulation;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.equipment.ResourceHolder;
import com.mars_sim.core.mission.mining.MiningMeta;
import com.mars_sim.core.mission.predefined.CollectIceMeta;
import com.mars_sim.core.mission.predefined.CollectRegolithMeta;
import com.mars_sim.core.mission.predefined.ExplorationMeta;
import com.mars_sim.core.resource.ItemResourceUtil;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.tool.Msg;
import com.mars_sim.core.vehicle.VehicleType;
import com.mars_sim.ui.swing.components.ColumnSpec;
import com.mars_sim.ui.swing.utils.wizard.AbstractWizardItemModel;
import com.mars_sim.ui.swing.utils.wizard.WizardItemStep;
import com.mars_sim.ui.swing.utils.wizard.WizardPane;

/**
 * A wizard panel for selecting the mission's starting settlement.
 */
@SuppressWarnings("serial")
class StartingSettlementPanel extends WizardItemStep<MissionDataBean, Settlement> {

	public static final String ID = "Starting_Settlement";

	/**
	 * Constructor.
	 * @param wizard the create mission wizard.
	 */
	StartingSettlementPanel(WizardPane<MissionDataBean> parent, MissionDataBean state) {
		super(ID, parent, createModel(state));
	}

	/**
	 * Clear information on the wizard panel.
	 */
	@Override
	public void clearState(MissionDataBean state) {
		state.setStartingSettlement(null);
		super.clearState(state);
	}

	@Override
	protected void updateState(MissionDataBean state, List<Settlement> sel) {
		state.setStartingSettlement(sel.get(0));
	}

	// Base column for all settlement models.
	private static final ColumnSpec NAME = new ColumnSpec(0, Msg.getString("entity.name"), String.class, ColumnSpec.STYLE_DEFAULT);
	private static final ColumnSpec POP = new ColumnSpec(1, Msg.getString("settlement.population"), Integer.class, ColumnSpec.STYLE_DEFAULT);
	private static final ColumnSpec ROVERS = new ColumnSpec(2, Msg.getString("rover.plural"), Integer.class, ColumnSpec.STYLE_DEFAULT);
	private static final ColumnSpec OXYGEN = new ColumnSpec(3, "Oxygen", Double.class, ColumnSpec.STYLE_DIGIT1);
	private static final ColumnSpec WATER = new ColumnSpec(4, "Water", Double.class, ColumnSpec.STYLE_DIGIT1);		
	private static final ColumnSpec FOOD = new ColumnSpec(5, "Food", Double.class, ColumnSpec.STYLE_DIGIT1);
	private static final ColumnSpec METHANE = new ColumnSpec(6, "Methane", Double.class, ColumnSpec.STYLE_DIGIT1);
	private static final ColumnSpec METHANOL = new ColumnSpec(7, "Methanol", Double.class, ColumnSpec.STYLE_DIGIT1);
	private static final ColumnSpec HYDROGEN = new ColumnSpec(8, "Hydrogen", Double.class, ColumnSpec.STYLE_DIGIT1);
	private static final ColumnSpec EVA_SUITS = new ColumnSpec(9, "EVA Suits", Integer.class, ColumnSpec.STYLE_DEFAULT);
	private static final List<ColumnSpec> BASE_COLS = List.of(NAME, POP, ROVERS, OXYGEN, WATER, FOOD, METHANE, METHANOL, HYDROGEN, EVA_SUITS);

	private static final int CONTAINER_COL = 20;
	private static final int BACKHOE_COL = 21;
	private static final int CONSTRUCTION_COL = 22;
	private static final int LUV_COL = 23;
	private static final ColumnSpec LUV = new ColumnSpec(LUV_COL, Msg.getString("lightutilityvehicle.plural"), Integer.class, ColumnSpec.STYLE_DEFAULT);
	

	private static SettlementTableModel createModel(MissionDataBean state) {
		List<ColumnSpec> cols;
		EquipmentType eType = null;
		int eMin = 0;
		switch(state.getMissionType()) {
			case EXPLORATION -> {
				cols =  new ArrayList<>(BASE_COLS);
				cols.add(new ColumnSpec(CONTAINER_COL, "Specimen Boxes", Integer.class, ColumnSpec.STYLE_DEFAULT));
				eType = EquipmentType.SPECIMEN_BOX;
				eMin = ExplorationMeta.REQUIRED_SPECIMEN_CONTAINERS;
			}
			case COLLECT_ICE -> {
				cols = new ArrayList<>(BASE_COLS);
				cols.add(new ColumnSpec(CONTAINER_COL, "Barrels", Integer.class, ColumnSpec.STYLE_DEFAULT));
				eType = EquipmentType.BARREL;
				eMin = CollectIceMeta.ICE_BARRELS;
			}
			case COLLECT_REGOLITH -> {
				cols = new ArrayList<>(BASE_COLS);
				cols.add(new ColumnSpec(CONTAINER_COL, "Bags", Integer.class, ColumnSpec.STYLE_DEFAULT));
				eType = EquipmentType.BAG;
				eMin = CollectRegolithMeta.REQUIRED_LARGE_BAGS;
			}
			case MINING -> {
				cols = new ArrayList<>(BASE_COLS);
				cols.add(new ColumnSpec(CONTAINER_COL, "Bags", Integer.class, ColumnSpec.STYLE_DEFAULT));
				cols.add(LUV);
				cols.add(new ColumnSpec(BACKHOE_COL, "Backhoes", Integer.class, ColumnSpec.STYLE_DEFAULT	));
				eType = MiningMeta.CONTAINER_TYPE; 
				eMin = MiningMeta.NUMBER_OF_CONTAINERS;
			}
			case CONSTRUCTION -> {
				// Add columns.
				cols = new ArrayList<>();
				cols.add(NAME);
				cols.add(POP);
				cols.add(new ColumnSpec(CONSTRUCTION_COL, Msg.getString("constructionsite.plural"), Integer.class, ColumnSpec.STYLE_DEFAULT));
				cols.add(LUV);
				cols.add(EVA_SUITS);
			}
			default -> cols = BASE_COLS;
		}
		return new SettlementTableModel(cols, eType, eMin);
	}

	/**
	 * A table model for settlements.
	 */
	private static class SettlementTableModel extends AbstractWizardItemModel<Settlement> {

		private static final String NONE_AVAILABLE = "None available";
		/** default serial id. */
		private static final long serialVersionUID = 1L;
		private final EquipmentType containerType;
		private final int containerMin;

		/**
		 * Constructor.
		 */
		private SettlementTableModel(List<ColumnSpec> columns, EquipmentType containerType, int containerMin) {
			super(columns);
			this.containerType = containerType;
			this.containerMin = containerMin;

			// Add all settlements to table sorted by name.
			var settlements = Simulation.instance().getUnitManager().getSettlements().stream()
				.sorted(Comparator.comparing(Settlement::getName)).toList();
			setItems(settlements);
		}

		/**
		 * Returns the value for the cell at columnIndex and rowIndex.
		 * @param item the item whose value is to be queried
		 * @param column the column whose value is to be queried
		 * @return the value Object at the specified cell
		 */
		@Override
		protected Object getItemValue(Settlement settlement, int column) {
			var eo = settlement.getEquipmentInventory();
			var spec = getColumnSpec(column);
			return switch(spec.id()) {
				case 0 -> settlement.getName();
				case 1 -> settlement.getIndoorPeopleCount();
				case 2 -> settlement.findNumParkedRovers();
				case 3 -> eo.getSpecificAmountResourceStored(ResourceUtil.OXYGEN_ID);
				case 4 -> eo.getSpecificAmountResourceStored(ResourceUtil.WATER_ID);
				case 5 -> eo.getSpecificAmountResourceStored(ResourceUtil.FOOD_ID);
				case 6 -> eo.getSpecificAmountResourceStored(ResourceUtil.METHANE_ID);
				case 7 -> eo.getSpecificAmountResourceStored(ResourceUtil.METHANOL_ID);
				case 8 -> eo.getSpecificAmountResourceStored(ResourceUtil.HYDROGEN_ID);
				case 9 -> eo.getSuitSet().size();
				case CONTAINER_COL -> eo.findNumContainersOfType(containerType);
				case LUV_COL ->settlement.findNumVehiclesOfType(VehicleType.LUV);
				case BACKHOE_COL -> eo.getItemResourceStored(ItemResourceUtil.BACKHOE_ID);
				case CONSTRUCTION_COL ->settlement.getConstructionManager().getConstructionSites().size();
				default -> null;
			};
		}

		/**
		 * Check for failure cells.
		 */
		@Override
		public String isFailureCell(Settlement settlement, int column) {
			var eo = settlement.getEquipmentInventory();
			var spec = getColumnSpec(column);
			return switch(spec.id()) {
				case 1 -> settlement.getIndoorPeopleCount() == 0 ? "No indoor people" : null;
				case 2 -> settlement.findNumParkedRovers() == 0 ? "No parked rovers" : null;
				case 3 -> checkResources(eo, ResourceUtil.OXYGEN_ID, 100D);
				case 4 -> checkResources(eo, ResourceUtil.WATER_ID, 100D);
				case 5 -> checkResources(eo, ResourceUtil.FOOD_ID, 100D);
				case 6 -> checkResources(eo, ResourceUtil.METHANE_ID, 100D);
				case 7 -> checkResources(eo, ResourceUtil.METHANOL_ID, 100D);
				case 8 -> checkResources(eo, ResourceUtil.HYDROGEN_ID, 100D);
				case 9 -> eo.getSuitSet().isEmpty() ? NONE_AVAILABLE: null;
				case CONTAINER_COL -> eo.findNumContainersOfType(containerType) < containerMin
										? "Insufficient containers : " + containerMin : null;
				case LUV_COL -> settlement.findNumVehiclesOfType(VehicleType.LUV) == 0 ? NONE_AVAILABLE : null;
				case BACKHOE_COL -> eo.hasItemResource(ItemResourceUtil.BACKHOE_ID) ? null : NONE_AVAILABLE;
				case CONSTRUCTION_COL -> settlement.getConstructionManager().getConstructionSites().isEmpty() ? NONE_AVAILABLE : null;
				default -> null;
			};
		}

		private static final String checkResources(ResourceHolder rh, int resId, double min) {
			return rh.getSpecificAmountResourceStored(resId) < min ? "Less than minimum: " + min : null;
		}
	}
}
