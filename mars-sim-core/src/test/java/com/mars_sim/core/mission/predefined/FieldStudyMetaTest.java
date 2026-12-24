package com.mars_sim.core.mission.predefined;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.mars_sim.core.MarsSimContext;
import com.mars_sim.core.equipment.EquipmentType;
import com.mars_sim.core.map.location.Direction;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.mission.CreateParameters;
import com.mars_sim.core.mission.MissionCreationException;
import com.mars_sim.core.mission.MissionTestHelper;
import com.mars_sim.core.mission.MissionVehicleProject;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.person.ai.job.util.JobType;
import com.mars_sim.core.person.ai.mission.VehicleMission;
import com.mars_sim.core.science.ScienceType;
import com.mars_sim.core.science.ScientificStudy;
import com.mars_sim.core.science.StudyStatus;
import com.mars_sim.core.test.MarsSimUnitTest;
import com.mars_sim.core.tool.RandomUtil;

class FieldStudyMetaTest extends MarsSimUnitTest {
    
    @Test
    void testConstructFullySpecified() {
        var mt = FieldStudyMeta.createBiology();

        var s = buildSettlement("Test");
        var site = s.getCoordinates().getNewLocation(new Direction(0), 10);
        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BAG, 10, EXPLORER_ROVER);

        ScientificStudy study = createStudy(getContext(), crew.leader(), ScienceType.ASTROBIOLOGY, true);
        var m = (MissionVehicleProject) mt.constructInstance(crew, new CreateParameters(), study, site);

        assertNotNull(m, "Field Study mission instance should not be null");
        assertFalse(m.isDone(), "Field Study mission should not be done upon construction");
        var waypoints = m.getNavpoints();
        assertEquals(2, waypoints.size(), "Mission should have waypoints for study site plus the settlement");
        assertEquals(site, waypoints.get(0).getCoordinates(), "First waypoint should be the study site coordinates");
   
        // Back home
        assertEquals(s.getCoordinates(), waypoints.get(waypoints.size() - 1).getCoordinates(), "Last waypoint should be the settlement coordinates");
    
        // Check the collect steps
        var steps = m.getSteps();
        assertEquals(FieldStudyStep.class, steps.get(3).getClass(), "Fourth step should be a FieldStudyStep");
    }

    static ScientificStudy createStudy(MarsSimContext context, Person leader, ScienceType science, boolean active) {
        var study = context.getSim().getScientificStudyManager().createScientificStudy(leader, science, 1);

        if (active) {
            // Activate the study if it should be active
            study.addProposalWorkTime(study.getTotalProposalWorkTimeRequired() + 1);
            study.timePassing(context.createPulse(1000));

            // Advance through Invite stage
            study.timePassing(context.createPulse(1000));
            assertEquals(StudyStatus.RESEARCH_PHASE, study.getPhase(), "Study should be ready for Mission");
        }
        return study;
    }

    
    @Test
    void testConstructSearchWrongType() {
        var mt = FieldStudyMeta.createBiology();

        var s = buildSettlement("Test");

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BAG, 10, EXPLORER_ROVER);
        createStudy(getContext(), crew.leader(), ScienceType.COMPUTING, false);

        assertThrows(MissionCreationException.class, () -> mt.constructInstance(crew, new CreateParameters()));
    }


    @Test
    void testConstructSearchWrongPhase() {
        var mt = FieldStudyMeta.createBiology();

        var s = buildSettlement("Test");

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BAG, 10, EXPLORER_ROVER);
        createStudy(getContext(), crew.leader(), ScienceType.ASTROBIOLOGY, false);

        assertThrows(MissionCreationException.class, () -> mt.constructInstance(crew, new CreateParameters()));
    }

    @Test
    void testConstructSearch() throws MissionCreationException {
        var mt = FieldStudyMeta.createBiology();

        var s = buildSettlement("Test");

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BAG, 10, EXPLORER_ROVER);
        createStudy(getContext(), crew.leader(), ScienceType.ASTROBIOLOGY, true);

        var m = (VehicleMission) mt.constructInstance(crew, new CreateParameters());

        assertNotNull(m, "Field Study mission instance should not be null");
        assertFalse(m.isDone(), "Field Study mission should not be done upon construction");
        var waypoints = m.getNavpoints();
        assertEquals(2, waypoints.size(), "Field Study mission should have waypoints for each site plus the settlement");
    }

    static Stream<FieldStudyMeta> fieldStudyMetaSubclasses() {
        return Stream.of(
            FieldStudyMeta.createAreology(),
            FieldStudyMeta.createBiology(),
            FieldStudyMeta.createMeteorology()
        );
    }
    
    @ParameterizedTest(name= "Test science of worker in {0}")
    @MethodSource("fieldStudyMetaSubclasses")
    void testGetWorkerSuitability(FieldStudyMeta meta) {
        var s = buildSettlement("test");
        var b = buildAccommodation(s.getBuildingManager(), LocalPosition.DEFAULT_POSITION, 0);
        var n = buildPerson("normal", s, JobType.CHEF, b, null);
        var w = buildPerson("worker", s, JobType.CHEF, b, null);

        w.getResearchStudy().addScientificAchievement(200, meta.getScienceType());

        var nScore = meta.getWorkerSuitability(n);
        var wScore = meta.getWorkerSuitability(w);

        assertTrue(wScore > nScore, "Worker suitability score for worker should be higher than normal");
    }
 
    @ParameterizedTest(name= "Test science of worker in {0}")
    @MethodSource("fieldStudyMetaSubclasses")
    void testProbability(FieldStudyMeta meta) {
        var mt = meta;

        var s = buildSettlement("Test", true);

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BAG, 10, EXPLORER_ROVER);
        var researcher = crew.leader();
        
        createStudy(getContext(), researcher, mt.getScienceType(), true);
        var job = RandomUtil.getARandSet(mt.getPreferredLeaderJob());
        researcher.setJob(job, "Test");

        var probability = mt.getProbability(researcher);

        assertNotNull(probability, "Probability should not be null");
        assertTrue(probability.getScore() > 0, "Probability should have a score");
    }

     
    @ParameterizedTest(name= "Test science of worker in {0}")
    @MethodSource("fieldStudyMetaSubclasses")
    void testProbabilityCollab(FieldStudyMeta meta) {
        var mt = meta;

        var s = buildSettlement("Test", true);

        var crew = MissionTestHelper.buildEVACrew(getContext(), s, 1, false, EquipmentType.BAG, 10, EXPLORER_ROVER);
        var researcher = crew.leader();
        
        var st = createStudy(getContext(), researcher, mt.getScienceType(), true);
        
        var job = RandomUtil.getARandSet(mt.getPreferredLeaderJob());
        var collaborator = buildPerson("collaborator", s, job, null, null);
        st.addCollaborativeResearcher(collaborator, mt.getScienceType());

        var probability = mt.getProbability(collaborator);

        assertNotNull(probability, "Probability should not be null");
        assertTrue(probability.getScore() > 0, "Probability should have a score");
    }
}