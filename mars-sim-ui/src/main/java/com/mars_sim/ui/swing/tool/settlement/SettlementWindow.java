/*
 * Mars Simulation Project
 * SettlementWindow.java
 * @date 2025-08-07
 * @author Lars Naesbye Christensen
 */
package com.mars_sim.ui.swing.tool.settlement;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseEvent;
import java.util.Properties;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JLayer;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.plaf.LayerUI;

import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.map.location.SettlementPOI;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.time.ClockPulse;
import com.mars_sim.core.tool.Msg;
import com.mars_sim.ui.swing.ConfigurableWindow;
import com.mars_sim.ui.swing.ContentPanel;
import com.mars_sim.ui.swing.StyleManager;
import com.mars_sim.ui.swing.UIContext;
import com.mars_sim.ui.swing.tool.JStatusBar;
import com.mars_sim.ui.swing.tool.SpotlightLayerUI;

/**
 * The SettlementWindow is a tool window that displays the Settlement Map Tool.
 */
@SuppressWarnings("serial")
public class SettlementWindow extends ContentPanel
		implements ConfigurableWindow, SettlementMapListener {

	private static final int HORIZONTAL = 800;
	private static final int VERTICAL = 800;
	private static final int HEIGHT_STATUS_BAR = 18;
	
	public static final String NAME = "settlement_map";
	public static final String ICON = "settlement_map";
    public static final String TITLE = Msg.getString("SettlementWindow.title");

	private static final String WHITESPACES_2 = " ";
	private static final String SETTLEMENT_MAP = " Map: ";

	private JLabel mapXYLabel;
	private JLabel hotspotLabel;
	private JLabel selectedLabel;

	/** Map panel. */
	private final SettlementMapPanel mapPanel;
	private final UIContext context;

	/**
	 * Constructor.
	 *
	 * @param context the UI context.
	 */
	public SettlementWindow(UIContext context, Properties uiProps) {
		// Use ToolWindow constructor
		super(NAME, TITLE, Placement.CENTER);

		this.context = context;
		setBackground(Color.BLACK);
		
		JPanel mainPanel = new JPanel(new BorderLayout());
		add(mainPanel, BorderLayout.CENTER);

		var statusBar = createStatusBar();
        mainPanel.add(statusBar, BorderLayout.SOUTH);

        // Create subPanel for housing the settlement map
		var subPanel = new JPanel(new BorderLayout());
		mainPanel.add(subPanel, BorderLayout.CENTER);
		subPanel.setBackground(Color.BLACK);

		mapPanel = new SettlementMapPanel(context, this, uiProps);

		// Use SpotlightLayerUI
		LayerUI<JPanel> layerUI = new SpotlightLayerUI(mapPanel);
		JLayer<JPanel> jlayer = new JLayer<>(mapPanel, layerUI);
		subPanel.add(jlayer, BorderLayout.CENTER);

		setSize(new Dimension(HORIZONTAL, VERTICAL));
		setPreferredSize(new Dimension(HORIZONTAL, VERTICAL));
		setMinimumSize(new Dimension(HORIZONTAL / 2, VERTICAL / 2));
	}

	private JStatusBar createStatusBar() {
		Font font = StyleManager.getSmallFont();
		// Creates the status bar for showing the x/y coordinates and population
		JStatusBar statusBar = new JStatusBar(3, 3, HEIGHT_STATUS_BAR);
        statusBar.setBorder(BorderFactory.createEmptyBorder(1, 0, 0, 0));

	    hotspotLabel = new JLabel();
	    hotspotLabel.setVerticalAlignment(SwingConstants.CENTER);
	    hotspotLabel.setHorizontalAlignment(SwingConstants.RIGHT);
	    hotspotLabel.setFont(font);
	    statusBar.addRightComponent(hotspotLabel, false);
		
	    mapXYLabel = new JLabel();
	    mapXYLabel.setVerticalAlignment(SwingConstants.CENTER);
	    mapXYLabel.setHorizontalAlignment(SwingConstants.LEFT);
	    mapXYLabel.setFont(font);
	    
	    JPanel centerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 4));
	    centerPanel.setAlignmentY(CENTER_ALIGNMENT);
	    centerPanel.setAlignmentX(CENTER_ALIGNMENT);
	    
	    centerPanel.add(mapXYLabel);
	    
	    statusBar.addCenterComponent(centerPanel, false);

		selectedLabel = new JLabel();
		selectedLabel.setVerticalAlignment(SwingConstants.CENTER);
		selectedLabel.setHorizontalAlignment(SwingConstants.LEFT);
		selectedLabel.setFont(font);
		statusBar.addLeftComponent(selectedLabel, false);

	    return statusBar;
	}

	/**
	 * Sets the label of the settlement map coordinates.
	 *
	 * @param point
	 */
	@Override
	public void setMapXYCoord(LocalPosition point) {
		mapXYLabel.setText(SETTLEMENT_MAP + point.getShortFormat());
	}

	/**
	 * Show how many hotspots are currently active.
	 * @param hotspots
	 */
	@Override
	public void setHotspot(int hotspotCount) {
        hotspotLabel.setText("Hotspots: " + hotspotCount + WHITESPACES_2);
	}

	/**
	 * Updates the label to show the currently selected entity.
	 * @param selectedEntity The entity that has been selected, or null if none.
	 */
	@Override
	public void selectedEntity(SettlementPOI selectedEntity) {
		if (selectedEntity != null) {
			selectedLabel.setText("Selected: " + selectedEntity.getName());
		}
		else {
			selectedLabel.setText("Selected: None");
		}
	}

	/**
	 * A hotspot has been actioned so display a context menu for it.
	 * @param evt Mouse event that triggered the action.
	 * @param selected The selected hotspot.
	 */
	@Override
	public void actionHotspot(MouseEvent evt, MapHotspot<?> selected) {
		var menu = new PopUpUnitMenu(selected, context);
		menu.show(evt.getComponent(), evt.getX(), evt.getY());
	}

	/**
	 * Updates this tool based on a change of time.
	 * 
	 * @param pulse Clock pulse
	 */
	@Override
	public void clockUpdate(ClockPulse pulse) {
		mapPanel.update(pulse);
	}

	/**
	 * Displays an Entity in the appropriate Settlement map. The map will be switched to 
	 * the appropriate Settlement and focused on the Entity. The Entity labels will be enabled.
	 * 
	 * @param e Entity to display
	 */
    public void displayEntity(SettlementPOI e) {
		mapPanel.displayEntity(e);
    }

	/**
	 * Gets the current user configured properties.
	 */
	@Override
	public Properties getUIProps() {
		return mapPanel.getUIProps();
	}

	/**
	 * Chooses the settlement.
	 * 
	 * @param settlement
	 */
	public void chooseSettlement(Settlement settlement) {
		mapPanel.setSettlement(settlement);
	}

	@Override
	public void destroy() {
		
		mapPanel.release();
		super.destroy();
	}
}
