package com.s8.meta.build;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.s8.meta.modular.S8Env;


/**
 * 
 */
public class S8ModuleBuilder {


	public final static String ROOT_BUILD_DIR = "forge";

	public final static String SOURCES_PATH = "forge/java";

	public final static String CLASSES_PATH = "forge/classes";


	public final static String JAR_EXTENSION = ".jar";
	
	
	public final static String REPO_SOURCES_PATHNAME = "sources";
	public final static String REPO_WEBSOURCES_PATHNAME = "web-sources";
	public final static String REPO_ASSETS_PATHNAME = "static-assets";
	
	
	public final static String STACK_CLASSES_PATHNAME = "classes";
	public final static String STACK_WEBCLASSES_PATHNAME = "web-classes";
	public final static String STACK_ASSETS_PATHNAME = "static-assets";
	

	
	public final String targetName;
	
	
	
	
	

	
	/**
	 * 
	 */
	public final S8CommandLauncher cmd;
	
	private S8BuildConfiguration config;
	
	public final Map<String, S8ModuleBuilder> dependencies = new HashMap<>();
	
	private String javaName;
	
	private boolean isResolved = false;
	
	private boolean isBuilt = false;


	
	


	/**
	 * 
	 * 
	 * @param JAVA_home
	 * @param cmdPathname
	 * @throws S8BuildException 
	 */
	public S8ModuleBuilder(String targetName) {
		super();
		
		this.targetName = targetName;
		
		
		Path repositoryPath =  S8Env.LOCAL.getDevRootPath().resolve(targetName);
		
		cmd = new S8CommandLauncher(repositoryPath);
		
	}
	


	/**
	 * 
	 * @throws IOException
	 * @throws S8BuildException
	 */
	public void load() throws IOException, S8BuildException {
		Path configPath = S8Env.LOCAL.getDevRootPath().
				resolve(targetName).
				resolve(S8BuildConfiguration.PATHNAME);
		
		config = S8BuildConfiguration.load(configPath);
		
		if(config.getTargetName() == null) {
			throw new S8BuildException("[S8ModuleBuilder] config declared module name MUST be non-null.");
		}
		
		if(!config.getTargetName().equals(targetName)) {
			throw new S8BuildException("[S8ModuleBuilder] config declared module name ("+config.getTargetName()+") is conflicting with "
					+ "prompted name ("+targetName+").");
		}

		this.javaName = config.getJavaName();
		
		System.out.println(targetName + " module : config file loaded");
	}

	
	
	public void resolveDependencies(S8StackBuilder stackBuilder) throws S8BuildException, IOException {
		
		if(!isResolved) {
			/* <populate with builders> */
			List<S8ModuleBuilder> exploring = new ArrayList<>(), next;
			for(String dep : config.getDependencies()) { exploring.add(stackBuilder.getModuleBuilder(dep)); }
			
			int depth = 0;
			while(depth < 64 && !exploring.isEmpty()) {
				next = new ArrayList<>();
				for(S8ModuleBuilder moduleBuilder : exploring){
					dependencies.put(moduleBuilder.targetName, moduleBuilder);
					for(String dep : moduleBuilder.config.getDependencies()) {
						if(!dependencies.containsKey(dep)) {
							next.add(stackBuilder.getModuleBuilder(dep));
						}
					}
				}
				exploring = next;
				depth++;
			}
			
			isResolved = true;
		}
	}
	
	
	/**
	 * 
	 * @return
	 */
	public boolean isBuildable() {
		for(S8ModuleBuilder moduleBuilder : dependencies.values()) {
			if(!moduleBuilder.isBuilt()) { return false; }
		}
		return true;
	}


