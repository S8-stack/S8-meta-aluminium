package com.s8.meta.aluminium.modular;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.jar.Manifest;

import com.s8.tools.env.Mode;

class S8Manifest {


	private final Module module;
	
	private boolean isLoaded = false;

	private Mode mode;
	
	
	public S8Manifest(Module module) {
		super();
		this.module = module;
	}
	
	

	/**
	 * 
	 * @return
	 */
	public Mode getMode() {
		load();
		return mode;
	}
	
	/**
	 * 
	 */
	private synchronized void load() {
		if(!isLoaded) {
			if(module.isNamed()) {

				ClassLoader loader = module.getClassLoader();

				URL manifestUrl = loader.getResource("META-INF/MANIFEST.MF");

				if (manifestUrl != null) {
					try (InputStream is = manifestUrl.openStream()) {

						Manifest manifest = new Manifest(is);

						String modeTag = manifest.getMainAttributes().getValue("Build-Mode");

						mode = modeTag != null ? Mode.parse(modeTag) : Mode.CODEBASE;

					} catch (IOException e) {
						e.printStackTrace();
						mode = Mode.UNDEFINED;
					}
				}
				else {

					/* by default, assume dev mode */
					mode = Mode.CODEBASE;
				}
			}
			else {
				mode = Mode.UNDEFINED;
			}


			isLoaded = true;
		}
	}
	
	
}
