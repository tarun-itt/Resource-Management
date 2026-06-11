package com.prm.application.service;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.CreateAllocationRequest;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Employee;
import com.prm.domain.model.Project;
import com.prm.domain.model.enums.EmployeeStatus;
import com.prm.domain.model.enums.ProjectHealth;
import com.prm.domain.model.enums.ProjectStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.EmployeeRepository;
import com.prm.domain.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AllocationService}.
 *
 * Tests the core business rules without touching the database:
 *   - 100% utilisation cap enforcement
 *   - Inactive employee rejection
 *   - Non-allocatable project status rejection
 *   - Invalid date range rejection
 */
@ExtendWith(MockitoExtension.class)
class AllocationServiceTest {

    @Mock AllocationRepository allocationRepository;
    @Mock EmployeeRepository   employeeRepository;
    @Mock ProjectRepository    projectRepository;

    @InjectMocks AllocationService allocationService;

    // ── Shared fixture objects ─────────────────────────────────────────────

    private static final Integer EMP_ID  = 10;
    private static final Integer PROJ_ID = 20;

    private Employee activeEmployee;
    private Project  activeProject;

    @BeforeEach
    void setUpFixtures() {
        activeEmployee = new Employee(
                EMP_ID, 1, 5,
                "Alice Dev", "alice@test.local",
                "Engineering", "Java Developer",
                EmployeeStatus.BENCH, true);

        activeProject = new Project(
                PROJ_ID, 5,
                "Alpha", "test project",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                ProjectStatus.ACTIVE, ProjectHealth.ON_TRACK, 100);
    }

    // ── Happy path ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Successful allocation")
    class SuccessfulAllocation {

        @Test
        @DisplayName("Creates allocation when utilisation headroom is available")
        void createAllocation_happyPath() {
            // 30% already used, new request is 50% → total 80% → OK
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));
            when(allocationRepository.calculateOverlappingUtilisation(
                    eq(EMP_ID), any(), any())).thenReturn(30);

