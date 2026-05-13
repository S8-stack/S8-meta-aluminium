package com.s8.meta.env.build;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import com.s8.meta.env.build.cmd.S8CmdException;
import com.s8.meta.env.build.cmd.S8CommandLauncher;
import com.s8.meta.env.build.env.S8BuildEnvironment;
import com.s8.meta.env.build.props.S8ModuleBuildProps;
import com.s8.meta.env.environment.S8Env;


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



	public final S8StackBuilder stackBuilder;
	
	
	public final String origin;

	public final String targetName;







	/**
	 * 
	 */
	private final S8CommandLauncher cmd;

	private S8ModuleBuildProps props;

	private S8ModuleBashGenerator bashGen;


	/**
	 * keys are target name
	 */
	private final Map<String, S8ModuleBuilder> deepDependencies = new HashMap<>();

	private String javaName;


	private boolean isLoaded = false;

	private boolean isResolved = false;

	private boolean isBuilt = false;






	/**
	 * 
	 * 
	 * @param JAVA_home
	 * @param cmdPathname
	 * @throws S8BuildException 
	 */
	public S8ModuleBuilder(S8StackBuilder stackBuilder, String origin, String targetName) {
		super();

		this.stackBuilder = stackBuilder;
		this.origin = origin;
		
		this.targetName = targetName;


		Path repositoryPath =  S8Env.LOCAL.getDevRootPath().resolve(targetName);

		cmd = new S8CommandLauncher(repositoryPath);

		isLoaded = false;
	}



	private void load() throws S8BuildException, IOException {
		if(!isLoaded) {

			/* <load config> */
			props = S8ModuleBuildProps.load(origin, targetName);

			if(props.getTargetName() == null) {
				throw new S8BuildException("[S8ModuleBuilder] config declared module name MUST be non-null.");
			}

			if(!props.getTargetName().equals(targetName)) {
				throw new S8BuildException("[S8ModuleBuilder] config declared module name ("+props.getTargetName()+") is conflicting with "
						+ "prompted name ("+targetName+").");
			}

			this.javaName = props.getJavaName();

			System.out.println(targetName + " module : config file loaded");
			/* </load config> */

			isLoaded = true;
		}
	}


	public S8ModuleBuildProps getProperties() throws S8BuildException, IOException {
		load();
		return props;
	}

	public String[] getShallowDependencies() throws S8BuildException, IOException {
		load();
		return props.getShallowDependencies();
	}




	public void resolveDependencies() throws S8BuildException, IOException {

		if(!isResolved) {

			/* <populate with builders> */
			List<S8ModuleBuilder> exploring = new ArrayList<>(), next;
			
			for(String dep : getShallowDependencies()) { exploring.add(stackBuilder.getModuleBuilder(origin, dep)); }

			int depth = 0;
			while(depth < 64 && !exploring.isEmpty()) {
				next = new ArrayList<>();
				for(S8ModuleBuilder moduleBuilder : exploring){
					deepDependencies.put(moduleBuilder.targetName, moduleBuilder);
					for(String dep : moduleBuilder.getShallowDependencies()) {
						if(!deepDependencies.containsKey(dep)) {
							//try {
							next.add(stackBuilder.getModuleBuilder(moduleBuilder.targetName, dep));
							//							}
							//							catch (S8BuildException e) {
							//								throw new S8BuildException("failed to build "+targetName+", due to: "+e.getMessage());
							//							}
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
	 * @param consumer
	 * @throws IOException 
	 * @throws S8BuildException 
	 */
	public void forEachDependency(BiConsumer<String, S8ModuleBuilder> consumer) throws S8BuildException, IOException {
		resolveDependencies();
		deepDependencies.forEach(consumer);
	}


	/**
	 * 
	 * @return
	 */
	public boolean isBuildable() {
		for(S8ModuleBuilder moduleBuilder : deepDependencies.values()) {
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

		/* sources */
		if(!cmd.isPresent("sources")) { throw new S8BuildException("Missing sources for "+targetName); }
		cmd.copyAll("sources", "forge/java/" + javaName);

		/* demos */
		if(cmd.isPresent("demos")) {
			cmd.copyAll("demos", "forge/java/" + javaName);			
		}

		/* tools */
		if(cmd.isPresent("tools")) {
			cmd.copyAll("tools", "forge/java/" + javaName);			
		}

		/* dev-ops */
		if(cmd.isPresent("dev-ops")) {
			cmd.copyAll("dev-ops", "forge/java/" + javaName);			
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


		String javaHome = S8BuildEnvironment.LOCAL.getJavaHome();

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

		MetaInf metaInf = new MetaInf();
		metaInf.author = "AlphaVentor";
		deepDependencies.forEach((targetName, _) -> 
		metaInf.dependencies.add("../../" + targetName + "/classes/" + targetName + ".jar")
				);
		metaInf.author = props.getAuthor();
		metaInf.mainClass = props.getMainClass();
		Path manifestAbsolutePath = cmd.path.resolve("forge/meta-inf/MANIFEST.MF");
		metaInf.generate(manifestAbsolutePath);


		Path moduleRepoPath = S8Env.LOCAL.getDevRootPath().resolve(targetName);
		Path moduleStackPath = S8Env.LOCAL.getProdRootPath().resolve(targetName);

		String jarAbsolutePathname = moduleStackPath.resolve(STACK_CLASSES_PATHNAME).resolve(targetName + JAR_EXTENSION).
				toString();




		/*
		cmd.run(javaHome + "/bin/jar",
				"-c",
				"--file="+jarAbsolutePathname, //"${dependencies}" />
				"-C", 
				"forge/classes/"+javaName,
				".").print("create jar");
		 */
		// jar cfm myapp.jar meta-inf/MANIFEST.MF -C classes .

		cmd.run(javaHome + "/bin/jar",
				"cfm",
				jarAbsolutePathname, //"${dependencies}" />
				"forge/meta-inf/MANIFEST.MF", 
				"-C",
				"forge/classes/"+javaName,
				".").print("create jar");



		/* <web-sources> */

		if(cmd.isPresent(REPO_WEBSOURCES_PATHNAME)) {

			S8CommandLauncher cmd2 = new S8CommandLauncher(S8Env.LOCAL.getProdRootPath()
					.resolve(targetName));

			cmd2.createDirectories(STACK_WEBCLASSES_PATHNAME);

			cmd2.cleanUp(STACK_WEBCLASSES_PATHNAME, false);

			S8BuildUtilities.copyAll(
					moduleRepoPath.resolve(REPO_WEBSOURCES_PATHNAME), 
					moduleStackPath.resolve(STACK_WEBCLASSES_PATHNAME), 64);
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

		int n = deepDependencies.size(), i = 0;

		for(String dependencyTargetName : deepDependencies.keySet()) {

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

	public S8ModuleBashGenerator getBash() {
		if(bashGen == null) { bashGen = new S8ModuleBashGenerator(this); }
		return bashGen;
	}

}
