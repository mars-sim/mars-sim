/*
 * Mars Simulation Project
 * Editor.java
 * @date 2026-12-19
 * @author Barry Evans
 */
package com.mars_sim.ui.swing.settlementeditor;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Properties;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

import com.mars_sim.core.Entity;
import com.mars_sim.core.Simulation;
import com.mars_sim.core.SimulationConfig;
import com.mars_sim.core.building.Building;
import com.mars_sim.core.building.function.FunctionType;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.map.location.SettlementPOI;
import com.mars_sim.core.structure.InitialSettlement;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.structure.SettlementBuilder;
import com.mars_sim.core.structure.SettlementTemplate;
import com.mars_sim.ui.swing.ContentPanel;
import com.mars_sim.ui.swing.StyleManager;
import com.mars_sim.ui.swing.UIContext;
import com.mars_sim.ui.swing.components.AttributePanel;
import com.mars_sim.ui.swing.tool.settlement.BuildingMapLayer;
import com.mars_sim.ui.swing.tool.settlement.MapHotspot;
import com.mars_sim.ui.swing.tool.settlement.SettlementMapListener;
import com.mars_sim.ui.swing.tool.settlement.SettlementMapPanel;
import com.mars_sim.ui.swing.utils.NamedListCellRenderer;
import com.mars_sim.ui.swing.utils.SwingHelper;

/**
 * Settlement editor for managing and editing settlements within the simulation.
 * Provides a user interface for selecting templates, viewing settlement details, and interacting with the settlement map.
 *
 */
