package com.prm.application.service;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.ManagerProjectDetailResponse;
import com.prm.domain.exception.LlmException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Resource;
import com.prm.domain.model.UserSkill;
import com.prm.domain.model.enums.ResourceStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.ResourceRepository;
import com.prm.domain.repository.UserSkillRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AiService}.
 *
 * Verifies:
 *   - skillMatch builds a prompt containing company-wide bench + bandwidth resources
 *   - skillMatch includes project context when projectId is supplied
 *   - skillMatch returns graceful fallback when LLM throws LlmException
 *   - riskSummary builds a prompt containing milestone, allocation and risk data
 *   - riskSummary returns graceful fallback when LLM throws LlmException
 */
@ExtendWith(MockitoExtension.class)
class AiServiceTest {

    @Mock LlmService              llmService;
    @Mock ManagerProjectService   projectService;
    @Mock ResourceRepository      employeeRepository;
    @Mock UserSkillRepository employeeSkillRepository;
    @Mock AllocationRepository    allocationRepository;

    @InjectMocks AiService aiService;

    // ── Shared fixtures ────────────────────────────────────────────────────

    private static final Integer MANAGER_ID = 1;
    private static final Integer PROJECT_ID = 10;
    private static final String  LLM_RESULT = "AI generated result";

    private Resource benchEmp;
    private Resource allocatedEmp;

    @BeforeEach
    void setUp() {
        benchEmp = new Resource(2, MANAGER_ID, "Alice Bench", "alice@test.local",
                "Engineering", "Developer", ResourceStatus.BENCH, true);

        allocatedEmp = new Resource(3, MANAGER_ID, "Bob Active", "bob@test.local",
                "QA", "Tester", ResourceStatus.ALLOCATED, true);
    }

    // ── skillMatch ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("skillMatch")
    class SkillMatchTests {

        @Test
        @DisplayName("includes bench employee in prompt")
        void includesBenchEmployee() {
            when(employeeRepository.findByStatus(ResourceStatus.BENCH))
                    .thenReturn(List.of(benchEmp));
            when(employeeRepository.findByStatus(ResourceStatus.ALLOCATED))
                    .thenReturn(List.of());
            when(employeeSkillRepository.findByUserId(benchEmp.getUserId()))
                    .thenReturn(List.of(skill("Java"), skill("Spring")));
            when(employeeRepository.findById(MANAGER_ID))
                    .thenReturn(Optional.of(benchEmp));
            when(llmService.generateContent(anyString())).thenReturn(LLM_RESULT);

            String result = aiService.skillMatch(MANAGER_ID, "need a Java developer", null);

            assertThat(result).isEqualTo(LLM_RESULT);
            ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
            verify(llmService).generateContent(promptCaptor.capture());
            String prompt = promptCaptor.getValue();
            assertThat(prompt).contains("Alice Bench");
            assertThat(prompt).contains("Java");
            assertThat(prompt).contains("BENCH");
        }

        @Test
        @DisplayName("includes allocated employee with spare bandwidth in prompt")
        void includesAllocatedEmployeeWithBandwidth() {
            when(employeeRepository.findByStatus(ResourceStatus.BENCH))
                    .thenReturn(List.of());
            when(employeeRepository.findByStatus(ResourceStatus.ALLOCATED))
                    .thenReturn(List.of(allocatedEmp));
            when(allocationRepository.calculateOverlappingUtilisation(
                    eq(allocatedEmp.getUserId()), any(LocalDate.class), any(LocalDate.class)))
                    .thenReturn(50);
            when(employeeRepository.findById(MANAGER_ID))
                    .thenReturn(Optional.of(benchEmp));
            when(llmService.generateContent(anyString())).thenReturn(LLM_RESULT);

            String result = aiService.skillMatch(MANAGER_ID, "need a tester", null);

            ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
            verify(llmService).generateContent(captor.capture());
            assertThat(captor.getValue())
                    .contains("Bob Active")
                    .contains("50%")
                    .contains("WITH BANDWIDTH");
            assertThat(result).isEqualTo(LLM_RESULT);
        }

        @Test
        @DisplayName("excludes allocated employee at 100% utilisation from prompt")
        void excludesFullyAllocatedEmployee() {
            when(employeeRepository.findByStatus(ResourceStatus.BENCH))
                    .thenReturn(List.of());
            when(employeeRepository.findByStatus(ResourceStatus.ALLOCATED))
                    .thenReturn(List.of(allocatedEmp));
            when(allocationRepository.calculateOverlappingUtilisation(
                    eq(allocatedEmp.getUserId()), any(LocalDate.class), any(LocalDate.class)))
                    .thenReturn(100);
            when(llmService.generateContent(anyString())).thenReturn(LLM_RESULT);

            aiService.skillMatch(MANAGER_ID, "need a tester", null);

            ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
            verify(llmService).generateContent(captor.capture());
            assertThat(captor.getValue()).doesNotContain("Bob Active");
        }