	/**
	 * 
	 * @throws IOException
	 * @throws S8CmdException 
	 * @throws S8BuildException 
	 */
	public void build() throws IOException, S8CmdException, S8BuildException {
			
		System.out.println("---- <building module: "+targetName+" > ----");
		
		cmd.cleanUp("forge", false);

		cmd.createDirectories("forge/java", "forge/classes");

		cmd.copyAll("sources", "forge/java/" + javaName);

		if(cmd.isPresent("demos")) {
			cmd.copyAll("demos", "forge/java/" + javaName);			
		}

		if(cmd.isPresent("tools")) {
			cmd.copyAll("tools", "forge/java/" + javaName);			
		}
		
		

		/**
		 * <arg value="--module-path" />
		<arg value="${dependencies}" />
		<arg value="-d" />
		<arg value="forge/classes" />
		<arg value="--module-source-path" />
		<arg value="forge/java" />
		<arg value="--module" />
		<arg value="${module}" />
		 */
		
		String moduleClassPath = buildModuleClassPath();
		

		String javaHome = S8Env.LOCAL.getJavaHome();
		cmd.run(javaHome + "/bin/javac",
				//path.toFile().getPath(), /* , dir="${basedir}"> */
				"--module-path", moduleClassPath, //"${dependencies}" />
				"-d", CLASSES_PATH,
				"--module-source-path", SOURCES_PATH,
				"--module", javaName).print("compile");
		

		/*
		<target name="package-jar" depends="compile">
		<exec executable="${javahome}/bin/jar" dir="${basedir}">
			<arg value="-c" />
			<arg value="--file=${jar-path}" />
			<arg value="-C" />
			<arg value="forge/classes/${module}" />
			<arg value="." />
		</exec>
	</target>
		 */
		
		Path moduleRepoPath = S8Env.LOCAL.getDevRootPath().resolve(targetName);
		Path moduleStackPath = S8Env.LOCAL.getProdRootPath().resolve(targetName);
		
		String jarAbsolutePathname = moduleStackPath.resolve(STACK_CLASSES_PATHNAME).resolve(targetName + JAR_EXTENSION).
				toString();

		cmd.run(javaHome + "/bin/jar",
				//path.toFile().getPath(), /* , dir="${basedir}"> */
				"-c",
				"--file="+jarAbsolutePathname, //"${dependencies}" />
				"-C", 
				"forge/classes/"+javaName,
				".").print("create jar");
		
		
		/* <web-sources> */
		
		if(cmd.isPresent(REPO_WEBSOURCES_PATHNAME)) {
			if(cmd.isPresent(REPO_WEBSOURCES_PATHNAME + '/' + config.getWebName())) {
				
				S8CommandLauncher cmd2 = new S8CommandLauncher(S8Env.LOCAL.getProdRootPath()
						.resolve(targetName).resolve(STACK_WEBCLASSES_PATHNAME));

				cmd2.createDirectories(config.getWebName());
				
				cmd2.cleanUp(config.getWebName(), false);
				
				S8BuildUtilities.copyAll(
						moduleRepoPath.resolve(REPO_WEBSOURCES_PATHNAME).resolve(config.getWebName()), 
						moduleStackPath.resolve(STACK_WEBCLASSES_PATHNAME).resolve(config.getWebName()), 64);
				
			}
			else {
				System.err.println("[S8ModuleBuilder] No web-sources found for this module");
			}
			//cmd.copyAll("demos", "forge/java/" + moduleName);			
		}

		/* </web-sources> */
		
		
		/* <static-assets> */
		if(cmd.isPresent(REPO_ASSETS_PATHNAME)) {
			
				
				S8CommandLauncher cmd2 = new S8CommandLauncher(S8Env.LOCAL.getProdRootPath()
						.resolve(targetName).resolve(STACK_ASSETS_PATHNAME));

				cmd2.cleanUp(".", false);
				
				S8BuildUtilities.copyAll(
						moduleRepoPath.resolve(REPO_ASSETS_PATHNAME), 
						moduleStackPath.resolve(STACK_ASSETS_PATHNAME), 64);
				
			
		}
		/* <static-assets> */

		System.out.println("---- </building module: "+targetName+" > ----\n\n");

		isBuilt = true;
	}
	
	
	public boolean isBuilt() {
		return isBuilt;
	}

	

	
	private String buildModuleClassPath() {
		StringBuilder classPathBuilder = new StringBuilder();
		
		int n = dependencies.size(), i = 0;
		
		for(String dependencyTargetName : dependencies.keySet()) {
			
			String dependencyPath = S8Env.LOCAL.getProdRootPath().
					resolve(dependencyTargetName).
					resolve(STACK_CLASSES_PATHNAME).
					resolve(dependencyTargetName + JAR_EXTENSION).toString();
			
			classPathBuilder.append(dependencyPath);
			if(i < n-1) { classPathBuilder.append(":"); }
			i++;
		}
		return classPathBuilder.toString();
	}
	
}
