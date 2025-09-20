package com.s8.meta.modular;

import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleDescriptor.Requires;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.jar.Manifest;

import com.s8.meta.environment.S8Env;
import com.s8.meta.environment.S8Mode;


/**
 * 
 */
public class S8Module {

	public final static String DECLARED_MODULE_FIELD = "MODULE";

	public static class Params {

		private String version = "1.0";

		private boolean hasWebSources;

		private String webPath;

		private String webSourcesLocalPathname = "web-sources";

		private boolean hasStaticAssets = false;

		public String staticAssetsLocalPathname = "static-assets";

		public void setVersion(String version) {
			this.version = version;
		}

		public void setWebSources(String webPath) {
			this.hasWebSources = true;
			this.webPath = webPath;
		}

		public void setWebSources(String webPath, String localPathname) {
			this.hasWebSources = true;
			this.webPath = webPath;
			this.webSourcesLocalPathname = localPathname;
		}

		public void setStaticAssets() {
			this.hasStaticAssets = true;
		}

		public void setStaticAssets(String localPathname) {
			this.hasStaticAssets = true;
			this.staticAssetsLocalPathname = localPathname;
		}

	}


	@FunctionalInterface
	public interface ParamsSetter { 

		/**
		 * 
		 * @param params
		 */
		public void set(Params params); 
	}


	private final Module module;

	private final String javaName;

	private final String target;

	private final String version;

	private final boolean hasWebSources;

	private final String webPath;

	private final String webSourcesLocalPathname;

	private final boolean hasStaticAssets;

	private final String staticAssetsLocalPathname;

	private boolean isLoaded = false;

	private S8Mode mode;

	private Map<String, S8Module> dependencies;

	/**
	 * 
	 * @param module
	 * @throws IOException
	 */
	public S8Module(String target, ParamsSetter setter) {
		super();

		this.target = target;

		Params params = new Params();
		setter.set(params);

		this.version = params.version;

		/* <web-sources> */
		this.hasWebSources = params.hasWebSources;
		this.webPath = params.webPath;
		this.webSourcesLocalPathname = params.webSourcesLocalPathname;
		/* </web-sources> */

		/* <static-assets> */
		this.hasStaticAssets = params.hasStaticAssets;
		this.staticAssetsLocalPathname = params.staticAssetsLocalPathname;
		/* </static-assets> */


		this.module = getClass().getModule();
		this.javaName = module.getName();

	}


	/**
	 * 
	 * @return
	 */
	public Path getWebSourcesLocalPath() {
		return S8Env.LOCAL.getRootPath(getMode()).resolve(target).resolve(webSourcesLocalPathname);
	}


	/**
	 * 
	 * @return
	 */
	public Path getStaticAssetsLocalPath() {
		return S8Env.LOCAL.getRootPath(getMode()).resolve(target).resolve(staticAssetsLocalPathname);
	}	


	/**
	 * 
	 * @return
	 */
	public S8Mode getMode() {
		discoverMode();
		return mode;
	}



	/**
	 * 
	 * @return module name according to java convention
	 */
	public String getJavaName() {
		return javaName;
	}


	/**
	 * 
	 * @return the applicable name for pathname, jar naming, etc.
	 */
	public String getTarget() {
		return target;
	}


	/**
	 * 
	 * @return the module version
	 */
	public String getVersion() {
		return version;
	}


	/**
	 * 
	 * @return true if this module has web sources, false otherwise
	 */
	public boolean hasWebSources() {
		return hasWebSources;
	}


	/**
	 * 
	 * @return the path used to exposed web sources to the web
	 */
	public String getWebPath() {
		return webPath;
	}



	public boolean hasStaticAssets() {
		return hasStaticAssets;
	}



