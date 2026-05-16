package com.s8.meta.env.modular;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.s8.meta.env.environment.S8Env;
import com.s8.meta.env.environment.S8Mode;

/**
 * 
 */
public class S8Module {

	public final static String DECLARED_MODULE_FIELD = "MODULE";

	private final Class<?> rootClass;

	private final String target;

	private final String version;

	private final boolean hasStaticAssets;

	private final String staticAssetsLocalPathname;

	private final S8WebSources webSources;

	private final S8WebAssets webAssets;

	private final S8Codebase codebase;

	private boolean isModeResolved;

	private S8Mode mode;

	// private final S8Manifest manifest;

	// private final S8Dependencies dependencies;

	/**
	 * 
	 * @param module
	 * @throws IOException
	 */
	public S8Module(String target, Class<?> rootClass, S8ModuleParamsSetter setter) {
		super();

		this.target = target;

		this.rootClass = rootClass;

		S8ModuleParameters params = new S8ModuleParameters();
		setter.set(params);

		this.version = params.version;

		/* <static-assets> */
		this.hasStaticAssets = params.hasSvcAssets;
		this.staticAssetsLocalPathname = params.svcAssetsLocalPathname;
		/* </static-assets> */

		webSources = params.hasWebSources ? new S8WebSources(this, params.isWebSourcesLoadingDisplayed) : null;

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
	public Path getStackPath() throws IOException {
		return S8Env.LOCAL.getStackPath(getMode()).resolve(getTarget());
	}

	/**
	 * 
	 * @return
	 * @throws IOException
	 */
	public Path getStaticAssetsLocalPath() throws IOException {
		if (!hasStaticAssets) {
			throw new IOException("The " + target + " module has no static assets.");
		}
		return S8Env.LOCAL.getStackPath(getMode()).resolve(target).resolve(staticAssetsLocalPathname);
	}

	/**
	 * 
	 * @return
	 * @throws IOException
	 */
	public synchronized S8Mode getMode() throws IOException {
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
					mode = S8Mode.PROD;
				} else if (path.startsWith(S8Env.LOCAL.getDevRootPath())) {
					mode = S8Mode.DEV;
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
		return webSources != null;
	}

	/**
	 * 
	 * @return
	 * @throws IOException
	 */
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
	public boolean hasWebAssets() {
		return webAssets != null;
	}

	/**
	 * 
	 * @return
	 * @throws IOException
	 */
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
	public boolean hasStaticAssets() {
		return hasStaticAssets;
	}

	public S8Codebase getCodebase() {
		return codebase;
	}

}
