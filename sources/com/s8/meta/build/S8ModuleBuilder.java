package com.s8.meta.build;

import java.io.IOException;
import java.nio.file.Path;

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
	
	
	public final static String STACK_CLASSES_PATHNAME = "classes";
	
	public final static String STACK_WEBCLASSES_PATHNAME = "web-classes";
	

	
	public final String targetName;

	
	/**
	 * 
	 */
	public final S8CommandLauncher cmd;

	private String dependencies;
	
	private String javaName;


	
	


	/**
	 * 
	 * 
	 * @param JAVA_home
	 * @param cmdPathname
	 * @throws S8BuildException 
	 */
	public S8ModuleBuilder(String targetName) throws S8BuildException {
		super();
		
		if(targetName == null) {
			throw new S8BuildException("[S8ModuleBuilder] Target name MUST be non null.");
		}
		
		this.targetName = targetName;
		
		
		Path repositoryPath =  S8Env.LOCAL.getDevRootPath().resolve(targetName);
		
		cmd = new S8CommandLauncher(repositoryPath);
		
	}



	/**
	 * 
	 * @param javaName
	 * @param dependencies
	 * @param targetName
	 * @throws S8BuildException 
	 */
	private void setConfig(S8BuildConfiguration config) throws S8BuildException {
		
		if(config.getTargetName() == null) {
			throw new S8BuildException("[S8ModuleBuilder] config declared module name MUST be non-null.");
		}
		
		if(!config.getTargetName().equals(targetName)) {
			throw new S8BuildException("[S8ModuleBuilder] config declared module name ("+config.getTargetName()+") is conflicting with "
					+ "prompted name ("+targetName+").");
		}

		this.javaName = config.getJavaName();
		
		StringBuilder dependenciesCmdBuilder = new StringBuilder();
		String[] dependencies = config.getDependencies();
		int n = dependencies.length;
		for(int i = 0; i<n; i++) {
			
			String dependencyTargetName = dependencies[i];
			
			String dependency = S8Env.LOCAL.getProdRootPath().
					resolve(dependencyTargetName).
					resolve(STACK_CLASSES_PATHNAME).
					resolve(dependencyTargetName + JAR_EXTENSION).toString();
			
			dependenciesCmdBuilder.append(dependency);
			if(i < n-1) { dependenciesCmdBuilder.append(":"); }
		}
		this.dependencies = dependenciesCmdBuilder.toString();

	}


	/**
	 * 
	 * @throws IOException
	 * @throws S8CmdException 
	 * @throws S8BuildException 
	 */
	public void build() throws IOException, S8CmdException, S8BuildException {
		

		System.out.println("---- <building module: "+targetName+" > ----");
		
		Path configPath = S8Env.LOCAL.getDevRootPath().
				resolve(targetName).
				resolve(S8BuildConfiguration.PATHNAME);
		
		S8BuildConfiguration config = S8BuildConfiguration.load(configPath);
		setConfig(config);
		System.out.println("\nConfig file loaded");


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

		String javaHome = S8Env.LOCAL.getJavaHome();
		cmd.run(javaHome + "/bin/javac",
				//path.toFile().getPath(), /* , dir="${basedir}"> */
				"--module-path", dependencies, //"${dependencies}" />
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

				cmd2.createDirectories(targetName);
				
				cmd2.cleanUp(targetName, false);
				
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

		System.out.println("---- </building module: "+targetName+" > ----\n\n");

	}


}
