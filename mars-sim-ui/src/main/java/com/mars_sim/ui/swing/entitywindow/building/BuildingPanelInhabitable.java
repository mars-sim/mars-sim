/*
 * Mars Simulation Project
 * BuildingPanelInhabitable.java
 * @date 2022-07-10
 * @author Scott Davis
 */
package com.mars_sim.ui.swing.entitywindow.building;

import javax.swing.JPanel;
import javax.swing.table.TableModel;

import com.mars_sim.core.building.Building;
import com.mars_sim.core.building.function.LifeSupport;
import com.mars_sim.core.time.ClockPulse;
import com.mars_sim.core.tool.Msg;
import com.mars_sim.ui.swing.ImageLoader;
import com.mars_sim.ui.swing.TemporalComponent;
import com.mars_sim.ui.swing.UIContext;
import com.mars_sim.ui.swing.components.AttributePanel;
import com.mars_sim.ui.swing.components.JIntegerLabel;
import com.mars_sim.ui.swing.entitywindow.EntityTableTabPanel;
import com.mars_sim.ui.swing.utils.model.BasePersonModel;

/**
 * This class is a building function panel representing 
 * the inhabitants of a building.
 */
@SuppressWarnings("serial")
public class BuildingPanelInhabitable extends EntityTableTabPanel<Building> implements TemporalComponent {

	private static final String PEOPLE_ICON = "people";
	
	/** The inhabitable building. */
	private final LifeSupport inhabitable;
	private JIntegerLabel numberLabel;
	private InhabitantModel inhabitants;

	/**
	 * Constructor.
	 * 
	 * @param inhabitable The inhabitable building this panel is for.
	 * @param context The UI context.
	 */
	public BuildingPanelInhabitable(LifeSupport inhabitable, UIContext context) {

		// Use BuildingFunctionPanel constructor
		super(
			Msg.getString("BuildingPanelInhabitable.title"), 
			ImageLoader.getIconByName(PEOPLE_ICON), null,
			context, inhabitable.getBuilding() 
		);

		// Initialize data members.
		this.inhabitable = inhabitable;
	}
	
	/**
	 * Builds the UI.
	 */
	@Override
	protected JPanel createInfoPanel() {
		// Create label panel
		AttributePanel labelPanel = new AttributePanel();

		// Create number label
		numberLabel = new JIntegerLabel(inhabitable.getOccupantNumber());
		labelPanel.addLabelledItem(Msg.getString("BuildingPanelInhabitable.number"),
								   numberLabel, null); //$NON-NLS-1$

		// Create capacity label
		labelPanel.addTextField(Msg.getString("BuildingPanelInhabitable.capacity"),
					 Integer.toString(inhabitable.getOccupantCapacity()), null);
		return labelPanel;
	}

	@Override
	public void clockUpdate(ClockPulse pulse) {
		// Update population list and number label
		numberLabel.setValue(inhabitants.update());
	}

	@Override
	protected TableModel createModel() {
		if (inhabitants == null) {
			inhabitants = new InhabitantModel();
		}
		return inhabitants;
	}

	/**
	 * Models the persons in the building.
	 */
	private class InhabitantModel extends BasePersonModel {

		InhabitantModel	() {
			super(NAME, TASK);
		}

		public int update() {
			var occ = inhabitable.getOccupants();
			setEntities(occ);	
			return occ.size();
		}
	}
}
