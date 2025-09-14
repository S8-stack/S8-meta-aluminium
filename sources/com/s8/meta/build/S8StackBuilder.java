package com.s8.meta.build;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;

public class S8StackBuilder {

	
	private final Map<String, S8ModuleBuilder> map = new HashMap<>();
	
	private final Queue<S8ModuleBuilder> unresolvedDependencies = new LinkedList<>();
	
	private final Queue<S8ModuleBuilder> unbuilt = new LinkedList<>();
	
	private String rootTargetName;
	
	/**
	 * 
	 * @param rootTargetName
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public S8StackBuilder(String rootTargetName) {
		super();
		this.rootTargetName = rootTargetName;
	}
	
	
	/**
	 * 
	 * @throws S8BuildException
	 * @throws IOException
	 * @throws S8CmdException
	 */
	public void build() throws S8BuildException, IOException, S8CmdException {
		
		getModuleBuilder(rootTargetName);
		
		while(!unresolvedDependencies.isEmpty()) {
			S8ModuleBuilder moduleBuilder = unresolvedDependencies.poll();
			moduleBuilder.resolveDependencies(this);
			unbuilt.add(moduleBuilder);
		}
		
		while(!unbuilt.isEmpty()) {
			S8ModuleBuilder moduleBuilder = unbuilt.poll();
			if(moduleBuilder.isBuildable()) { moduleBuilder.build(); }
			else if(!moduleBuilder.isBuilt()) { unbuilt.add(moduleBuilder); }
		}
	}
	
	
	
	/**
	 * 
	 * @param targetName
	 * @return
	 * @throws S8BuildException
	 * @throws IOException 
	 */
	public S8ModuleBuilder getModuleBuilder(String targetName) throws S8BuildException, IOException {
		if(targetName == null) {
			throw new S8BuildException("[S8StackBuilder] Target name MUST be non null.");
		}
		
		S8ModuleBuilder moduleBuilder = map.get(targetName);
		
		if(moduleBuilder == null) {
			moduleBuilder = new S8ModuleBuilder(targetName);
			moduleBuilder.load();
			map.put(targetName, moduleBuilder);
			unresolvedDependencies.add(moduleBuilder);
		}
		
		return moduleBuilder;
	}
	
	
	
}
