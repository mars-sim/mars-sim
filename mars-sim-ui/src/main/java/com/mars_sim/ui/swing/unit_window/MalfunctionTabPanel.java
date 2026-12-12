/*
 * Mars Simulation Project
 * MalfunctionTabPanel.java
 * @date 2022-08-02
 * @author Scott Davis
 */
package com.mars_sim.ui.swing.unit_window;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.table.TableModel;

import com.mars_sim.core.Entity;
import com.mars_sim.core.building.Building;
import com.mars_sim.core.malfunction.Malfunction;
import com.mars_sim.core.malfunction.MalfunctionManager;
import com.mars_sim.core.malfunction.MalfunctionRepairWork;
import com.mars_sim.core.malfunction.Malfunctionable;
import com.mars_sim.core.resource.MaintenanceScope;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.time.ClockPulse;
import com.mars_sim.core.tool.Msg;
import com.mars_sim.ui.swing.ImageLoader;
import com.mars_sim.ui.swing.TemporalComponent;
import com.mars_sim.ui.swing.UIContext;
import com.mars_sim.ui.swing.components.AbstractEnhancedTableModel;
import com.mars_sim.ui.swing.components.ColumnSpec;
import com.mars_sim.ui.swing.entitywindow.EntityTableTabPanel;
import com.mars_sim.ui.swing.utils.EntityModel;
import com.mars_sim.ui.swing.utils.SwingHelper;


/**
 * The MalfunctionTabPanel class is a building function panel
 * representing the malfunctions of a settlement building.
 */
@SuppressWarnings("serial")
public class MalfunctionTabPanel extends EntityTableTabPanel<Malfunctionable> implements TemporalComponent {

	private static final String WARN_ICON = "warn";

	private static final String COMMA = ", ";
	private static final String BR = "<br>";
	private static final String HTML_START = "<html>";
	private static final String REPAIR_TIME = " Repair Time: ";
	private static final String SLASH = " / ";
	private static final String MILLISOLS = " millisols";
	private static final String HTML_END = "</html>";
	private static final String REPAIR_PARTS_NEEDED = "Parts Needed:";


	 /**
     * Private table model to manage the Resource Processes. It can act in 2 modes
     * - Single building mode
     * - Multiple building mode
     */
	private static class MalfunctionTableModel extends AbstractEnhancedTableModel
			implements EntityModel {
		private static final int NAME = 0;
		private static final int SOURCE = 1;
		private static final int EVA_WORK = 2;
		private static final int INSIDE_WORK = 3;
		private static final int COMPLETED = 4;

		private static final ColumnSpec NAME_SPEC = new ColumnSpec(NAME, "Name", String.class);
		private static final ColumnSpec SOURCE_SPEC = new ColumnSpec(SOURCE, "Source", String.class);
		private static final ColumnSpec EVA_WORK_SPEC = new ColumnSpec(EVA_WORK, "EVA", String.class);
		private static final ColumnSpec INSIDE_WORK_SPEC = new ColumnSpec(INSIDE_WORK, "Inside", String.class);
		private static final ColumnSpec COMPLETED_SPEC = new ColumnSpec(COMPLETED, "Fix", Integer.class, ColumnSpec.STYLE_PERCENTAGE);

		private static final ColumnSpec[] ALL_SPECS = { NAME_SPEC, SOURCE_SPEC, EVA_WORK_SPEC, INSIDE_WORK_SPEC, COMPLETED_SPEC };
		private static final ColumnSpec[] SPECS_NO_SOURCE = { NAME_SPEC, EVA_WORK_SPEC, INSIDE_WORK_SPEC, COMPLETED_SPEC };

        private final List<Malfunction> malfunctions;

		public MalfunctionTableModel(List<Malfunction> source, boolean showSource) {
			super(showSource ? ALL_SPECS : SPECS_NO_SOURCE);
			malfunctions = new ArrayList<>(source);
		}

        @Override
		public int getRowCount() {
			return malfunctions.size();
		}

        @Override
		public Object getValueAt(int row, int column) {
            Malfunction p = malfunctions.get(row);
			if (p == null) {
				// Malfunction has been removed from the building, but not yet from the table.
				return null;
			}
            int realColumn = getColumnSpec(column).id();
            switch(realColumn) {
                case NAME: return p.getName();
                case COMPLETED: return (int)p.getPercentageFixed();
                case SOURCE: return p.getSource().getName();
				case EVA_WORK: return createRepairers(p, MalfunctionRepairWork.EVA);
				case INSIDE_WORK: return createRepairers(p, MalfunctionRepairWork.INSIDE);
                default:
                    throw new IllegalArgumentException("Column unknown " + column);
            }
		}

		@Override 
		public String getToolTipAt(int row, int column) {
			Malfunction p = malfunctions.get(row);
			if (p == null) {
				return null;
			}
			int dataColumn = getColumnSpec(column).id();
			switch(dataColumn) {
				case SOURCE, NAME: return generateToolTip(p);
				case EVA_WORK: return "Number of repairers active on EVA";
				case INSIDE_WORK: return "Number of repairers active inside";
				case COMPLETED: return "Percentage being repaired";
				default: return "";
			}
		}
	
		/**
		 * Creates multi-line tool tip text.
		 */
		private static String generateToolTip(Malfunction malfunction) {
			StringBuilder result = new StringBuilder(HTML_START);
			result.append(malfunction.getName()).append(BR);
			for (MalfunctionRepairWork workType : MalfunctionRepairWork.values()) {
				if (malfunction.getWorkTime(workType) > 0) {
					result.append(workType.getName()).append(REPAIR_TIME)
						.append((int) malfunction.getCompletedWorkTime(workType))
						.append(SLASH)
						.append((int) malfunction.getWorkTime(workType))
						.append(MILLISOLS)
						.append(BR);
				}
			}

			result.append(getPartsString(REPAIR_PARTS_NEEDED, malfunction.getRepairParts(), false));
			result.append(HTML_END);

			return result.toString();
		}

        private static String createRepairers(Malfunction p, MalfunctionRepairWork e) {
			int needed = p.getDesiredRepairers(e);
			if (needed > 0) {
				StringBuilder b = new StringBuilder();
				b.append(needed - p.numRepairerSlotsEmpty(e)).append("/").append(needed);
				return b.toString();
			}
			return "None";
		}

        @Override
        public Entity getAssociatedEntity(int row) {
            return malfunctions.get(row).getSource();
        }

		public void update(List<Malfunction> newMalfunctions) {

			boolean changed = false;
			if (newMalfunctions.isEmpty() && !malfunctions.isEmpty()) {
				// No new malfunction but old in table
				malfunctions.clear();
				changed = true;
			}
			else if (malfunctions.isEmpty() && !newMalfunctions.isEmpty()) {
				// New malfunction but none in model
				malfunctions.addAll(newMalfunctions);
				changed = true;
			}
			else {
				// Malfunctions on both sides; need to do a Union
				List<Malfunction> rowsToDelete = new ArrayList<>(malfunctions);
				rowsToDelete.removeAll(newMalfunctions);

				List<Malfunction> rowsToAdd = new ArrayList<>(newMalfunctions);
				rowsToAdd.removeAll(malfunctions);

				if (!rowsToDelete.isEmpty() || !rowsToAdd.isEmpty()) {
					changed = true;
					malfunctions.removeAll(rowsToDelete);
					malfunctions.addAll(rowsToAdd);
				}
			}

			if (changed) {
				SwingHelper.runInEDT(() -> fireTableDataChanged());
			}
		}
	}
	
