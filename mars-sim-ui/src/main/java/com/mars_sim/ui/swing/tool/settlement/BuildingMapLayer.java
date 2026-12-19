/*
 * Mars Simulation Project
 * BuildingMapLayer.java
 * @date 2025-08-15
 * @author Barry Evans
 */
package com.mars_sim.ui.swing.tool.settlement;

import java.awt.Color;
import java.awt.Font;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.map.location.SettlementPOI;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;

import org.apache.batik.gvt.GraphicsNode;

import com.mars_sim.core.LocalAreaUtil;
import com.mars_sim.core.SimulationConfig;
import com.mars_sim.core.building.Building;
import com.mars_sim.core.building.BuildingCategory;
import com.mars_sim.core.building.config.BuildingConfig;
import com.mars_sim.core.building.connection.BuildingConnector;
import com.mars_sim.core.building.connection.Hatch;
import com.mars_sim.core.building.function.ActivitySpot;
import com.mars_sim.core.building.function.Function;
import com.mars_sim.core.building.function.FunctionType;
import com.mars_sim.core.events.ScheduledEventHandler;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.time.MarsTime;
import com.mars_sim.ui.swing.UIConfig;
import com.mars_sim.ui.swing.tool.settlement.UnitInfoPanel.UnitSummary;
import com.mars_sim.ui.swing.tool.svg.SVGMapUtil;

/**
 * A settlement map layer for displaying buildings and construction sites.
 */
public class BuildingMapLayer extends AbstractMapLayer {

	private static final String HATCH = "hatch";
	private static final String BRICK_HATCH = "brick_hatch";
	private static final String ONE_WHITESPACE = " ";
    private static final String BUILDING_LABELS_PROP = "BUILDING_LABELS";
    private static final String SPOT_LBL_PROP   = "SPOT_LABELS_";
	
    // Static members
    private static final Font SPOT_FONT = new Font(Font.SERIF, Font.ITALIC, 3); 
    private static final Color BLDG_COLOR = Color.GREEN;
    
    private static final Color BLDG_SELECTED_COLOR = Color.WHITE;//new Color(119, 85, 0); // dark orange

    private static final Color CONN_COLOR = Color.RED;
    private static final Color SPLIT_CONN_COLOR = Color.WHITE;

    private static final Font LABEL_FONT = new Font(Font.SERIF, Font.PLAIN, 10); // Note: size doesn't matter

    private static final Color BLACK_OUTLINE = new Color(0, 0, 0, 190);
	private static final Color WHITE_OUTLINE = new Color(255, 255, 255, 190);
	private static final Color GREY_OUTLINE = new Color(192, 192, 192, 190);
	private static final Color DARK_GREEN = Color.GREEN.darker().darker();
	private static final Color LIGHT_VIOLET = new Color (214, 180, 252);
 	private static final ColorChoice BUILDING_COLOR = new ColorChoice(Color.GRAY.darker(), WHITE_OUTLINE);
    private static final ColorChoice SPOT_COLOR = new ColorChoice(Color.BLACK, GREY_OUTLINE);

	private static final Map<BuildingCategory, ColorChoice> BUILDING_COLORS = new EnumMap<>(BuildingCategory.class);

	static {
		BUILDING_COLORS.put(BuildingCategory.WORKSHOP, new ColorChoice(new Color(195, 176, 145).darker(), WHITE_OUTLINE));
		BUILDING_COLORS.put(BuildingCategory.LABORATORY, new ColorChoice(new Color(51, 102, 153), WHITE_OUTLINE));
		BUILDING_COLORS.put(BuildingCategory.LIVING, new ColorChoice(new Color (236, 121, 154).darker(), WHITE_OUTLINE));
		BUILDING_COLORS.put(BuildingCategory.MEDICAL, new ColorChoice(new Color (51, 204, 255).darker(), WHITE_OUTLINE));
		BUILDING_COLORS.put(BuildingCategory.COMMAND, new ColorChoice(new Color(255, 102, 102).darker(), WHITE_OUTLINE));
		BUILDING_COLORS.put(BuildingCategory.VEHICLE, new ColorChoice(Color.yellow, GREY_OUTLINE));
		BUILDING_COLORS.put(BuildingCategory.CONNECTION, new ColorChoice(Color.gray, WHITE_OUTLINE));
		BUILDING_COLORS.put(BuildingCategory.FARMING, new ColorChoice(DARK_GREEN, WHITE_OUTLINE));
		BUILDING_COLORS.put(BuildingCategory.PROCESSING, new ColorChoice(LIGHT_VIOLET, Color.GRAY.darker()));
		BUILDING_COLORS.put(BuildingCategory.POWER, new ColorChoice(new Color(174, 198, 207), BLACK_OUTLINE));
		BUILDING_COLORS.put(BuildingCategory.EVA, new ColorChoice(new Color (184, 134, 11).darker(), WHITE_OUTLINE));
		BUILDING_COLORS.put(BuildingCategory.ERV, new ColorChoice(new Color (51, 0, 0), WHITE_OUTLINE));
	}
        
