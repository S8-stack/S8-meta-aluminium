package com.s8.meta.tests;

import java.io.IOException;

import com.s8.meta.build.S8BuildException;
import com.s8.meta.build.S8CmdException;
import com.s8.meta.build.S8ModuleBuilder;

public class TestCompile {

	public static void main(String[] args) throws IOException, S8CmdException, S8BuildException {
	
		new S8ModuleBuilder("S8-meta").build();
		new S8ModuleBuilder("S8-api").build();
		new S8ModuleBuilder("S8-base-io-bytes").build();
	
	}

}