	/** Is UI constructed. */	
	private final MalfunctionTableModel model;
	private final Settlement settlement;

	/**
	 * Builds the panel that shows Malfunctions of a entity that can break.
	 * 
	 * @param malfunctionable the malfunctionable the panel is for.
	 * @param content         The main desktop.
	 */
	public MalfunctionTabPanel(Malfunctionable malfunctionable, UIContext content) {
		super(
			Msg.getString("MalfunctionTabPanel.title"), 
			ImageLoader.getIconByName(WARN_ICON), 
			null, 
			content, malfunctionable
		);
		this.settlement = null;
		this.model = new MalfunctionTableModel(malfunctionable.getMalfunctionManager().getMalfunctions(), false);
	}
	
	/**
	 * Shows a panel for a Settlement that controls number entity that can fail. Create an aggregated report.
	 * 
	 * @param settlement Being displayed
	 * @param content Owner
	 */
	public MalfunctionTabPanel(Settlement settlement, UIContext content) {
		super(
			Msg.getString("MalfunctionTabPanel.title"), 
			ImageLoader.getIconByName(WARN_ICON), 
			null, 
			content, null
		);
		this.settlement = settlement;

		List<Malfunction> malfunctions = getSettlementMalfunctions(settlement);
		this.model = new MalfunctionTableModel(malfunctions, true);
	}

	private static List<Malfunction> getSettlementMalfunctions(Settlement s) {
		List<Malfunction> active = new ArrayList<>();
		for (Building b : s.getBuildingManager().getBuildingSet()) {
			active.addAll(b.getMalfunctionManager().getMalfunctions());
		}

		return active;
	}

	/**
	 * Gets the parts string.
	 * 
	 * @return string.
	 */
	public static String getPartsString(String title, Map<MaintenanceScope, Integer> parts, boolean useHTML) {

		// Future: compare what parts are missing

		StringBuilder buf = new StringBuilder(title);
		
		String result = buf.append(useHTML ? BR : "")
			.append(MalfunctionManager.getPartsString(parts)).toString();
		
		if (useHTML)
			return result.replaceAll(COMMA, BR);
		return result;
	}

	@Override
	public void clockUpdate(ClockPulse pulse) {
		List<Malfunction> newMalfunctions;
		var malfunctionable = getEntity();
		if (malfunctionable != null) {
			newMalfunctions = malfunctionable.getMalfunctionManager().getMalfunctions();
		}
		else if (settlement != null) {
			newMalfunctions = getSettlementMalfunctions(settlement);
		}
		else {
			// Shouldn't be here
			throw new IllegalStateException("No source for the malfunctions");
		}
		model.update(newMalfunctions);
	}

	@Override
	protected TableModel createModel() {
		return model;
	}
}
