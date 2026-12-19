/*
 * Mars Simulation Project
 * SettlementControlLayer.java
 * @date 2025-08-07
 * @author Manny Kung
 */
package com.mars_sim.ui.swing.tool.settlement;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ItemEvent;
import java.awt.event.MouseWheelListener;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.List;

import javax.swing.DefaultComboBoxModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import javax.swing.event.ChangeListener;

import com.mars_sim.core.Entity;
import com.mars_sim.core.EntityManagerListener;
import com.mars_sim.core.GameManager;
import com.mars_sim.core.GameManager.GameMode;
import com.mars_sim.core.Simulation;
import com.mars_sim.core.UnitManager;
import com.mars_sim.core.UnitType;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.time.ClockPulse;
import com.mars_sim.core.tool.Msg;
import com.mars_sim.ui.swing.ImageLoader;
import com.mars_sim.ui.swing.UIContext;
import com.mars_sim.ui.swing.utils.NamedListCellRenderer;


/**
 * This class provides the control overlay for the settlement map. It has the Weather Panel and the Settlement Banner.
 */
class SettlementControlLayer {

    private static final Color BACKGROUND_COLOR = new Color(0,0,0,128);

    /** Rotation change (radians per rotation button press). */
    private static final double ROTATION_CHANGE = Math.PI / 20D;

    /** Zoom change. */
    public static final double ZOOM_CHANGE = 0.25;

    private final JLabel emptyLabel;

    private final SettlementMapPanel mapPanel;

    /** Decoration items */
    private JComboBox<Settlement> settlementListBox;
    private SettlementBanner bannerBar;
    private WeatherPanel weatherPanel;

    private final UIContext context;
    private final GameMode mode;
    private final UnitManager unitManager;

    private JSlider zoomSlider;

    /**
     * The panel with elements that are on top of the settlement map.
     *
     * @param desktop
     * @param mapPanel
     * @param weatherVisible whether the weather panel should be visible.
     * @param bannerVisible whether the banner bar should be visible.
     */
    public SettlementControlLayer(UIContext context, SettlementMapPanel mapPanel, boolean activeMode,
        boolean bannerVisible, boolean weatherVisible) {
        this.mapPanel = mapPanel;
        this.context = context;

        Simulation sim = context.getSimulation();
        this.unitManager = sim.getUnitManager();
        
        var masterClock = sim.getMasterClock();
        var weather = sim.getWeather();
        var surfaceFeatures = sim.getSurfaceFeatures();
        var orbitInfo = sim.getOrbitInfo();

        mode = GameManager.getGameMode();

        emptyLabel = new JLabel("  ") {
            @Override
            public Dimension getMinimumSize() {
                return new Dimension(50, 100);
            }
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(50, 100);
            }
        };

        JPanel overlayPanel = new JPanel(new BorderLayout(20, 20));
        overlayPanel.setBackground(BACKGROUND_COLOR);
        overlayPanel.setOpaque(false);
        
        JPanel centerPanel = new JPanel(new BorderLayout(2, 2));
        centerPanel.setBackground(BACKGROUND_COLOR);
        centerPanel.setOpaque(false);

        if (activeMode) {
            buildSettlementNameComboBox();
            bannerBar = new SettlementBanner(weather, surfaceFeatures, orbitInfo);
            bannerBar.setVisible(bannerVisible);
            overlayPanel.add(bannerBar.getComponent(), BorderLayout.NORTH);

            weatherPanel = new WeatherPanel(mapPanel, weather, surfaceFeatures, orbitInfo, masterClock);
            weatherPanel.setVisible(weatherVisible);

            JPanel selectionPanel = new JPanel();
            selectionPanel.setBackground(BACKGROUND_COLOR);
            selectionPanel.setOpaque(false);
            selectionPanel.add(settlementListBox, BorderLayout.NORTH);

            centerPanel.add(selectionPanel, BorderLayout.NORTH);
            centerPanel.add(weatherPanel, BorderLayout.WEST);
        }
        var controlPanel = buildControlPanel(activeMode);
        centerPanel.add(controlPanel, BorderLayout.EAST);
        overlayPanel.add(centerPanel, BorderLayout.CENTER);
        
