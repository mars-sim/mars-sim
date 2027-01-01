package com.mars_sim.core.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.mars_sim.core.test.SimulationAssertions.assertLessThan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.map.location.Coordinates;
import com.mars_sim.core.map.location.Direction;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.resource.ItemResourceUtil;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.test.MarsSimUnitTest;

public class MissionHelperTest extends MarsSimUnitTest {
    @Test
    void testGetCrewRange() {
        var s = buildSettlement("Test");
        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false,
                                    EquipmentType.BARREL, 10, EXPLORER_ROVER);

        var baseRange = MissionHelper.getCrewRange(crew, 2, 100);
        assertTrue(baseRange > 0, "The base range should be greater than 0.");

        // Add this back once the getCrewRange method is fully implemented and tested.
        // var highSitesRange = MissionHelper.getCrewRange(crew, 10, 1000);
        // assertLessThan("The high visits should be less than the base range.", baseRange, highSitesRange);

    }

    @Test
    void testGetTimeLimit() {
        var s = buildSettlement("Test");
        var v = buildRover(s, "cargo 1", LocalPosition.DEFAULT_POSITION, CARGO_ROVER);

        var baseRange = MissionHelper.getMaxTripTime(v, 2, true);
        assertTrue(baseRange > 0, "The base trip time should be greater than 0.");

        var highSitesRange = MissionHelper.getMaxTripTime(v, 10, true   );
        assertLessThan("The high visits should be less than the base trip time.", baseRange, highSitesRange);

    }

    @Test
    void testGetCrewAverageSpeed() {
        var s = buildSettlement("Test");
        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false,
                                    EquipmentType.BARREL, 10, EXPLORER_ROVER);

        var averageSpeed = MissionHelper.getCrewAverageSpeed(crew);
        assertTrue(averageSpeed > 0, "The average speed should be greater than 0.");
    }   

    private static List<Coordinates> createLinearPath(Coordinates origin) {
        List<Coordinates> path = new ArrayList<>();
        Direction dir = new Direction(1);
        Coordinates last = origin;
        for (int i = 0; i < 5; i++) {
            last = last.getNewLocation(dir, 10);
            path.add(last);
        }
        return path;
    }

    
    @Test
    void testMinimalPathLinear() {
        Coordinates start = new Coordinates("10N", "10E");
        var shortest = createLinearPath(start);

        var result = MissionHelper.getMinimalPath(start, shortest, c -> c);

        assertEquals(shortest, result, "The minimal path should match the expected linear path.");
    }
    
    @Test
    void testMinimalPathReverse() {
        Coordinates start = new Coordinates("10N", "10E");
        var shortest = createLinearPath(start);

        var reversed = new ArrayList<>(shortest);
        Collections.reverse(reversed);

        var result = MissionHelper.getMinimalPath(start, reversed, c -> c);

        assertEquals(shortest, result, "The minimal path should match the expected reversed path.");
    }

    @Test
    void testMinimalPathJumble() {
        Coordinates start = new Coordinates("10N", "10E");
        var shortest = createLinearPath(start);

        var jumbled = new ArrayList<>(shortest);
        Collections.shuffle(jumbled);
        var result = MissionHelper.getMinimalPath(start, jumbled, c -> c);

        assertEquals(shortest, result, "The minimal path should match the expected jumbled path.");
    }

    @Test
    void testCreateSupplyManifest() {
        var s = buildSettlement("Test");
        var v = buildRover(s, "cargo 1", LocalPosition.DEFAULT_POSITION, CARGO_ROVER);
        var vo = v.getEquipmentInventory();

        var amounts = Map.of(
            ResourceUtil.FOOD_ID, 10D,
            ResourceUtil.CO2_ID, 5D
        );
        loadAmounts(vo, amounts);

        var parts = Map.of(
            ItemResourceUtil.GARMENT_ID, 10,
            ItemResourceUtil.FIRE_EXTINGUISHER_ID, 4);
        loadItems(vo, parts);


        var eqms = Map.of(
            EquipmentType.BAG.getResourceID(), 10,
            EquipmentType.EVA_SUIT.getResourceID(), 4
        );
        loadEquipmentInVehicle(v, eqms);

        var manifest = MissionHelper.createUnloadingManifest(v);
        assertNotNull(manifest, "The supply manifest should not be null.");

        for(var a : amounts.entrySet()) {
            assertEquals(a.getValue(), manifest.getAmounts(false).get(a.getKey()), 0.1D, "The manifest should contain the correct amount for " + a.getKey());
        }
        for(var p : parts.entrySet()) {
            assertEquals(p.getValue(), manifest.getItems(false).get(p.getKey()), "The manifest should contain the correct quantity for " + p.getKey());
        }
        for(var e : eqms.entrySet()) {
            assertEquals(e.getValue(), manifest.getEquipment(false).get(e.getKey()), "The manifest should contain the correct quantity for " + e.getKey());
        }
    }
}
