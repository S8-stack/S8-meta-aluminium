package com.s8.meta.cmds;

import com.s8.api.flow.S8User;

public class StubUser implements S8User {
	
	private final String username;
	
	

	public StubUser(String username) {
		super();
		this.username = username;
	}

	@Override
	public String getUsername() {
		return username;
	}

	@Override
	public String getPersonalSpaceId() {
		return null;
	}

}
