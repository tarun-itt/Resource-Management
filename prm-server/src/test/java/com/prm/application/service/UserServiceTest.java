package com.prm.application.service;

import com.prm.application.dto.CreateUserRequest;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.DuplicateResourceException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Resource;
import com.prm.domain.model.User;
import com.prm.domain.model.enums.ResourceStatus;
import com.prm.domain.model.enums.UserRole;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.ResourceRepository;
import com.prm.domain.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("UserService")
class UserServiceTest {

	@Mock private UserRepository userRepository;
	@Mock private ResourceRepository employeeRepository;
	@Mock private AllocationRepository allocationRepository;
	@Mock private PasswordEncoder passwordEncoder;

	@InjectMocks private UserService service;

	private static final int USER_ID = 5;
	private static final int ADMIN_ID = 1;

	private User existingUser;

	@BeforeEach
	void setUp() {
		existingUser = new User();
		existingUser.setUserId(USER_ID);
		existingUser.setUsername("jdoe");
		existingUser.setEmail("jdoe@example.com");
		existingUser.setFullName("Jane Doe");
		existingUser.setRole(UserRole.EMPLOYEE);
		existingUser.setActive(true);
		existingUser.setPasswordExpiresAt(LocalDateTime.now().plusYears(1));

		when(passwordEncoder.encode(anyString())).thenReturn("$2a$hashed");
	}

	// ── createUser() ─────────────────────────────────────────────────────

	@Nested
	@DisplayName("createUser()")
	class CreateUser {

		@Test
		@DisplayName("creates user and resource profile for EMPLOYEE role")
		void createsUserAndProfileForEmployee() {
			when(userRepository.existsByUsername("newuser")).thenReturn(false);
			when(userRepository.existsByEmail("new@test.com")).thenReturn(false);
			when(userRepository.save(any())).thenAnswer(inv -> {
				User u = inv.getArgument(0);
				u.setUserId(10);
				return u;
			});

			CreateUserRequest req = new CreateUserRequest();
			req.setUsername("newuser");
			req.setEmail("new@test.com");
			req.setFullName("New User");
			req.setRole("EMPLOYEE");
			req.setTemporaryPassword("Temp1234!");

			service.createUser(req);

			verify(userRepository).save(any(User.class));
			verify(employeeRepository).save(any(Resource.class));
		}

		@Test
		@DisplayName("creates resource profile for MANAGER role too")
		void createsProfileForManager() {
			when(userRepository.existsByUsername("mgr1")).thenReturn(false);
			when(userRepository.existsByEmail("mgr@test.com")).thenReturn(false);
			when(userRepository.save(any())).thenAnswer(inv -> { ((User)inv.getArgument(0)).setUserId(11); return inv.getArgument(0); });

			CreateUserRequest req = new CreateUserRequest();
			req.setUsername("mgr1");
			req.setEmail("mgr@test.com");
			req.setFullName("Manager One");
			req.setRole("MANAGER");
			req.setTemporaryPassword("Temp1234!");

			service.createUser(req);

			verify(employeeRepository).save(any(Resource.class));
		}

		@Test
		@DisplayName("does NOT create resource profile for ADMIN role")
		void doesNotCreateProfileForAdmin() {
			when(userRepository.existsByUsername("admin1")).thenReturn(false);
			when(userRepository.existsByEmail("admin@test.com")).thenReturn(false);
			when(userRepository.save(any())).thenAnswer(inv -> { ((User)inv.getArgument(0)).setUserId(12); return inv.getArgument(0); });

			CreateUserRequest req = new CreateUserRequest();
			req.setUsername("admin1");
			req.setEmail("admin@test.com");
			req.setFullName("Admin One");
			req.setRole("ADMIN");
			req.setTemporaryPassword("Temp1234!");

			service.createUser(req);

			verify(employeeRepository, never()).save(any());
		}

		@Test
		@DisplayName("throws DuplicateResourceException for duplicate username")
		void throwsForDuplicateUsername() {
			when(userRepository.existsByUsername("jdoe")).thenReturn(true);

			CreateUserRequest req = new CreateUserRequest();
			req.setUsername("jdoe");
			req.setEmail("unique@test.com");
			req.setRole("EMPLOYEE");
			req.setTemporaryPassword("Temp1234!");

			assertThatThrownBy(() -> service.createUser(req))
					.isInstanceOf(DuplicateResourceException.class);

			verify(userRepository, never()).save(any());
		}

		@Test
		@DisplayName("throws DuplicateResourceException for duplicate email")
		void throwsForDuplicateEmail() {
			when(userRepository.existsByUsername("unique")).thenReturn(false);
			when(userRepository.existsByEmail("taken@test.com")).thenReturn(true);

			CreateUserRequest req = new CreateUserRequest();
			req.setUsername("unique");
			req.setEmail("taken@test.com");
			req.setRole("EMPLOYEE");
			req.setTemporaryPassword("Temp1234!");

			assertThatThrownBy(() -> service.createUser(req))
					.isInstanceOf(DuplicateResourceException.class);
		}

		@Test
		@DisplayName("throws INVALID_ROLE for an unrecognised role string")
		void throwsForInvalidRole() {
			when(userRepository.existsByUsername("x")).thenReturn(false);
			when(userRepository.existsByEmail("x@x.com")).thenReturn(false);

			CreateUserRequest req = new CreateUserRequest();
			req.setUsername("x");
			req.setEmail("x@x.com");
			req.setRole("SUPERADMIN");
			req.setTemporaryPassword("Temp1234!");

			assertThatThrownBy(() -> service.createUser(req))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("INVALID_ROLE");
		}