    private SettlementMapPanel mapPanel;
    private boolean showLabels;
    private final Set<FunctionType> spotLabels = new HashSet<>();
    private final BuildingConfig bc;

    
    // Use SVG image for hatch if available.
    private GraphicsNode hatchSVG = SVGMapUtil.getBuildingConnectorSVG(HATCH);
    private GraphicsNode brickHatchSVG = SVGMapUtil.getBuildingConnectorSVG(BRICK_HATCH);
    
    /**
     * Build a layer that will display buildings and their associated spots on the settlement map.
     * 
     * @param mapPanel the settlement map panel.
     * @param userSettings the user settings containing display preferences for building labels and spot labels.
     */
    public BuildingMapLayer(SettlementMapPanel mapPanel, Properties userSettings) {

        // Initialize data members.
        this.mapPanel = mapPanel;
		this.showLabels = UIConfig.extractBoolean(userSettings, BUILDING_LABELS_PROP, false);
        this.bc = SimulationConfig.instance().getBuildingConfiguration();
        for (FunctionType ft : FunctionType.values()) {
            if (UIConfig.extractBoolean(userSettings, SPOT_LBL_PROP + ft.name(), false)) {
                spotLabels.add(ft);
            }
        }
    }

    @Override
    public Collection<? extends MapHotspot<?>> displayLayer(Settlement settlement, MapViewPoint viewpoint,
            SettlementPOI selectedEntity) {
                
        // Save original graphics transforms.
        AffineTransform saveTransform = viewpoint.prepareGraphics();

        Building selectedBuilding = (selectedEntity instanceof Building b) ? b : null;

        // Display svg images of all buildings in the entire settlement
        // Draw all buildings.
        var buildings = settlement.getBuildingManager().getBuildingSet();
        var hotspots = buildings.stream()
                .filter(b -> viewpoint.isVisible(b.getPosition()))
                .map(b -> drawBuilding(b, selectedBuilding, showLabels, viewpoint))
                .toList();

        // Draw all building connectors.
        drawBuildingConnectors(settlement, viewpoint);

        // Must draw spots last so they are on top of hatches
        if (!spotLabels.isEmpty()) {
            for (Building b: buildings) {
                drawSpots(b, spotLabels, viewpoint);
            }
        }

        // Restore original graphic transforms.
        viewpoint.graphics().setTransform(saveTransform);
        return hotspots;
    }

    @Override
    public List<JMenuItem> getFilterControls() {
        var labelItem = createDisplayToggle("building_labels", showLabels,
                selected -> {
                    setBuildingLabels(selected);
                    return null;
                });

        // Activity spot menu
        var spotLabelMenuItem = new JMenu("Activity Spots");

        List<FunctionType> sortedFT = new ArrayList<>(bc.getActivitySpotFunctions());
        Collections.sort(sortedFT);

        // Add an All
        var allItem = new JMenuItem("All"); //$NON-NLS-1$
        allItem.setContentAreaFilled(false);
        allItem.addActionListener(e -> allSpotLabel());
        spotLabelMenuItem.add(allItem);

        // Add an None
        var noneItem = new JMenuItem("None"); //$NON-NLS-1$
        noneItem.setContentAreaFilled(false);
        noneItem.addActionListener(e -> spotLabels.clear());
        spotLabelMenuItem.add(noneItem);

        // Add one per function type
        for (FunctionType ft : sortedFT) {
            var ftItem = new JCheckBoxMenuItem(ft.getName(), spotLabels.contains(ft)); //$NON-NLS-1$
            ftItem.setContentAreaFilled(false);
            ftItem.addActionListener(e -> toggleSpotLabel(ft));
            spotLabelMenuItem.add(ftItem);
        }

        return List.of(labelItem, spotLabelMenuItem);
    }

    /**
	 * Reverses the settings of the Spot label.
	 */
	private void allSpotLabel() {
        bc.getActivitySpotFunctions().forEach(spotLabels::add);
        mapPanel.repaint();
	}

