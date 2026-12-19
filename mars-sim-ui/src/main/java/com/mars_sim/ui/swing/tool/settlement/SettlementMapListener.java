/*
 * Mars Simulation Project
 * SettlementMapListener.java
 * @date 2026-12-17
 * @author Barry Evans
 */
package com.mars_sim.ui.swing.tool.settlement;

import java.awt.event.MouseEvent;

import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.map.location.SettlementPOI;

/**
 * This interface defines the listener for settlement map events.
 * It reacts to the map being recentered and when the number of hotspots changes.
 */
public interface SettlementMapListener {

    /**
     * The center position has changed in the settlement map.
     * @param newCenter the new center position of the settlement map.
     */
    void setMapXYCoord(LocalPosition newCenter);

    /**
     * The number of hotspots has changed in the map.
     * @param hotspotCount the new number of hotspots in the map.
     */
    void setHotspot(int hotspotCount);

    /**
     * The selected entity has changed in the settlement map.
     * @param selectedEntity the newly selected settlement POI.
     */
    void selectedEntity(SettlementPOI selectedEntity);

    /**
     * An action has been performed on a hotspot in the settlement map.
     * @param evt the mouse event that triggered the action.
     * @param selected the selected hotspot.
     */
    void actionHotspot(MouseEvent evt, MapHotspot<?> selected);

}