public class Editor
    implements SettlementMapListener, UIContext {
	
	/** default logger. */
	private static final Logger logger = Logger.getLogger(Editor.class.getName());

    private final JFrame frame;
    private final Simulation sim;
    private final SimulationConfig config;
    private final SettlementMapPanel map;

    private Settlement renderedSettlement;

    private JLabel cursorPosn;
    private JLabel buildingName;
    private JLabel buildingFacing;
    private JLabel buildingPosn;

    private Editor() {
        frame = new JFrame("Settlement Editor");
                        
        config = SimulationConfig.loadConfig();
        sim = Simulation.createNewSimulation(1, null); 

        // Load a default settlement template
        var template = config.getSettlementTemplateConfiguration().getItem("Alpha Base 2");
        loadTemplate(template);

        map = new SettlementMapPanel(this, this, null);

        // Find the map layer responsible for buildings and make it visible if found
        var buildingLayer = (BuildingMapLayer) map.getMapLayers().stream()
                .filter(BuildingMapLayer.class::isInstance)
                .findFirst()
                .orElse(null);
        if (buildingLayer == null) {
            logger.warning("No Building layer found");
        }

        var content = new JPanel(new BorderLayout());
        content.add(map, BorderLayout.CENTER);

        content.add(createControlPanel(template, buildingLayer), BorderLayout.EAST);
        frame.add(content);
        
        // Configure frame
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(800, 600);
    }

    /**
     * Create a control panel for the settlement editor. This panel includes template selection and settlement details.
     * @param template The currently selected settlement template.
     * @param buildingLayer The layer controlling rendering of Buildings.
     * @return The control panel component for the settlement editor.
     */
    private Component createControlPanel(SettlementTemplate template, BuildingMapLayer buildingLayer) {
        var panel = Box.createVerticalBox();
        panel.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));

        // Selection of templates
        var selectorPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        var label = new JLabel("Template:");
        label.setFont(StyleManager.getLabelFont());
        selectorPanel.add(label);

        var options = new ArrayList<>(config.getSettlementTemplateConfiguration().getKnownItems());
        options.sort(Comparator.comparing(SettlementTemplate::getName));
        var templateSelector = new JComboBox<SettlementTemplate>();
        for (SettlementTemplate t : options) {
            templateSelector.addItem(t);
        }
        templateSelector.setRenderer(new NamedListCellRenderer());
        templateSelector.setSelectedItem(template); // Set before assigning the action listener
        templateSelector.addActionListener(e -> {
            SettlementTemplate selectedTemplate = (SettlementTemplate) templateSelector.getSelectedItem();
            if (selectedTemplate != null) {
                loadTemplate(selectedTemplate);
            }
        });
        selectorPanel.add(templateSelector);
        panel.add(selectorPanel);
        
        // Add control components to the panel here
        var details = new AttributePanel();
        cursorPosn = details.addTextField("Cursor Posn", null, null);
        buildingName = details.addTextField("Building Name", null, null);
        buildingPosn = details.addTextField("Building Posn", null, null);
        buildingFacing = details.addTextField("Building Facing", null, null);
        
        JPanel detailsPanel = new JPanel(new BorderLayout());
        detailsPanel.add(details, BorderLayout.NORTH);
        panel.add(detailsPanel);

        // Add toggles for each activity spot
        if (buildingLayer != null) {
            var togglePanel = Box.createVerticalBox();
            for(var ft : FunctionType.values()) {
                var toggleButton = new JCheckBox(ft.getName());

                // Activity spots will be disabled by default
                toggleButton.setSelected(false);
                toggleButton.addActionListener(e -> buildingLayer.toggleSpotLabel(ft));
                togglePanel.add(toggleButton);
            }

            panel.add(SwingHelper.createScrollBorder("Activity Spots", togglePanel, null));
        }

        panel.add(Box.createVerticalGlue());

        return panel;
    }

    /**
     * Load a new settlement template into the editor. This will create a new Settlement instance based on the template.
     * The settlement only has Buildings loaded.
     * The previous settlement, if any, will be removed from the map.
     * @param template Template to load into the editor.
     */
    private void loadTemplate(SettlementTemplate template) {
        // Remove any old settlement from the map
        if (renderedSettlement != null) {
            sim.getUnitManager().removeUnit(renderedSettlement);
            renderedSettlement = null;
        }

        logger.info("Loading template: " + template.getName());

        SettlementBuilder settlementBuilder = new SettlementBuilder(sim, config, null);
        var spec = new InitialSettlement("Editor", "NASA", template.getName(), 0,
                                        Coordinates.getRandomLocation(), null);
        renderedSettlement = settlementBuilder.createSettlement(template, spec, null);

        if (map != null)
            map.setSettlement(renderedSettlement);
    }

    /**
     * The cursor has moved on the map.
     * @param newCenter The new center position of the map cursor.
     */  
    @Override
    public void setMapXYCoord(LocalPosition newCenter) {
        cursorPosn.setText(newCenter.toString());
    }

    @Override
    public void setHotspot(int hotspotCount) {
        // No need to implement this for the editor
    }

    @Override
    public void showDetails(Entity entity) {
        throw new UnsupportedOperationException("Unimplemented method 'showDetails'");
    }

    @Override
    public ContentPanel openToolWindow(String name) {
        throw new UnsupportedOperationException("Unimplemented method 'openToolWindow'");
    }

    @Override
    public Simulation getSimulation() {
        return sim;
    }

    @Override
    public JFrame getTopFrame() {
        return frame;
    }

    @Override
    public void playSound(String soundName) {
        throw new UnsupportedOperationException("Unimplemented method 'playSound'");
    }

    /**
     * Updates the editor with the selected entity's details.
     * If the selected entity is a building, its name, position, and facing are displayed.
     * Otherwise, no action is taken.
     * @param selectedEntity The entity that has been selected on the map.
     */
    @Override
    public void selectedEntity(SettlementPOI selectedEntity) {
        if (selectedEntity instanceof Building b) {
            buildingName.setText(b.getName());
            buildingPosn.setText(b.getPosition().toString());
            buildingFacing.setText(Double.toString(b.getFacing()));
        }
    }

    @Override
    public void actionHotspot(MouseEvent evt, MapHotspot<?> selected) {
        // No action on a hotspot in the Editor
    }

    /**
     * Main method for testing the component.
     */
    public static void main() {
        // Fool the style manager to setup fonts etc
        StyleManager.setUIProps(new Properties());

        var tester = new Editor();

        tester.frame.setLocationRelativeTo(null); // Center on screen
        tester.frame.setVisible(true);
    }
}
