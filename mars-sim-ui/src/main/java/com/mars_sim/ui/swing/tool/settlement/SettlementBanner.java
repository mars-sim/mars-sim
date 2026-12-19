/*
 * Mars Simulation Project
 * SettlementBanner.java
 * @date 2026-12-17
 * @author Barry Evans
 */
package com.mars_sim.ui.swing.tool.settlement;

import java.awt.Dimension;
import java.awt.Font;
import java.util.stream.Collectors;

import javax.swing.JComponent;

import com.mars_sim.core.environment.Weather;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.environment.SurfaceFeatures;
import com.mars_sim.core.environment.OrbitInfo;
import com.mars_sim.ui.swing.StyleManager;
import com.mars_sim.ui.swing.utils.SwingHelper;

import eu.hansolo.steelseries.gauges.DisplaySingle;
import eu.hansolo.steelseries.tools.LcdColor;

/**
 * This class displays a rotating banner that displays key details of a Settlement.
 */
class SettlementBanner {
    
    private static final String TEMPERATURE     = "   Temperature: ";
    private static final String WINDSPEED       = "   Windspeed: ";
    private static final String ZENITH_ANGLE    = "   Zenith Angle: ";
    private static final String OPTICAL_DEPTH   = "   Optical Depth: ";

    private static final double RADIANS_TO_DEGREES = 180D / Math.PI;

    private final DisplaySingle banner;
    private final Weather weather;
    private final SurfaceFeatures surfaceFeatures;
    private final OrbitInfo orbitInfo;

    private double temperatureCache; 
    private double windSpeedCache;
    private double opticalDepthCache;
    private double zenithAngleCache;

    private String tString;
    private String wsString;
    private String odString;
    private String zaString;
    private String resourceCache = "";

    public SettlementBanner(Weather weather, SurfaceFeatures surfaceFeatures, OrbitInfo orbitInfo) {
        this.weather = weather;
        this.surfaceFeatures = surfaceFeatures;
        this.orbitInfo = orbitInfo;

        banner = new DisplaySingle();
        banner.setLcdColor(LcdColor.REDDARKRED_LCD);
        banner.setDigitalFont(true);
        banner.setPreferredSize(new  Dimension(150, 30));
        banner.setVisible(true);
        banner.setLcdNumericValues(false);
        banner.setLcdValueFont(new Font("Serif", Font.ITALIC, 8));
        banner.setLcdText("...");
        banner.setLcdTextScrolling(true);
    }
    
    /**
     * Updates the banner details for the given settlement.
     * @param s the settlement for which to update the weather details.
     */
    void updateWeather(Settlement s) {

        boolean cacheChanged = false;
        Coordinates c = s.getCoordinates();

        double temperature =  Math.round(weather.getTemperature(c)*100.0)/100.0;
        if (temperatureCache != temperature) {
            cacheChanged = true;
            temperatureCache = temperature;
            tString = StyleManager.DECIMAL_PLACES1.format(temperature);
        }

        double windSpeed = Math.round(weather.getWindSpeed(c)*100.0)/100.0;
        if (windSpeedCache != windSpeed) {
            cacheChanged = true;
            windSpeedCache = windSpeed;
            wsString = StyleManager.DECIMAL_M_S.format(windSpeed);
        }

        double zenithAngle = orbitInfo.getSolarZenithAngle(c);
        if (zenithAngleCache != zenithAngle) {
            cacheChanged = true;
            zenithAngleCache = zenithAngle;
            zaString = StyleManager.DECIMAL_PLACES0.format(zenithAngle * RADIANS_TO_DEGREES);
        }

        double opticalDepth = surfaceFeatures.getOpticalDepth(c);
        if (opticalDepthCache != opticalDepth) {
            cacheChanged = true;
            opticalDepthCache = opticalDepth;
            odString =  StyleManager.DECIMAL_PLACES2.format(opticalDepth);
        }

        if (cacheChanged) {
            updateText(s);
        }
    }

    private void updateText(Settlement s) {
        StringBuilder sb = new StringBuilder();
        var ds = s.getDustStorm();
        if (ds != null) {
            sb.append(ds.getDescription());
        }
        sb.append(TEMPERATURE).append(tString);
        sb.append(WINDSPEED).append(wsString);
        sb.append(ZENITH_ANGLE).append(zaString);
        sb.append(OPTICAL_DEPTH).append(odString);
        sb.append(resourceCache);

        // Must do via EDT to get scrolling to work ???
        var text = sb.toString();
        SwingHelper.runInEDT(() -> banner.setLcdText(text));
    }

    
    /**
     * Prepares for the critical resource statistics String
     * @param s the settlement for which to update the resource statistics.
     * @param missionSol the current mission sol.
     */
    public void updateResource(Settlement s, int missionSol) {
        var yestersolResources = s.gatherResourceStat(missionSol - 1);

        resourceCache = "Yestersol's Resources " +
                yestersolResources.entrySet().stream()
            .map(e -> e.getValue() + " kg " + ResourceUtil.findAmountResourceName(e.getKey()))
            .collect(Collectors.joining(", ", "(", ")"));
        updateText(s);
    }

    /**
     * Returns the Swing component representing the settlement banner.
     *
     * @return the JComponent for the settlement banner.
     */
    public JComponent getComponent() {
        return banner;
    }

    /**
     * Sets the visibility of the settlement banner.
     *
     * @param bannerVisible true to make the banner visible, false to hide it.
     */
    public void setVisible(boolean bannerVisible) {
        banner.setVisible(bannerVisible);
    }

    /**
     * Returns the visibility status of the settlement banner.
     *
     * @return true if the banner is visible, false otherwise.
     */
    public boolean isVisible() {
        return banner.isVisible();
    }

}
