package com.s8.meta.tests;

import java.io.IOException;

import com.s8.meta.env.build.S8BuildException;
import com.s8.meta.env.build.S8StackBuilder;
import com.s8.meta.env.build.cmd.S8CmdException;

public class TestCompile2 {

	
	/**
	 * 
	 * @param args
	 * @throws IOException
	 * @throws S8CmdException
	 * @throws S8BuildException
	 */
	public static void main(String[] args) throws IOException, S8CmdException, S8BuildException {
		
		
		/* target */
		//for(String target : targets) { new S8ModuleBuilder(target).build(); }
		
		S8StackBuilder stackBuilder = new S8StackBuilder("Qx-core-physics");
		stackBuilder.build();
	}

}