            Allocation saved = new Allocation(1, EMP_ID, PROJ_ID, 50,
                    LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31), true);
            when(allocationRepository.save(any())).thenReturn(saved);
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));

            CreateAllocationRequest request = buildRequest(50,
                    LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31));

            AllocationResponse result = allocationService.createAllocation(request);

            assertThat(result).isNotNull();
            assertThat(result.getUtilisationPercentage()).isEqualTo(50);
            verify(allocationRepository).save(any(Allocation.class));
        }

        @Test
        @DisplayName("Creates allocation at exactly 100% total (boundary)")
        void createAllocation_exactly100Percent() {
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));
            when(allocationRepository.calculateOverlappingUtilisation(
                    eq(EMP_ID), any(), any())).thenReturn(0);

            Allocation saved = new Allocation(1, EMP_ID, PROJ_ID, 100,
                    LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31), true);
            when(allocationRepository.save(any())).thenReturn(saved);
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));

            CreateAllocationRequest request = buildRequest(100,
                    LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31));

            AllocationResponse result = allocationService.createAllocation(request);

            assertThat(result.getUtilisationPercentage()).isEqualTo(100);
        }
    }

    // ── Rule 4: 100% utilisation cap ──────────────────────────────────────

    @Nested
    @DisplayName("Utilisation cap enforcement (Rule 4)")
    class UtilisationCapEnforcement {

        @Test
        @DisplayName("Rejects allocation when it would push employee over 100%")
        void createAllocation_rejectsWhenOver100Percent() {
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));
            // Employee already at 80% → requesting 50% → 130% total
            when(allocationRepository.calculateOverlappingUtilisation(
                    eq(EMP_ID), any(), any())).thenReturn(80);

            CreateAllocationRequest request = buildRequest(50,
                    LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31));

            assertThatThrownBy(() -> allocationService.createAllocation(request))
                    .isInstanceOf(BusinessRuleViolationException.class)
                    .hasMessageContaining("100%")
                    .extracting(ex -> ((BusinessRuleViolationException) ex).getRuleCode())
                    .isEqualTo("UTILISATION_EXCEEDED");

            verify(allocationRepository, never()).save(any());
        }

        @Test
        @DisplayName("Rejects allocation that would hit exactly 101%")
        void createAllocation_rejectsAt101Percent() {
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));
            when(allocationRepository.calculateOverlappingUtilisation(
                    eq(EMP_ID), any(), any())).thenReturn(100);

            CreateAllocationRequest request = buildRequest(1,
                    LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31));

            assertThatThrownBy(() -> allocationService.createAllocation(request))
                    .isInstanceOf(BusinessRuleViolationException.class)
                    .extracting(ex -> ((BusinessRuleViolationException) ex).getRuleCode())
                    .isEqualTo("UTILISATION_EXCEEDED");
        }
    }

    // ── Rule 1: Employee must be active ───────────────────────────────────

    @Nested
    @DisplayName("Employee validation (Rule 1)")
    class EmployeeValidation {

        @Test
        @DisplayName("Rejects allocation for inactive employee")
        void createAllocation_rejectsInactiveEmployee() {
            activeEmployee.setActive(false);
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));

            CreateAllocationRequest request = buildRequest(50,
                    LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31));

            assertThatThrownBy(() -> allocationService.createAllocation(request))
                    .isInstanceOf(BusinessRuleViolationException.class)
                    .extracting(ex -> ((BusinessRuleViolationException) ex).getRuleCode())
                    .isEqualTo("EMPLOYEE_INACTIVE");
        }

        @Test
        @DisplayName("Throws ResourceNotFoundException for unknown employee ID")
        void createAllocation_unknownEmployee() {
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> allocationService.createAllocation(
                    buildRequest(50, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31))))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ── Rule 2: Project must be allocatable ───────────────────────────────

    @Nested
    @DisplayName("Project status validation (Rule 2)")
    class ProjectStatusValidation {

        @Test
        @DisplayName("Rejects allocation for ON_HOLD project")
        void createAllocation_rejectsOnHoldProject() {
            activeProject.setStatus(ProjectStatus.ON_HOLD);
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));

            assertThatThrownBy(() -> allocationService.createAllocation(
                    buildRequest(50, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31))))
                    .isInstanceOf(BusinessRuleViolationException.class)
                    .extracting(ex -> ((BusinessRuleViolationException) ex).getRuleCode())
                    .isEqualTo("PROJECT_NOT_ALLOCATABLE");
        }

        @Test
        @DisplayName("Rejects allocation for COMPLETED project")
        void createAllocation_rejectsCompletedProject() {
            activeProject.setStatus(ProjectStatus.COMPLETED);
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));

            assertThatThrownBy(() -> allocationService.createAllocation(
                    buildRequest(50, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31))))
                    .isInstanceOf(BusinessRuleViolationException.class)
                    .extracting(ex -> ((BusinessRuleViolationException) ex).getRuleCode())
                    .isEqualTo("PROJECT_NOT_ALLOCATABLE");
        }

        @Test
        @DisplayName("Allows allocation for PLANNED project")
        void createAllocation_allowsPlannedProject() {
            activeProject.setStatus(ProjectStatus.PLANNED);
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));
            when(allocationRepository.calculateOverlappingUtilisation(any(), any(), any())).thenReturn(0);

            Allocation saved = new Allocation(1, EMP_ID, PROJ_ID, 50,
                    LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31), true);
            when(allocationRepository.save(any())).thenReturn(saved);
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));

            assertThat(allocationService.createAllocation(
                    buildRequest(50, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 12, 31))))
                    .isNotNull();
        }
    }

    // ── Rule 3: Date range validation ─────────────────────────────────────

    @Nested
    @DisplayName("Date range validation (Rule 3)")
    class DateRangeValidation {

        @Test
        @DisplayName("Rejects allocation where fromDate equals toDate")
        void createAllocation_fromDateEqualsToDate() {
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));

            LocalDate same = LocalDate.of(2026, 6, 1);
            assertThatThrownBy(() -> allocationService.createAllocation(buildRequest(50, same, same)))
                    .isInstanceOf(BusinessRuleViolationException.class)
                    .extracting(ex -> ((BusinessRuleViolationException) ex).getRuleCode())
                    .isEqualTo("INVALID_DATE_RANGE");
        }

        @Test
        @DisplayName("Rejects allocation where fromDate is after toDate")
        void createAllocation_fromDateAfterToDate() {
            when(employeeRepository.findById(EMP_ID)).thenReturn(Optional.of(activeEmployee));
            when(projectRepository.findById(PROJ_ID)).thenReturn(Optional.of(activeProject));

            assertThatThrownBy(() -> allocationService.createAllocation(
                    buildRequest(50, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 6, 1))))
                    .isInstanceOf(BusinessRuleViolationException.class)
                    .extracting(ex -> ((BusinessRuleViolationException) ex).getRuleCode())
                    .isEqualTo("INVALID_DATE_RANGE");
        }
    }

    // ── End allocation ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("End allocation")
    class EndAllocation {

        @Test
        @DisplayName("Successfully ends an active allocation")
        void endAllocation_success() {
            Allocation active = new Allocation(1, EMP_ID, PROJ_ID, 50,
                    LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), true);
            when(allocationRepository.findById(1)).thenReturn(Optional.of(active));
            when(allocationRepository.save(any())).thenReturn(active);

            allocationService.endAllocation(1);

            assertThat(active.isActive()).isFalse();
            verify(allocationRepository).save(active);
        }

        @Test
        @DisplayName("Throws when trying to end an already-ended allocation")
        void endAllocation_alreadyEnded() {
            Allocation inactive = new Allocation(1, EMP_ID, PROJ_ID, 50,
                    LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), false);
            when(allocationRepository.findById(1)).thenReturn(Optional.of(inactive));

            assertThatThrownBy(() -> allocationService.endAllocation(1))
                    .isInstanceOf(BusinessRuleViolationException.class)
                    .extracting(ex -> ((BusinessRuleViolationException) ex).getRuleCode())
                    .isEqualTo("ALLOCATION_ALREADY_ENDED");
        }
    }

    // ── Helper ─────────────────────────────────────────────────────────────

    private CreateAllocationRequest buildRequest(int utilPct, LocalDate from, LocalDate to) {
        CreateAllocationRequest r = new CreateAllocationRequest();
        r.setEmployeeId(EMP_ID);
        r.setProjectId(PROJ_ID);
        r.setUtilisationPercentage(utilPct);
        r.setFromDate(from);
        r.setToDate(to);
        return r;
    }
}
