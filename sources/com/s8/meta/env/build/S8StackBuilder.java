package com.s8.meta.env.build;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;

import com.s8.meta.env.build.cmd.S8CmdException;

public class S8StackBuilder {

	
	private final Map<String, S8ModuleBuilder> map = new HashMap<>();
	
	
	private final Queue<S8ModuleBuilder> unresolved = new LinkedList<>();
	
	
	private final String rootTargetName;
	
	/**
	 * 
	 * @param rootTargetName
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public S8StackBuilder(String rootTargetName) throws S8BuildException {
		super();
		this.rootTargetName = rootTargetName;
		
		getModuleBuilder("<root>", rootTargetName);
	}
	
	
	/**
	 * 
	 * @return
	 */
	public String getRootTargetName() {
		return rootTargetName;
	}

	
	/**
	 * 
	 * @return
	 * @throws S8BuildException 
	 */
	public S8ModuleBuilder getRootModuleBuilder() throws S8BuildException {
		return getModuleBuilder("<root>", rootTargetName);
	}

	
	
	/**
	 * 
	 * @param targetName
	 * @return
	 * @throws S8BuildException
	 * @throws IOException 
	 */
	public S8ModuleBuilder getModuleBuilder(String origin, String targetName) throws S8BuildException {
		if(targetName == null) {
			throw new S8BuildException("[S8StackBuilder] Target name MUST be non null.");
		}
		
		S8ModuleBuilder moduleBuilder = map.get(targetName);
		
		if(moduleBuilder == null) {			
			moduleBuilder = new S8ModuleBuilder(this, origin, targetName);
			map.put(targetName, moduleBuilder);
			unresolved.add(moduleBuilder);
		}
		
		return moduleBuilder;
	}
	
	
	public void resolve() throws S8BuildException, IOException {
		while(!unresolved.isEmpty()) {
			S8ModuleBuilder moduleBuilder = unresolved.poll();
			moduleBuilder.resolveDependencies();
		}
	}
	

	/**
	 * 
	 * @throws IOException
	 * @throws S8CmdException
	 * @throws S8BuildException
	 */
	public void build() throws IOException, S8CmdException, S8BuildException {
		
		resolve();

		Queue<S8ModuleBuilder> unbuilt = new LinkedList<>();
		map.forEach((_, moduleBuilder) -> unbuilt.add(moduleBuilder));
		
		while(!unbuilt.isEmpty()) {
			S8ModuleBuilder moduleBuilder = unbuilt.poll();
			if(moduleBuilder.isBuildable()) { moduleBuilder.build(); }
			else if(!moduleBuilder.isBuilt()) { unbuilt.add(moduleBuilder); }
		}
	}
	
	
	public void generateExec() {
		
	}
	
}
