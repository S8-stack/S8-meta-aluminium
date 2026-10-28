package com.s8.meta.aluminium.modular;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.jar.Manifest;

import com.s8.tools.env.S8State;

class S8Manifest {


	private final Module module;
	
	private boolean isLoaded = false;

	private S8State mode;
	
	
	public S8Manifest(Module module) {
		super();
		this.module = module;
	}
	
	

	/**
	 * 
	 * @return
	 */
	public S8State getMode() {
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

						mode = modeTag != null ? S8State.parse(modeTag) : S8State.CODEBASE;

					} catch (IOException e) {
						e.printStackTrace();
						mode = S8State.UNDEFINED;
					}
				}
				else {

					/* by default, assume dev mode */
					mode = S8State.CODEBASE;
				}
			}
			else {
				mode = S8State.UNDEFINED;
			}


			isLoaded = true;
		}
	}
	
	
}
