package com.mars_sim.ui.swing.tool.settlement;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.apache.batik.gvt.GraphicsNode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.mars_sim.core.SimulationConfig;
import com.mars_sim.core.SimulationRuntime;
import com.mars_sim.core.building.construction.ConstructionConfig;
import com.mars_sim.core.building.construction.ConstructionStageInfo;
import com.mars_sim.core.resource.Part;
import com.mars_sim.core.vehicle.VehicleSpec;
import com.mars_sim.ui.swing.tool.svg.SVGMapUtil;

/**
 * Unit test suite for the SVGMapUtil class.
 */
class TestSVGMapUtil {

    private static SimulationConfig config;

    @BeforeAll
    static void setup() {
        SimulationRuntime.initialiseLogging();
        config = SimulationConfig.loadConfig();
    }

    /**
     * Test the getBuildingSVG method.
     */
    @Test
    void testGetBuildingSVG() {
        
        // Check that all configured building names are mapped to a SVG image.
        for (var bs : config.getBuildingConfiguration().getBuildingSpecs()) {
            GraphicsNode svg = SVGMapUtil.getBuildingSVG(bs.getName());
            assertNotNull(svg, bs.getName() + " is not mapped to a SVG image.");
        }
    }
    
    /**
     * Test the getConstructionSiteSVG method.
     */
    @Test
    void testGetConstructionSiteSVG() {
        
        // Check that all construction stage names are mapped to a SVG image.
        ConstructionConfig cConfig = config.getConstructionConfiguration();
        List<ConstructionStageInfo> constructionStages = new ArrayList<ConstructionStageInfo>();
        constructionStages.addAll(cConfig.getConstructionStageInfoList(ConstructionStageInfo.Stage.FOUNDATION));
        constructionStages.addAll(cConfig.getConstructionStageInfoList(ConstructionStageInfo.Stage.FRAME));
        constructionStages.addAll(cConfig.getConstructionStageInfoList(ConstructionStageInfo.Stage.BUILDING));
        
        for(var constStageInfo : constructionStages) {
            String constName = constStageInfo.getImageName();
            GraphicsNode svg = SVGMapUtil.getConstructionSiteSVG(constName);
            assertNotNull(svg, constName + " is not mapped to a SVG image.");
        }
    }
    
    static Stream<VehicleSpec> getVehicleSpecs() {
        return config.getVehicleConfiguration().getVehicleSpecs().stream();
    }

    /**
     * Test the getVehicleSVG method.
     */
    @ParameterizedTest
    @MethodSource("getVehicleSpecs")
    void testGetVehicleSVG(VehicleSpec vs) {
        // Check that all vehicle types are mapped to a SVG image.
        GraphicsNode svg = SVGMapUtil.getVehicleSVG(vs.getBaseImage());
        assertNotNull(svg, vs.getName() + " is not mapped to a SVG image.");
    }

    /**
     * Test the getMaintenanceOverlaySVG method.
     */
    @ParameterizedTest
    @MethodSource("getVehicleSpecs")
    void testGetMaintenanceOverlaySVG(VehicleSpec vs) {
        // Check that all vehicle types have a maintenance overlay mapped to a SVG image.
        GraphicsNode svg = SVGMapUtil.getMaintenanceOverlaySVG(vs.getBaseImage());
        assertNotNull(svg, vs.getName() + " does not have a maintenance overlay mapped to a SVG image.");
    }
    
    /**
     * Test the getLoadingOverlaySVG method.
     */
    @ParameterizedTest
    @MethodSource("getVehicleSpecs")
    void testGetLoadingOverlaySVG(VehicleSpec vs) {
        // Check that all vehicle types have a loading overlay mapped to a SVG image.
        GraphicsNode svg = SVGMapUtil.getLoadingOverlaySVG(vs.getBaseImage());
        assertNotNull(svg, vs.getName() + " does not have a loading overlay mapped to a SVG image.");
    }
    
    /**
     * Test the getAttachmentPartSVG method.
     */
    @Test
    void testGetAttachmentPartSVG() {
        
        // Check that all vehicle attachment parts are mapped to a SVG image.
        var parts = config.getVehicleConfiguration().
                getVehicleSpec("Light Utility Vehicle").getAttachableParts();
        for(Part attachmentPart : parts) {
            GraphicsNode svg = SVGMapUtil.getAttachmentPartSVG(attachmentPart.getName());
            assertNotNull(svg, attachmentPart.getName() + " is not mapped to a SVG image.");
        }
    }
}