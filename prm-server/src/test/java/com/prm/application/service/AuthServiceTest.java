package com.prm.application.service;

import com.prm.application.dto.ChangePasswordRequest;
import com.prm.application.dto.LoginRequest;
import com.prm.application.dto.LoginResponse;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.User;
import com.prm.domain.model.enums.UserRole;
import com.prm.domain.repository.UserRepository;
import com.prm.infrastructure.security.JwtTokenProvider;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService")
class AuthServiceTest {

	@Mock private UserRepository userRepository;
	@Mock private PasswordEncoder passwordEncoder;
	@Mock private JwtTokenProvider jwtTokenProvider;

	@InjectMocks private AuthService service;

	private static final int USER_ID = 1;
	private static final String USERNAME = "jsmith";
	private static final String RAW_PASSWORD = "Secret1!";
	private static final String HASHED_PASSWORD = "$2a$10$hashedvalue";
	private static final String JWT = "eyJhbGciOiJIUzI1NiJ9.test.token";

	private User activeUser;

	@BeforeEach
	void setUp() {
		activeUser = new User();
		activeUser.setUserId(USER_ID);
		activeUser.setUsername(USERNAME);
		activeUser.setFullName("John Smith");
		activeUser.setEmail("jsmith@example.com");
		activeUser.setPasswordHash(HASHED_PASSWORD);
		activeUser.setRole(UserRole.EMPLOYEE);
		activeUser.setActive(true);
		activeUser.setPasswordExpiresAt(LocalDateTime.now().plusYears(1));
	}

	// ── login() ──────────────────────────────────────────────────────────

	@Nested
	@DisplayName("login()")
	class Login {

		@Test
		@DisplayName("returns JWT and user info for valid credentials")
		void returnsTokenForValidCredentials() {
			when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(activeUser));
			when(passwordEncoder.matches(RAW_PASSWORD, HASHED_PASSWORD)).thenReturn(true);
			when(jwtTokenProvider.generateToken(anyInt(), anyString(), anyString(), anyBoolean()))
					.thenReturn(JWT);

			LoginResponse response = service.login(new LoginRequest(USERNAME, RAW_PASSWORD));

			assertThat(response.getToken()).isEqualTo(JWT);
			assertThat(response.getUserId()).isEqualTo(USER_ID);
			assertThat(response.getUsername()).isEqualTo(USERNAME);
			assertThat(response.getRole()).isEqualTo("EMPLOYEE");
		}

		@Test
		@DisplayName("throws INVALID_CREDENTIALS for unknown username")
		void throwsForUnknownUsername() {
			when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

			assertThatThrownBy(() -> service.login(new LoginRequest("nobody", RAW_PASSWORD)))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("INVALID_CREDENTIALS");
		}

		@Test
		@DisplayName("throws INVALID_CREDENTIALS for wrong password")
		void throwsForWrongPassword() {
			when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(activeUser));
			when(passwordEncoder.matches(anyString(), eq(HASHED_PASSWORD))).thenReturn(false);

			assertThatThrownBy(() -> service.login(new LoginRequest(USERNAME, "wrongpass")))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("INVALID_CREDENTIALS");

