package com.s8.meta.modular;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Path;
import java.util.jar.Manifest;

import com.s8.meta.environment.S8Env;
import com.s8.meta.environment.S8Mode;


/**
 * 
 */
public class S8ModuleProps {
	
	
	private final Module module;
	
	private final String name;
	
	private final String target;
	
	private final String version;
	
	private final boolean hasWebSources;
	
	private final String webPath;

	private final String webSourcesLocalPathname;
	
	private final boolean hasStaticAssets;
	
	public final String staticAssetsLocalPathname;
	
	private boolean isLoaded = false;
	
	private S8Mode mode;
	
	
	/**
	 * 
	 * @param module
	 * @throws IOException
	 */
	S8ModuleProps(Module module) throws IOException {
		super();
		
		this.module = module;
		this.name = module.getName();
		
		/* <properties> */
		S8Module moduleProperties = module.getAnnotation(S8Module.class);
        if (moduleProperties != null) {
        	this.target = moduleProperties.target();
        	this.version = moduleProperties.version();
        } else {
            throw new IOException("Invalid module: "+name+". @S8ModuleProperties is a mandatory annotation.");
        }
		/* </properties> */
        
        
        /* <web-sources> */
        S8WebSources webSources = module.getAnnotation(S8WebSources.class);        
        if (webSources != null) {
        	 this.hasWebSources = true;
             this.webPath = webSources.webPath();
             this.webSourcesLocalPathname = webSources.localPathname();
        } else {
            this.hasWebSources = false;
            this.webPath = null;
            this.webSourcesLocalPathname = null;
        }
    	/* </web-sources> */
        
        /* <static-assets> */
        S8StaticAssets staticAssets = module.getAnnotation(S8StaticAssets.class);        
        if (staticAssets != null) {
        	 this.hasStaticAssets = true;
             this.staticAssetsLocalPathname = staticAssets.localPathname();
        } else {
        	 this.hasStaticAssets = false;
             this.staticAssetsLocalPathname = null;
        }
    	/* </static-assets> */
	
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
		load();
		return mode;
	}
	

	
	/**
	 * 
	 * @return module name according to java convention
	 */
	public String getJavaName() {
		return name;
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
	private synchronized void load() {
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

	

}
