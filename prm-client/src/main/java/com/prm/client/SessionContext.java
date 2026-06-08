package com.prm.client;

/**
 * Holds the state for the current logged-in user session.
 * Created after a successful login and passed to every screen
 * that needs to know who is logged in.
 */
public class SessionContext {

	private final Integer userId;
	private final String username;
	private final String fullName;
	private final String role;

	public SessionContext(Integer userId, String username, String fullName, String role) {
		this.userId = userId;
		this.username = username;
		this.fullName = fullName;
		this.role = role;
	}

	public Integer getUserId() {
		return userId;
	}

	public String getUsername() {
		return username;
	}

	public String getFullName() {
		return fullName;
	}

	public String getRole() {
		return role;
	}
}
