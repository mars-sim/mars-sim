package com.mars_sim.core.mission.predefined;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.ai.mission.MissionType;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resource.SuppliesManifest;
import com.mars_sim.core.science.ScienceType;
import com.mars_sim.core.test.MarsSimUnitTest;

class FieldStudyStepTest extends MarsSimUnitTest {
    
    @Test 
    void testBiologyFieldStudyStep() {

        var s = buildSettlement("Test");

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BARREL, 10, EXPLORER_ROVER);

        var p = new MissionVehicleProject("Test", MissionType.BIOLOGY, 0, crew);

        var study = FieldStudyMetaTest.createStudy(this.getContext(), crew.leader(), ScienceType.ASTROBIOLOGY, true);
        var step = new FieldStudyStep(p, study, 200);

        SuppliesManifest manifest = new SuppliesManifest();
        step.getRequiredResources(manifest, true);
        
        // Biology study needs nop special equipment
        var eqm = manifest.getEquipment(true);
        assertEquals(1, eqm.size(), "Equipment manifest should contain exactly one type of equipment");
        assertEquals(2, eqm.get(EquipmentType.EVA_SUIT.getResourceID()), "EVA Suits");

        var res = manifest.getAmounts(true);
        assertTrue(res.get(ResourceUtil.OXYGEN_ID) > 0, "Resource manifest should contain oxygen");
        assertTrue(res.get(ResourceUtil.WATER_ID) > 0, "Resource manifest should contain water");
        assertTrue(res.get(ResourceUtil.FOOD_ID) > 0, "Resource manifest should contain food");
    }

    @Test 
    void testMeteorologyFieldStudyStep() {

        var s = buildSettlement("Test");

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BARREL, 10, EXPLORER_ROVER);

        var p = new MissionVehicleProject("Test", MissionType.METEOROLOGY, 0, crew);

        var study = FieldStudyMetaTest.createStudy(this.getContext(), crew.leader(), ScienceType.METEOROLOGY, true);
        var step = new FieldStudyStep(p, study, 200);

        SuppliesManifest manifest = new SuppliesManifest();
        step.getRequiredResources(manifest, true);
        
        // Meteorology study needs specimen boxes
        var eqm = manifest.getEquipment(true);
        assertEquals(2, eqm.size(), "Equipment manifest should contain exactly two types of equipment");
        assertEquals(2, eqm.get(EquipmentType.EVA_SUIT.getResourceID()), "EVA Suits");
        assertEquals(8, eqm.get(EquipmentType.SPECIMEN_BOX.getResourceID()), "Specimen");

        var res = manifest.getAmounts(true);
        assertTrue(res.get(ResourceUtil.OXYGEN_ID) > 0, "Resource manifest should contain oxygen");
        assertTrue(res.get(ResourceUtil.WATER_ID) > 0, "Resource manifest should contain water");
        assertTrue(res.get(ResourceUtil.FOOD_ID) > 0, "Resource manifest should contain food");
    }
}