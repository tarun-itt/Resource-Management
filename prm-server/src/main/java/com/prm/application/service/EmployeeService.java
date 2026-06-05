package com.prm.application.service;

import com.prm.application.dto.AssignManagerRequest;
import com.prm.application.dto.AssignSkillRequest;
import com.prm.application.dto.UpdateEmployeeRequest;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.DuplicateResourceException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Employee;
import com.prm.domain.model.EmployeeSkill;
import com.prm.domain.model.Skill;
import com.prm.domain.model.User;
import com.prm.domain.model.enums.ProficiencyLevel;
import com.prm.domain.model.enums.UserRole;
import com.prm.domain.repository.EmployeeRepository;
import com.prm.domain.repository.EmployeeSkillRepository;
import com.prm.domain.repository.SkillRepository;
import com.prm.domain.repository.UserRepository;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Business logic for employee profile and skill management (Admin role).
 * Covers Screens 3.1.1 — 3.1.4 from the BRD.
 */
@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeSkillRepository employeeSkillRepository;
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;

    public EmployeeService(EmployeeRepository employeeRepository,
                           EmployeeSkillRepository employeeSkillRepository,
                           SkillRepository skillRepository,
                           UserRepository userRepository) {
        this.employeeRepository = employeeRepository;
        this.employeeSkillRepository = employeeSkillRepository;
        this.skillRepository = skillRepository;
        this.userRepository = userRepository;
    }

    /**
     * List all employees (optionally filtered by status or department).
     */
    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    /**
     * List all active employees (not deactivated).
     */
    public List<Employee> getActiveEmployees() {
        return employeeRepository.findAllActive();
    }

    /**
     * Get a single employee by ID.
     */
    public Employee getEmployeeById(Integer employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));
    }

    /**
     * Get the employee profile linked to a specific user account.
     */
    public Employee getEmployeeByUserId(Integer userId) {
        return employeeRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee profile", "userId=" + userId));
    }

    /**
     * Update editable fields on an employee profile.
     * Only non-null fields in the request are applied.
     */
    public Employee updateEmployee(Integer employeeId, UpdateEmployeeRequest request) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            employee.setFullName(request.getFullName());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            employee.setEmail(request.getEmail());
        }
        if (request.getDepartment() != null && !request.getDepartment().isBlank()) {
            employee.setDepartment(request.getDepartment());
        }
        if (request.getDesignation() != null && !request.getDesignation().isBlank()) {
            employee.setDesignation(request.getDesignation());
        }

        return employeeRepository.save(employee);
    }

    /**
     * Deactivate an employee profile (soft delete).
     */
    public void deactivateEmployee(Integer employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));
        if (!employee.isActive()) {
            throw new BusinessRuleViolationException("ALREADY_INACTIVE",
                    "Employee is already inactive");
        }
        employee.setActive(false);
        employeeRepository.save(employee);
    }

    /**
     * Assign a manager to an employee (Admin action — Screen 3.1.4).
     * Validates that the manager user exists and has the MANAGER role.
     */
    public Employee assignManager(Integer employeeId, AssignManagerRequest request) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));

        User managerUser = userRepository.findById(request.getManagerUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User", String.valueOf(request.getManagerUserId())));

        if (managerUser.getRole() != UserRole.MANAGER) {
            throw new BusinessRuleViolationException("INVALID_MANAGER_ROLE",
                    "The selected user does not have the MANAGER role");
        }

        employee.setManagerId(request.getManagerUserId());
        return employeeRepository.save(employee);
    }

    // ── Skill Management ─────────────────────────────────────────────

    /**
     * Get all skills for an employee.
     */
    public List<EmployeeSkill> getEmployeeSkills(Integer employeeId) {
        // Ensure the employee exists first
        employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));
        return employeeSkillRepository.findByEmployeeId(employeeId);
    }

    /**
     * Add a skill to an employee's profile or update proficiency if it already exists.
     * The skill is auto-created in the skills catalogue if it doesn't exist yet.
     */
    public EmployeeSkill assignOrUpdateSkill(Integer employeeId, AssignSkillRequest request) {
        // Validate employee exists
        employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));

        ProficiencyLevel level;
        try {
            level = ProficiencyLevel.valueOf(request.getProficiencyLevel().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleViolationException("INVALID_PROFICIENCY",
                    "Proficiency level must be one of: BEGINNER, INTERMEDIATE, ADVANCED");
        }

        // Find or create the skill in the global catalogue
        Skill skill = skillRepository.findByName(request.getSkillName())
                .orElseGet(() -> {
                    Skill newSkill = new Skill();
                    newSkill.setName(request.getSkillName());
                    // Default category — admin can change in skills catalogue later
                    newSkill.setCategory(com.prm.domain.model.enums.SkillCategory.OTHER);
                    return skillRepository.save(newSkill);
                });

        // If duplicate, update proficiency rather than reject
        if (employeeSkillRepository.existsByEmployeeIdAndSkillId(employeeId, skill.getSkillId())) {
            employeeSkillRepository.deleteByEmployeeIdAndSkillId(employeeId, skill.getSkillId());
        }

        EmployeeSkill employeeSkill = new EmployeeSkill();
        employeeSkill.setEmployeeId(employeeId);
        employeeSkill.setSkillId(skill.getSkillId());
        employeeSkill.setSkillName(skill.getName());
        employeeSkill.setSkillCategory(skill.getCategory().name());
        employeeSkill.setProficiencyLevel(level);

        return employeeSkillRepository.save(employeeSkill);
    }

    /**
     * Remove a specific skill from an employee's profile.
     */
    public void removeSkill(Integer employeeId, Integer skillId) {
        // Validate employee exists
        employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));

        if (!employeeSkillRepository.existsByEmployeeIdAndSkillId(employeeId, skillId)) {
            throw new ResourceNotFoundException("Skill assignment",
                    "employeeId=" + employeeId + ", skillId=" + skillId);
        }

        employeeSkillRepository.deleteByEmployeeIdAndSkillId(employeeId, skillId);
    }
}