    /**
	 * Sets if spot labels should be displayed.
	 *
	 * @param ft FunctionType of the label to toggle.
	 */
	public void toggleSpotLabel(FunctionType ft) {
		if (spotLabels.contains(ft)) {
			spotLabels.remove(ft);
		} else {
			spotLabels.add(ft);
		}
		mapPanel.repaint();
	}

    /**
     * Set whether building labels should be displayed on the map.
     * @param show true to display building labels, false to hide them.
     */
    public void setBuildingLabels(boolean show) {
        this.showLabels = show;
        mapPanel.repaint();
    }

    @Override
    public void saveUIProperties(Properties props) {
        props.setProperty(BUILDING_LABELS_PROP, Boolean.toString(showLabels));
        
		for (FunctionType ft : spotLabels) {
			props.setProperty(SPOT_LBL_PROP + ft.name(), "true");
		}
    }

    /**
     * Draws a building on the map.
     * 
     * @param building the building.
     */
    private MapHotspot<Building> drawBuilding(Building building, Building selectedBuilding, boolean showLabel,
            MapViewPoint viewpoint) {

    	// Check if it's drawing the mouse-picked building 
        Color selectedColor = (building.equals(selectedBuilding) ? BLDG_SELECTED_COLOR : null);
    	
        // Use SVG image for building if available  		
        GraphicsNode svg = SVGMapUtil.getBuildingSVG(building.getBuildingType().toLowerCase());
        if (svg != null) {
            // Determine building pattern SVG image if available.
            GraphicsNode patternSVG = SVGMapUtil.getBuildingPatternSVG(building.getBuildingType().toLowerCase());
            drawStructure(building, svg, patternSVG, selectedColor, viewpoint);
        }
        else {
            // Otherwise draw colored rectangle for building.
            drawRectangle(building, BLDG_COLOR, selectedColor, viewpoint);
        }

        if (showLabel) {
            String[] words = building.getName().split(ONE_WHITESPACE);
    
            ColorChoice frontColor = BUILDING_COLORS.getOrDefault(building.getCategory(), BUILDING_COLOR);

            drawCenteredMultiLabel(words, LABEL_FONT, building.getPosition(),
                                    frontColor,  viewpoint);
        }

        return new BuildingHotspot(building);
    }

    private static final class BuildingHotspot extends MapHotspot<Building> {
        private BuildingHotspot(Building target) {
            super(target);
        }

        @Override
        boolean isWithinRange(LocalPosition point) {
            return isWithin(point, target);
        }

        
		@Override
		UnitSummary getSummary() {
			String[] description = {target.getDescription()};
			return new UnitSummary(target.getBuildingType(), target.getPosition(), description);
		}

		@Override
		List<String> getActions() {
			return List.of("demolish");
		}

		@Override
		void applyAction(String action) {
            if (action.equals("demolish")) {
                triggerDemolish(target);
            }
        }

        /**
         * Triggers the demolition of a building.
         * @param b Building to demolish
         */        
        private void triggerDemolish(Building b) {
            if (JOptionPane.showConfirmDialog(null,
                            "Confirm the demolition of " + b.getName(), "Confirm demolish",
                            JOptionPane.YES_NO_OPTION) == JOptionPane.OK_OPTION) {
                var fm = b.getAssociatedSettlement().getFutureManager();

                var handler = new DemolishHandler(b);
                fm.addEvent(1, handler);
            }
        }
    }

    /**
	 * Demolishes an async to avoid the removal causing a problem with 
	 * the active simulation logic.
	 */
	@SuppressWarnings("serial")
	private static final class DemolishHandler implements ScheduledEventHandler {
		private final Building b;

		public DemolishHandler(Building b) {
			this.b = b;
		}

		@Override
		public String getEventDescription() {
			return "Start demolishing of " + b.getName();
		}

		@Override
		public int execute(MarsTime currentTime) {
			b.getAssociatedSettlement().getConstructionManager().createNewSalvageConstructionSite(b);
			return 0;
		}
	}

    /**
     * Draws the activity spots of a building function.
     * 
     * @param building
     * @param showSpots
     * @param viewpoint
     */
    private void drawSpots(Building building, Set<FunctionType> showSpots, MapViewPoint viewpoint) {
        for(Function f : building.getFunctions()) {
            if (showSpots.contains(f.getFunctionType())) {
                for (ActivitySpot spot : f.getActivitySpots()) {
                    drawOval(spot.getPos(), SPOT_COLOR, viewpoint);
                    
                    drawRightLabel(false, spot.getName(), spot.getPos(), SPOT_COLOR,
                            SPOT_FONT, 0.5f, 0.5f, viewpoint);
                }
            }
        }
    }

