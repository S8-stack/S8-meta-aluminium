package com.s8.meta.aluminium.modular;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.s8.api.meta.S8Grade;
import com.s8.api.meta.S8Module;
import com.s8.api.meta.S8ModuleParamsSetter;
import com.s8.api.meta.S8WebAssets;
import com.s8.api.meta.S8WebSources;
import com.s8.tools.env.S8Env;
import com.s8.tools.env.S8State;

/**
 * 
 */
public class AlModule implements S8Module {

	public final static String DECLARED_MODULE_FIELD = "MODULE";

	private final Class<?> rootClass;

	
	/**
	 * name of the module
	 */
	private final String target;

	private final boolean hasStaticAssets;

	private final String staticAssetsLocalPathname;

	private final S8WebSources webSources;

	private final S8WebAssets webAssets;

	private final AlCodebase codebase;

	private boolean isModeResolved;

	private S8State mode;

	// private final S8Manifest manifest;

	// private final S8Dependencies dependencies;

	/**
	 * 
	 * @param module
	 * @throws IOException
	 */
	public AlModule(String target, Class<?> rootClass, S8ModuleParamsSetter setter) {
		super();

		this.target = target;

		this.rootClass = rootClass;

		AlModuleParameters params = new AlModuleParameters();
		setter.set(params);


		/* <static-assets> */
		this.hasStaticAssets = params.hasSvcAssets;
		this.staticAssetsLocalPathname = params.svcAssetsLocalPathname;
		/* </static-assets> */

		webSources = params.hasWebSources ? new AlWebSources(this, params.isWebSourcesLoadingDisplayed) : null;

		webAssets = params.webAssetsRootPathname != null
				? new S8WebAssets(Path.of(params.webAssetsRootPathname), params.isWebSourcesLoadingDisplayed)
				: null;

		codebase = params.codebase;

		S8Env.LOCAL.getDevRootPath();

		// dependencies = new S8Dependencies(module);

	}

	/**
	 * 
	 * @return
	 * @throws IOException
	 */
	@Override
	public Path getStackPath() throws IOException {
		return S8Env.LOCAL.getRootPath(getState()).resolve(getTarget());
	}

	/**
	 * 
	 * @return
	 * @throws IOException
	 */
	@Override
	public Path getStaticAssetsLocalPath() throws IOException {
		if (!hasStaticAssets) {
			throw new IOException("The " + target + " module has no static assets.");
		}
		return S8Env.LOCAL.getRootPath(getState()).resolve(target).resolve(staticAssetsLocalPathname);
	}

	/**
	 * 
	 * @return
	 * @throws IOException
	 */
	public synchronized S8State getState() throws IOException {
		if (!isModeResolved) {

			// Get the physical location (JAR or directory)

			URL location = rootClass.getProtectionDomain().getCodeSource().getLocation();

			//System.out.println("Module loaded from: " + location);

			// Convert to Path (more convenient)
			if (location == null) {
				throw new IOException("The " + target + " module location cannot be discovered.");
			}

			try {
				Path path = Paths.get(location.toURI());

				if (path.startsWith(S8Env.LOCAL.getProdRootPath())) {
					mode = S8State.STACK;
				} else if (path.startsWith(S8Env.LOCAL.getDevRootPath())) {
					mode = S8State.CODEBASE;
				} else {
					throw new IOException("The " + target + " module location cannot be discovered.");
				}

			} catch (URISyntaxException e) {
				e.printStackTrace();
				throw new IOException(
						"The " + target + " module location cannot be discovered, due to : " + e.getMessage());
			}
			
			isModeResolved = true;
		}
		return mode;
	}

	/**
	 * 
	 * @return the applicable name for pathname, jar naming, etc.
	 */
	@Override
	public String getTarget() {
		return target;
	}


	/**
	 * 
	 * @return true if this module has web sources, false otherwise
	 */
	@Override
	public boolean hasWebSources() {
		return webSources != null;
	}

	/**
	 * 
	 * @return
	 * @throws IOException
	 */
	@Override
	public S8WebSources getWebSources() throws IOException {
		if (webSources == null) {
			throw new IOException("This module has no web sources : " + target);
		}
		return webSources;
	}

	/**
	 * 
	 * @return true if this module has web sources, false otherwise
	 */
	@Override
	public boolean hasWebAssets() {
		return webAssets != null;
	}

	/**
	 * 
	 * @return
	 * @throws IOException
	 */
	@Override
	public S8WebAssets getWebAssets() throws IOException {
		if (webAssets == null) {
			throw new IOException("This module has no web assets : " + target);
		}
		return webAssets;
	}

	/**
	 * 
	 * @return
	 */
	@Override
	public boolean hasStaticAssets() {
		return hasStaticAssets;
	}

	
	@Override
	public AlCodebase getCodebase() {
		return codebase;
	}

	@Override
	public S8Grade getGrade() {
		// TODO Auto-generated method stub
		return null;
	}

}
