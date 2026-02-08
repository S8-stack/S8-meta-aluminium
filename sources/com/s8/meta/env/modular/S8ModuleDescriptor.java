package com.s8.meta.env.modular;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.MODULE)
public @interface S8ModuleDescriptor {
	

	public final static String DEFAULT_WEB_SOURCES_PATHNAME = "web-sources";
	
	public final static String DEFAULT_STATIC_ASSETS_PATHNAME = "static-assets";

	
	/**
	 * the target name of the module
	 * @return
	 */
    //public String target(); // e.g., "dev" or "production"
    
    //public String version() default "1.0";
    
    
    public Class<?> def(); // e.g., "dev" or "production"
    
    
}