	/**
	 * 
	 */
	private synchronized void discoverMode() {
		if(!isLoaded) {
			if(module.isNamed()) {

				ClassLoader loader = module.getClassLoader();

				URL manifestUrl = loader.getResource("META-INF/MANIFEST.MF");

				if (manifestUrl != null) {
					try (InputStream is = manifestUrl.openStream()) {

						Manifest manifest = new Manifest(is);

						String modeTag = manifest.getMainAttributes().getValue("Build-Mode");

						mode = S8Mode.parse(modeTag);

					} catch (IOException e) {
						e.printStackTrace();
						mode = S8Mode.UNDEFINED;
					}
				}
				else {

					/* by default, assume dev mode */
					mode = S8Mode.DEV;
				}
			}
			else {
				mode = S8Mode.UNDEFINED;
			}


			isLoaded = true;
		}
	}



	/**
	 * key : dependency module java name
	 * value : the unique S8Module
	 * @param consumer
	 */
	public void forEachDependency(BiConsumer<String, S8Module> consumer) {
		discoverDependencies();
		dependencies.forEach(consumer);
	}


	/**
	 * 
	 */
	private synchronized void discoverDependencies() {

		// Step 2: Get the ModuleDescriptor
		ModuleDescriptor descriptor = module.getDescriptor();
		if (descriptor != null) {
			Set<Requires> requirements = descriptor.requires();
			dependencies = new HashMap<>(requirements.size());


			ModuleLayer bootLayer = ModuleLayer.boot();
			for (Module module : bootLayer.modules()) {
				ModuleDescriptor modDesc = module.getDescriptor();
				if (modDesc != null) {
					System.out.println("Module: " + modDesc.name());
					Set<Requires> modRequires = modDesc.requires();
					if (modRequires.isEmpty()) {
						System.out.println(" - No dependencies.");
					} else {
						for (Requires req : modRequires) {
							System.out.println(" - Requires: " + req.name() + " (Modifiers: " + req.modifiers() + ")");
						}
					}
				}

				requirements.forEach(require -> {
					
					String dependencyJavaName = require.name();
					Optional<Module> optional = bootLayer.findModule(dependencyJavaName);
					if(!optional.isEmpty()) {
						Module dependency = optional.get();
						try {

							S8ModuleDescriptor s8ModuleDescriptor = dependency.getAnnotation(S8ModuleDescriptor.class);
							if(s8ModuleDescriptor == null) {
								throw new IOException("[S8META] no S8 Module descriptor for : "+dependency);
							}
							
							Class<?> baseClass = s8ModuleDescriptor.def();
							if(baseClass == null) {
								throw new IOException("[S8META] no valid class in S8 Module descriptor for : "+dependency);
							}
							
							
							Field field = baseClass.getDeclaredField(DECLARED_MODULE_FIELD);
							if(field == null) {
								throw new IOException("[S8META] Missing a module object called <"+DECLARED_MODULE_FIELD 
										+ "> for module : " +dependency + ", in baseClass : " + baseClass);
							}
							int fieldModifiers = field.getModifiers();
							if(!Modifier.isStatic(fieldModifiers)) {
								throw new IOException("[S8META] Module <"+DECLARED_MODULE_FIELD 
										+ "> must be static, for module : " +dependency + ", in baseClass : " + baseClass);
							}
							
							if(!Modifier.isFinal(fieldModifiers)) {
								throw new IOException("[S8META] Module <"+DECLARED_MODULE_FIELD 
										+ "> must be final, for module : " +dependency + ", in baseClass : " + baseClass);
							}
							
							S8Module s8Module = (S8Module) field.get(null);
							
							dependencies.put(dependencyJavaName, s8Module);
							
						} 
						catch (NoSuchFieldException | SecurityException | IllegalArgumentException | IllegalAccessException e) {
							e.printStackTrace();
						} catch (IOException e) {
							e.printStackTrace();
						}
					}
				});
			}
		}
		else {
			dependencies = new HashMap<>();
			//System.out.println("No module descriptor available (unnamed module).");
		}
	}


}