        mapPanel.add(overlayPanel, BorderLayout.CENTER);
    }

    private JPanel buildControlPanel(boolean activeMode) {
        var controlPane = new JPanel(new BorderLayout());
        controlPane.setBackground(BACKGROUND_COLOR);
        controlPane.setOpaque(false);

        zoomSlider = buildZoomSlider();
        zoomSlider.setBackground(BACKGROUND_COLOR);
        zoomSlider.setOpaque(false);
        zoomSlider.setAlignmentY(SwingConstants.CENTER);
        controlPane.add(zoomSlider, BorderLayout.CENTER);

        if (activeMode) {
            var actionPane = buildActionPanel();
            controlPane.add(actionPane, BorderLayout.SOUTH);
        }

        var movePane = buildMovePanel();
        controlPane.add(movePane, BorderLayout.NORTH);

        var eastPane = new JPanel(new BorderLayout());
        eastPane.setBackground(new Color(0,0,0,15));
        eastPane.setOpaque(false);
        eastPane.add(emptyLabel, BorderLayout.EAST);
        eastPane.add(emptyLabel, BorderLayout.WEST);
        eastPane.add(emptyLabel, BorderLayout.NORTH);
        eastPane.add(emptyLabel, BorderLayout.SOUTH);
        eastPane.add(controlPane, BorderLayout.CENTER);
        return eastPane;
    }

    /**
     * Gets the length of the most lengthy settlement name.
     */
    private int getNameLength() {
        Collection<Settlement> list = unitManager.getSettlements();
        int min = 10;
        for (Settlement s: list) {
            int size = s.getName().length();
            if (min < size) {
                min = size;
            }
        }
        return min;
    }

    /**
     * Builds the settlement name combo box.
     */
    private void buildSettlementNameComboBox() {

        var settlementCBModel = new SettlementComboBoxModel();
        settlementListBox = new JComboBox<>(settlementCBModel);
        settlementListBox.setPreferredSize(new Dimension(getNameLength() * 9, 30));
        settlementListBox.setToolTipText(Msg.getString("SettlementWindow.tooltip.selectSettlement")); //$NON-NLS-1$
        settlementListBox.setRenderer(new NamedListCellRenderer());
        settlementListBox.addItemListener(event -> {
            if (event.getStateChange() == ItemEvent.SELECTED) {
                Settlement s = (Settlement) event.getItem();
                if (s != null) {
                    // Change to the selected settlement in SettlementMapPanel
                    changeSettlement(s);
                    // Update weather/sunlight pane
                    if (weatherPanel != null) {
                        weatherPanel.update(s);
                    }
                    // Update the display banner (UI write queued to EDT)
                    bannerBar.updateWeather(s);
                }
            }
        });

        int size = settlementListBox.getModel().getSize();

        if (size > 1) {
            // Gets the settlement
            Settlement s = mapPanel.getSettlement();
            // Change to the selected settlement in SettlementMapPanel
            if (s != null)
                changeSettlement(s);
        }

        else if (size == 1) {
            // Selects the first settlement
            settlementListBox.setSelectedIndex(0);
            // Gets the settlement
            Settlement s = (Settlement) settlementListBox.getSelectedItem();
            // Change to the selected settlement in SettlementMapPanel
            if (s != null)
                changeSettlement(s);
        }
    }

    /**
     * Changes the map display to the selected settlement.
     */
    private void changeSettlement(Settlement s) {
        // Set the selected settlement in SettlementMapPanel
        mapPanel.setSettlement(s);
    }

    /**
     * Builds the zoom slider with debounced change handling and safe wheel bounds.
     */
    private JSlider buildZoomSlider() {
        Color col = Color.lightGray;

        zoomSlider = new JSlider(SwingConstants.VERTICAL, 1, 100, 10);
        zoomSlider.setLayout(new FlowLayout(FlowLayout.RIGHT, 5, 75));
        zoomSlider.setPreferredSize(new Dimension(50, 400));
        zoomSlider.setSize(new Dimension(50, 400));

        zoomSlider.setMajorTickSpacing(30);
        zoomSlider.setMinorTickSpacing(10);
        zoomSlider.setPaintTicks(true);
        zoomSlider.setPaintLabels(true);
        zoomSlider.setBackground(col);

        Dictionary<Integer, JLabel> labelTable = new Hashtable<>();
        for (int i : new int[]{100, 75, 50, 30, 20, 10, 1}) {
            var lb = new JLabel(String.valueOf(i));
            lb.setForeground(col);
            labelTable.put(Integer.valueOf(i), lb);
        }
        zoomSlider.setLabelTable(labelTable);

        zoomSlider.setToolTipText(Msg.getString("SettlementTransparentPanel.tooltip.zoom")); //$NON-NLS-1$

        initDebounce(zoomSlider);

        // Prepare mouse wheel listener for zooming (install idempotently elsewhere).
        MouseWheelListener mouseWheelListener = evt -> {

            int numClicks = evt.getWheelRotation();
            int value = zoomSlider.getValue();
            int min = zoomSlider.getMinimum();
            int max = zoomSlider.getMaximum();

            if (numClicks > 0) {
                // wheel down -> zoom out
                if (value - 1 >= min) {
                    zoomSlider.setValue(value - 1);
                }
            }
            else if (numClicks < 0) {
                // wheel up -> zoom in
                if (value + 1 <= max) {
                    zoomSlider.setValue(value + 1);
                }
            }

            evt.consume();
        };

        mapPanel.addMouseWheelListener(mouseWheelListener);
        return zoomSlider;
    }

    boolean isBannerBarVisible() {
        return bannerBar.isVisible();
    }

    boolean isWeatherPanelVisible() {
        return weatherPanel.isVisible();
    }

    /**
     * Sets up the zoom slider with a timer to debounce any redundant re-rendering work.
     */
    private void initDebounce(JSlider slider) {
        ChangeListener zoomListener = e -> {
            int value = ((JSlider) e.getSource()).getValue();
            mapPanel.setScale(value);

        };
        slider.addChangeListener(zoomListener);
    }

    /**
     * Sets the zoom slider value. Avoids redundant change events.
     */
    public void setZoomValue(int value) {
        zoomSlider.setValue(value);
    }

    private JPanel buildMovePanel() {

        var buttonPane = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
        buttonPane.setPreferredSize(new Dimension(150, 36));
        buttonPane.setBackground(BACKGROUND_COLOR);
        buttonPane.setOpaque(false);

        // Create rotate clockwise button.
        final Icon cwIcon = ImageLoader.getIconByName("settlement_map/right");
        JButton cwButton = new JButton(cwIcon);
        cwButton.setPreferredSize(new Dimension(32, 32));
        cwButton.setOpaque(false);
        cwButton.setBorderPainted(false);
        cwButton.setContentAreaFilled(false);
        cwButton.setBackground(BACKGROUND_COLOR);

        cwButton.setToolTipText(Msg.getString("SettlementTransparentPanel.tooltip.clockwise")); //$NON-NLS-1$
        cwButton.addActionListener(e ->
                mapPanel.setRotation(mapPanel.getRotation() + ROTATION_CHANGE));

        // Create center button.
        final Icon centerIcon = ImageLoader.getIconByName("settlement_map/center");
        JButton recenterButton = new JButton(centerIcon);
        recenterButton.setPreferredSize(new Dimension(32, 32));
        recenterButton.setOpaque(false);
        recenterButton.setBorderPainted(false);
        recenterButton.setContentAreaFilled(false);
        recenterButton.setBackground(BACKGROUND_COLOR);

        recenterButton.setToolTipText(Msg.getString("SettlementTransparentPanel.tooltip.recenter")); //$NON-NLS-1$
        recenterButton.addActionListener(e -> mapPanel.reCenter());

        // Create rotate counter-clockwise button.
        final Icon ccwIcon = ImageLoader.getIconByName("settlement_map/left");
        JButton ccwButton = new JButton(ccwIcon);
        ccwButton.setPreferredSize(new Dimension(32, 32));
        ccwButton.setOpaque(false);
        ccwButton.setBorderPainted(false);
        ccwButton.setContentAreaFilled(false);
        ccwButton.setBackground(BACKGROUND_COLOR);

        ccwButton.setToolTipText(Msg.getString("SettlementTransparentPanel.tooltip.counterClockwise")); //$NON-NLS-1$
        ccwButton.addActionListener(e ->
                mapPanel.setRotation(mapPanel.getRotation() - ROTATION_CHANGE));

        buttonPane.add(ccwButton);
        buttonPane.add(recenterButton);
        buttonPane.add(cwButton);
        buttonPane.add(emptyLabel);

        return buttonPane;
    }

    private JPanel buildActionPanel() {
        var labelPane = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
        labelPane.setPreferredSize(new Dimension(150, 36));
        labelPane.setBackground(BACKGROUND_COLOR);
        labelPane.setOpaque(false);

        Icon icon =  ImageLoader.getIconByName ("settlement_map/info");
        var infoButton = new JButton(icon);

        infoButton.setPreferredSize(new Dimension(32, 32));
        infoButton.setOpaque(false);
        infoButton.setBackground(BACKGROUND_COLOR);
        infoButton.setContentAreaFilled(false);
        infoButton.setBorderPainted(false);
        infoButton.addActionListener(e -> {
        	Settlement settlement = mapPanel.getSettlement();
                if (settlement != null) {
                    context.showDetails(settlement);
                }
            });
        labelPane.add(infoButton);

        final Icon labelsIcon = ImageLoader.getIconByName("settlement_map/stack");
        JButton labelsButton = new JButton(
                Msg.getString("SettlementTransparentPanel.button.labels"), labelsIcon);  //$NON-NLS-1$
        labelsButton.setFont(new Font("Dialog", Font.BOLD, 13));
        labelsButton.setForeground(Color.ORANGE.darker().darker());
        labelsButton.setPreferredSize(new Dimension(32, 32));
        labelsButton.setVerticalAlignment(SwingConstants.CENTER);
        labelsButton.setHorizontalAlignment(SwingConstants.CENTER);

        labelsButton.setOpaque(false);
        labelsButton.setBackground(BACKGROUND_COLOR);
        labelsButton.setContentAreaFilled(false); //more artifact when enabled
        labelsButton.setBorderPainted(false);

        labelsButton.setToolTipText(Msg.getString("SettlementTransparentPanel.tooltip.labels")); //$NON-NLS-1$
        labelsButton.addActionListener(e -> {
            JButton button = (JButton) e.getSource();
            var labelsMenu = createLabelsMenu();
            labelsMenu.show(button, 0, button.getHeight());
        });

        labelPane.add(labelsButton);

        labelPane.add(emptyLabel);

        return labelPane;
    }

    /**
     * Creates the labels popup menu.
     *
     * @return popup menu.
     */
    private JPopupMenu createLabelsMenu() {
        JPopupMenu popMenu = new JPopupMenu(Msg.getString("SettlementWindow.menu.labelOptions")); //$NON-NLS-1$
        popMenu.setBorderPainted(false);
        
        var bannerItem = new JCheckBoxMenuItem("Display Banner", bannerBar.isVisible());
        bannerItem.setContentAreaFilled(false);
        bannerItem.addActionListener(e -> {
            bannerBar.setVisible(bannerItem.isSelected());
        });
        popMenu.add(bannerItem);

        var weatherItem = new JCheckBoxMenuItem("Display Weather", weatherPanel.isVisible());
        weatherItem.setContentAreaFilled(false);
        weatherItem.addActionListener(e -> {
            weatherPanel.setVisible(weatherItem.isSelected());
        });
        popMenu.add(weatherItem);

        popMenu.addSeparator();

        // Create display option items
        for (var layer : mapPanel.getMapLayers()) {
            var items = layer.getFilterControls();
            items.forEach(popMenu::add);
        }

        popMenu.pack();

        return popMenu;
    }

    /**
     * Inner class combo box model for settlements.
     */
    private class SettlementComboBoxModel extends DefaultComboBoxModel<Settlement>
        implements EntityManagerListener {

        /**
         * Constructor.
         */
        public SettlementComboBoxModel() {
            // User DefaultComboBoxModel constructor.
            super();
            // Initialize settlement list.
            updateSettlements();
            // Add this as an entity manager listener.
            unitManager.addEntityManagerListener(UnitType.SETTLEMENT, this);
        }

        /**
         * Updates a list of settlements.
         */
        private void updateSettlements() {

            List<Settlement> settlements;

            // Add the command dashboard button
            if (mode == GameMode.COMMAND) {
                settlements = unitManager.getCommanderSettlements();
            }

            else {
                settlements = new ArrayList<>();
                settlements.addAll(unitManager.getSettlements());
            }

            Collections.sort(settlements);

            Iterator<Settlement> i = settlements.iterator();
            while (i.hasNext()) {
                addElement(i.next());
            }
        }

        @Override
        public void entityAdded(Entity newEntity) {
            if (newEntity instanceof Settlement newSettlement) {

                // Find the best place
                for(int i = 0; i < getSize(); i++) {
                    var existing = getElementAt(i);
                    if (existing.getName().compareTo(newSettlement.getName()) > 0) {
                        insertElementAt(newSettlement, i);
                        return;
                    }
                }

                // Add at the end
                addElement(newSettlement);
            }
        }

        @Override
        public void entityRemoved(Entity removedEntity) {
            if (removedEntity instanceof Settlement removedSettlement) {
                removeElement(removedSettlement);
            }
        }

        /**
         * Prepare class for deletion.
         */
        public void destroy() {
            unitManager.removeEntityManagerListener(UnitType.SETTLEMENT, this);
        }
    }

    public JComboBox<Settlement> getSettlementListBox() {
        return settlementListBox;
    }

    /**
     * Updates with a new clock pulse.
     * 
     * @param pulse
     */
    void update(ClockPulse pulse) {
        Settlement s = mapPanel.getSettlement(); 
        // When loading from a saved sim, s may be initially null
        if (s == null)
            return;
        
        if (bannerBar != null) {
 
            // Update weather-derived caches and banner text, then UI on EDT
            bannerBar.updateWeather(s);

            if (pulse.isNewHalfSol() || pulse.isNewSol()) {
                int sol = pulse.getMarsTime().getMissionSol();
                bannerBar.updateResource(s, sol);
            }
        }
        
        if (weatherPanel.isVisible()) {
            // Update weather/sunlight pane
            weatherPanel.update(s);
        }
    }

    /**
     * Set the selected settlement
     * @param settlement
     */
    public void setSelectedSettlement(Settlement settlement) {
        // Select the given settlement in the combo box
        if (settlementListBox != null) {
            settlementListBox.setSelectedItem(settlement);
        }
    }
}