    /**
     * Draws all of the building connectors at the settlement.
     * 
     * @param g2d the graphics context.
     * @param settlement the settlement.
     */
    private synchronized void drawBuildingConnectors(Settlement settlement, MapViewPoint viewpoint) {

        for (BuildingConnector c : settlement
                    .getBuildingConnectorManager()
                    .getAllBuildingConnections()) {
            drawBuildingConnector(c, viewpoint);
        }
    }

    /**
     * Draws a building connector.
     * 
     * @param connector the building connector.
     * @param g2d the graphics context.
     */
    private void drawBuildingConnector(BuildingConnector connector, MapViewPoint viewpoint) {

        if (connector.isSplitConnection()) {
            Hatch hatch1 = connector.getHatch1();
            Hatch hatch2 = connector.getHatch2();

            // Draw building connector area between two hatches.
            Path2D.Double splitAreaPath = new Path2D.Double();
            Point2D.Double leftHatch1Loc = LocalAreaUtil.convert2SettlementPos(hatch1.getWidth() / 2D, 0D, hatch1);
            splitAreaPath.moveTo(leftHatch1Loc.getX(), leftHatch1Loc.getY());
            Point2D.Double rightHatch2Loc = LocalAreaUtil.convert2SettlementPos(hatch2.getWidth() / -2D, 0D,  hatch2);
            splitAreaPath.lineTo(rightHatch2Loc.getX(), rightHatch2Loc.getY());
            Point2D.Double leftHatch2Loc = LocalAreaUtil.convert2SettlementPos(hatch2.getWidth() / 2D, 0D,  hatch2);
            splitAreaPath.lineTo(leftHatch2Loc.getX(), leftHatch2Loc.getY());
            Point2D.Double rightHatch1Loc = LocalAreaUtil.convert2SettlementPos(hatch1.getWidth() / -2D, 0D, hatch1);
            splitAreaPath.lineTo(rightHatch1Loc.getX(), rightHatch1Loc.getY());
            splitAreaPath.closePath();
            drawPathShape(splitAreaPath, SPLIT_CONN_COLOR, viewpoint);

            drawHatch(hatch1, viewpoint);
            drawHatch(hatch2, viewpoint);
        }
        else {
            Hatch hatch = connector.getHatch1();
            drawHatch(hatch, viewpoint);
        }
    }

    /**
     * Draws a Hatch on the map.
     * 
     * @param hatch The Hatch to draw
     */
    private void drawHatch(Hatch hatch, MapViewPoint viewpoint) {
        if (!hatch.isBrick() && hatchSVG != null) {
            // Draw hatch.
            drawStructure(hatch, hatchSVG, null, null, viewpoint);
        }
        else if (hatch.isBrick() && brickHatchSVG != null) {
            // Draw brick hatch.
            drawStructure(hatch, brickHatchSVG, null, null, viewpoint);
        }
        else {
            // Otherwise draw colored rectangle for hatch.
            drawRectangle(hatch, CONN_COLOR, null, viewpoint);
        }
    }

    /**
     * Draws a path shape on the map.
     * 
     * @param pathShape The shape to draw
     * @param color the color to display the path shape.
     */
    private void drawPathShape(Path2D pathShape, Color color, MapViewPoint viewpoint) {

        var g2d = viewpoint.graphics();
        double scale = viewpoint.scale();

        // Save original graphics transforms.
        AffineTransform saveTransform = g2d.getTransform();

        // Determine bounds.
        Rectangle2D bounds = pathShape.getBounds2D();

        // Determine transform information.
        double boundsPosX = bounds.getX() * scale;
        double boundsPosY = bounds.getY() * scale;
        double centerX = bounds.getWidth() * scale / 2D;
        double centerY = bounds.getHeight() * scale / 2D;
        double translationX = (-1D * bounds.getCenterX() * scale) - centerX - boundsPosX;
        double translationY = (-1D * bounds.getCenterY() * scale) - centerY - boundsPosY;
        double facingRadian = Math.PI;

        // Apply graphic transforms for path shape.
        AffineTransform newTransform = new AffineTransform();
        newTransform.translate(translationX, translationY);
        newTransform.rotate(facingRadian, centerX + boundsPosX, centerY + boundsPosY);

        // Draw filled path shape.
        newTransform.scale(scale, scale);
        g2d.transform(newTransform);
        g2d.setColor(color);
        g2d.fill(pathShape);

        // Restore original graphic transforms.
        g2d.setTransform(saveTransform);
    }
    

	@Override
	public void release() {
		hatchSVG = null;
	    brickHatchSVG = null; 
		mapPanel = null;
		super.release();
	}
}