		@Test
		@DisplayName("sets passwordExpiresAt to now so first login forces password change")
		void setsPasswordExpiryToNow() {
			when(userRepository.existsByUsername("u1")).thenReturn(false);
			when(userRepository.existsByEmail("u1@test.com")).thenReturn(false);
			when(userRepository.save(any())).thenAnswer(inv -> { ((User)inv.getArgument(0)).setUserId(20); return inv.getArgument(0); });

			CreateUserRequest req = new CreateUserRequest();
			req.setUsername("u1");
			req.setEmail("u1@test.com");
			req.setFullName("U One");
			req.setRole("EMPLOYEE");
			req.setTemporaryPassword("Temp1234!");

			service.createUser(req);

			ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
			verify(userRepository).save(captor.capture());
			assertThat(captor.getValue().isPasswordExpired()).isTrue();
		}
	}

	// ── deactivateUser() ─────────────────────────────────────────────────

	@Nested
	@DisplayName("deactivateUser()")
	class DeactivateUser {

		@Test
		@DisplayName("deactivates user and their resource profile")
		void deactivatesUserAndProfile() {
			Resource profile = buildProfile(USER_ID, true);
			when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existingUser));
			when(employeeRepository.findById(USER_ID)).thenReturn(Optional.of(profile));
			when(allocationRepository.findActiveByUserId(USER_ID)).thenReturn(new ArrayList<>());

			service.deactivateUser(USER_ID, ADMIN_ID);

			ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
			verify(userRepository).save(userCaptor.capture());
			assertThat(userCaptor.getValue().isActive()).isFalse();

			ArgumentCaptor<Resource> profileCaptor = ArgumentCaptor.forClass(Resource.class);
			verify(employeeRepository).save(profileCaptor.capture());
			assertThat(profileCaptor.getValue().isActive()).isFalse();
		}

		@Test
		@DisplayName("ends all active allocations when user is deactivated")
		void endsActiveAllocationsOnDeactivation() {
			Resource profile = buildProfile(USER_ID, true);
			Allocation alloc = buildAllocation(USER_ID);
			when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existingUser));
			when(employeeRepository.findById(USER_ID)).thenReturn(Optional.of(profile));
			when(allocationRepository.findActiveByUserId(USER_ID)).thenReturn(List.of(alloc));

			service.deactivateUser(USER_ID, ADMIN_ID);

			ArgumentCaptor<Allocation> captor = ArgumentCaptor.forClass(Allocation.class);
			verify(allocationRepository).save(captor.capture());
			assertThat(captor.getValue().isActive()).isFalse();
			assertThat(captor.getValue().getToDate()).isEqualTo(LocalDate.now());
		}

		@Test
		@DisplayName("throws SELF_DEACTIVATION when admin tries to deactivate themselves")
		void throwsForSelfDeactivation() {
			assertThatThrownBy(() -> service.deactivateUser(ADMIN_ID, ADMIN_ID))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("SELF_DEACTIVATION");

			verify(userRepository, never()).findById(any());
		}

		@Test
		@DisplayName("throws ALREADY_INACTIVE for an already-deactivated user")
		void throwsForAlreadyInactive() {
			existingUser.setActive(false);
			when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existingUser));

			assertThatThrownBy(() -> service.deactivateUser(USER_ID, ADMIN_ID))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("ALREADY_INACTIVE");
		}

		@Test
		@DisplayName("throws ResourceNotFoundException for unknown user")
		void throwsForUnknownUser() {
			when(userRepository.findById(999)).thenReturn(Optional.empty());

			assertThatThrownBy(() -> service.deactivateUser(999, ADMIN_ID))
					.isInstanceOf(ResourceNotFoundException.class);
		}
	}

	// ── reactivateUser() ─────────────────────────────────────────────────

	@Nested
	@DisplayName("reactivateUser()")
	class ReactivateUser {

		@Test
		@DisplayName("reactivates an inactive user")
		void reactivatesInactiveUser() {
			existingUser.setActive(false);
			when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existingUser));

			service.reactivateUser(USER_ID);

			ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
			verify(userRepository).save(captor.capture());
			assertThat(captor.getValue().isActive()).isTrue();
		}

		@Test
		@DisplayName("throws ALREADY_ACTIVE when user is already active")
		void throwsForAlreadyActive() {
			when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existingUser));

			assertThatThrownBy(() -> service.reactivateUser(USER_ID))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("ALREADY_ACTIVE");
		}
	}

	// ── resetPassword() ──────────────────────────────────────────────────

	@Nested
	@DisplayName("resetPassword()")
	class ResetPassword {

		@Test
		@DisplayName("hashes and saves new temporary password, forces change on next login")
		void hashesAndSavesPassword() {
			when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existingUser));

			service.resetPassword(USER_ID, "TempPass1!");

			ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
			verify(userRepository).save(captor.capture());
			assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$hashed");
			assertThat(captor.getValue().isPasswordExpired()).isTrue();
		}

		@Test
		@DisplayName("throws ResourceNotFoundException for unknown user")
		void throwsForUnknownUser() {
			when(userRepository.findById(999)).thenReturn(Optional.empty());

			assertThatThrownBy(() -> service.resetPassword(999, "pass"))
					.isInstanceOf(ResourceNotFoundException.class);
		}
	}

	// ── Builder Helpers ───────────────────────────────────────────────────

	private Resource buildProfile(int userId, boolean active) {
		Resource r = new Resource();
		r.setUserId(userId);
		r.setStatus(ResourceStatus.BENCH);
		r.setActive(active);
		return r;
	}

	private Allocation buildAllocation(int userId) {
		Allocation a = new Allocation();
		a.setAllocationId(1);
		a.setUserId(userId);
		a.setProjectId(100);
		a.setActive(true);
		a.setFromDate(LocalDate.now().minusMonths(1));
		a.setToDate(LocalDate.now().plusMonths(3));
		return a;
	}
}