			verify(jwtTokenProvider, never()).generateToken(anyInt(), anyString(), anyString(), anyBoolean());
		}

		@Test
		@DisplayName("throws ACCOUNT_INACTIVE for deactivated user")
		void throwsForInactiveAccount() {
			activeUser.setActive(false);
			when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(activeUser));

			assertThatThrownBy(() -> service.login(new LoginRequest(USERNAME, RAW_PASSWORD)))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("ACCOUNT_INACTIVE");

			verify(passwordEncoder, never()).matches(anyString(), anyString());
		}

		@Test
		@DisplayName("sets forcePasswordChange=true when password is expired")
		void setsForceChangeWhenPasswordExpired() {
			activeUser.setPasswordExpiresAt(LocalDateTime.now().minusDays(1)); // expired
			when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(activeUser));
			when(passwordEncoder.matches(RAW_PASSWORD, HASHED_PASSWORD)).thenReturn(true);
			when(jwtTokenProvider.generateToken(anyInt(), anyString(), anyString(), eq(true)))
					.thenReturn(JWT);

			LoginResponse response = service.login(new LoginRequest(USERNAME, RAW_PASSWORD));

			assertThat(response.isForcePasswordChange()).isTrue();
			verify(jwtTokenProvider).generateToken(USER_ID, USERNAME, "EMPLOYEE", true);
		}

		@Test
		@DisplayName("sets forcePasswordChange=false when password is valid")
		void setsForceChangeFalseWhenPasswordValid() {
			activeUser.setPasswordExpiresAt(LocalDateTime.now().plusYears(1));
			when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(activeUser));
			when(passwordEncoder.matches(RAW_PASSWORD, HASHED_PASSWORD)).thenReturn(true);
			when(jwtTokenProvider.generateToken(anyInt(), anyString(), anyString(), eq(false)))
					.thenReturn(JWT);

			LoginResponse response = service.login(new LoginRequest(USERNAME, RAW_PASSWORD));

			assertThat(response.isForcePasswordChange()).isFalse();
		}
	}

	// ── changePassword() ─────────────────────────────────────────────────

	@Nested
	@DisplayName("changePassword()")
	class ChangePassword {

		@Test
		@DisplayName("hashes and saves new password, returns fresh JWT")
		void savesNewPasswordAndReturnsToken() {
			when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));
			when(passwordEncoder.encode("NewPass1!")).thenReturn("$newhash");
			when(jwtTokenProvider.generateToken(anyInt(), anyString(), anyString(), eq(false)))
					.thenReturn(JWT);

			ChangePasswordRequest req = new ChangePasswordRequest("NewPass1!", "NewPass1!");
			LoginResponse response = service.changePassword(USER_ID, req);

			ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
			verify(userRepository).save(captor.capture());
			assertThat(captor.getValue().getPasswordHash()).isEqualTo("$newhash");
			assertThat(captor.getValue().isPasswordExpired()).isFalse();
			assertThat(response.isForcePasswordChange()).isFalse();
			assertThat(response.getToken()).isEqualTo(JWT);
		}

		@Test
		@DisplayName("throws PASSWORD_MISMATCH when confirm password does not match")
		void throwsWhenPasswordsMismatch() {
			ChangePasswordRequest req = new ChangePasswordRequest("NewPass1!", "Different1!");

			assertThatThrownBy(() -> service.changePassword(USER_ID, req))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("PASSWORD_MISMATCH");

			verify(userRepository, never()).save(any());
		}

		@Test
		@DisplayName("throws ResourceNotFoundException when user does not exist")
		void throwsForUnknownUser() {
			when(userRepository.findById(999)).thenReturn(Optional.empty());
			ChangePasswordRequest req = new ChangePasswordRequest("NewPass1!", "NewPass1!");

			assertThatThrownBy(() -> service.changePassword(999, req))
					.isInstanceOf(ResourceNotFoundException.class);
		}

		@Test
		@DisplayName("clears forcePasswordChange by setting expiry far in the future")
		void clearsForcedChangeFlag() {
			activeUser.setPasswordExpiresAt(LocalDateTime.now().minusDays(1)); // was expired
			when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));
			when(passwordEncoder.encode(anyString())).thenReturn("$newhash");
			when(jwtTokenProvider.generateToken(anyInt(), anyString(), anyString(), anyBoolean()))
					.thenReturn(JWT);

			service.changePassword(USER_ID, new ChangePasswordRequest("NewPass1!", "NewPass1!"));

			ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
			verify(userRepository).save(captor.capture());
			assertThat(captor.getValue().getPasswordExpiresAt())
					.isAfter(LocalDateTime.now().plusYears(50));
		}
	}
}