        @Test
        @DisplayName("adds project context to prompt when projectId is provided")
        void addsProjectContextWhenProjectIdProvided() {
            when(employeeRepository.findByStatus(ResourceStatus.BENCH)).thenReturn(List.of());
            when(employeeRepository.findByStatus(ResourceStatus.ALLOCATED)).thenReturn(List.of());

            ManagerProjectDetailResponse detail = buildProjectDetail("Alpha Project", "ACTIVE");
            when(projectService.getProjectDetail(PROJECT_ID, MANAGER_ID)).thenReturn(detail);
            when(llmService.generateContent(anyString())).thenReturn(LLM_RESULT);

            aiService.skillMatch(MANAGER_ID, "need a developer", PROJECT_ID);

            ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
            verify(llmService).generateContent(captor.capture());
            assertThat(captor.getValue()).contains("Alpha Project");
        }

        @Test
        @DisplayName("omits project context when project lookup fails")
        void omitsProjectContextOnLookupError() {
            when(employeeRepository.findByStatus(ResourceStatus.BENCH)).thenReturn(List.of());
            when(employeeRepository.findByStatus(ResourceStatus.ALLOCATED)).thenReturn(List.of());
            when(projectService.getProjectDetail(PROJECT_ID, MANAGER_ID))
                    .thenThrow(new ResourceNotFoundException("Project", String.valueOf(PROJECT_ID)));
            when(llmService.generateContent(anyString())).thenReturn(LLM_RESULT);

            String result = aiService.skillMatch(MANAGER_ID, "need a developer", PROJECT_ID);

            assertThat(result).isEqualTo(LLM_RESULT);
            ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
            verify(llmService).generateContent(captor.capture());
            assertThat(captor.getValue()).doesNotContain("Project being staffed");
        }

        @Test
        @DisplayName("returns graceful fallback message when LLM throws LlmException")
        void returnsFallbackOnLlmException() {
            when(employeeRepository.findByStatus(ResourceStatus.BENCH)).thenReturn(List.of());
            when(employeeRepository.findByStatus(ResourceStatus.ALLOCATED)).thenReturn(List.of());
            when(llmService.generateContent(anyString()))
                    .thenThrow(new LlmException("API key missing"));

            String result = aiService.skillMatch(MANAGER_ID, "need a developer", null);

            assertThat(result).isEqualTo(AiService.SKILL_MATCH_FALLBACK);
        }
    }

    // ── riskSummary ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("riskSummary")
    class RiskSummaryTests {

        @Test
        @DisplayName("builds prompt with project name, milestones, allocations and risk flags")
        void buildsPromptWithAllProjectData() {
            ManagerProjectDetailResponse detail = buildProjectDetail("Beta Project", "AT_RISK");
            detail.setRiskFlags(List.of("No allocations", "Overdue milestone"));
            detail.setAllocations(List.of(buildAllocation("Charlie", 80)));

            when(projectService.getProjectDetail(PROJECT_ID, MANAGER_ID)).thenReturn(detail);
            when(llmService.generateContent(anyString())).thenReturn(LLM_RESULT);

            String result = aiService.riskSummary(MANAGER_ID, PROJECT_ID);

            assertThat(result).isEqualTo(LLM_RESULT);
            ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
            verify(llmService).generateContent(captor.capture());
            String prompt = captor.getValue();
            assertThat(prompt)
                    .contains("Beta Project")
                    .contains("AT_RISK")
                    .contains("No allocations")
                    .contains("Overdue milestone")
                    .contains("Charlie");
        }

        @Test
        @DisplayName("returns graceful fallback message when LLM throws LlmException")
        void returnsFallbackOnLlmException() {
            when(projectService.getProjectDetail(PROJECT_ID, MANAGER_ID))
                    .thenReturn(buildProjectDetail("Gamma", "ACTIVE"));
            when(llmService.generateContent(anyString()))
                    .thenThrow(new LlmException("Rate limit exceeded"));

            String result = aiService.riskSummary(MANAGER_ID, PROJECT_ID);

            assertThat(result).isEqualTo(AiService.RISK_SUMMARY_FALLBACK);
        }

        @Test
        @DisplayName("propagates ResourceNotFoundException when project is not found")
        void propagatesNotFoundWhenProjectMissing() {
            when(projectService.getProjectDetail(PROJECT_ID, MANAGER_ID))
                    .thenThrow(new ResourceNotFoundException("Project", String.valueOf(PROJECT_ID)));

            org.junit.jupiter.api.Assertions.assertThrows(
                    ResourceNotFoundException.class,
                    () -> aiService.riskSummary(MANAGER_ID, PROJECT_ID));
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private UserSkill skill(String name) {
        UserSkill s = new UserSkill();
        s.setSkillName(name);
        return s;
    }

    private ManagerProjectDetailResponse buildProjectDetail(String name, String status) {
        ManagerProjectDetailResponse d = new ManagerProjectDetailResponse();
        d.setProjectId(PROJECT_ID);
        d.setName(name);
        d.setStatus(status);
        d.setHealth("ON_TRACK");
        d.setSpDone(10);
        d.setTotalStoryPoints(50);
        d.setMilestones(List.of());
        d.setAllocations(List.of());
        d.setRiskFlags(List.of());
        return d;
    }

    private AllocationResponse buildAllocation(String employeeName, int utilisation) {
        AllocationResponse a = new AllocationResponse();
        a.setEmployeeName(employeeName);
        a.setUtilisationPercentage(utilisation);
        return a;
    }
}
