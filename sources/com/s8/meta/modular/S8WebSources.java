package com.s8.meta.modular;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.MODULE)
public @interface S8WebSources {
	
	
	/**
	 * 
	 * @return the path exposed to the web
	 */
	public String webPath();

	
	/**
	 * 
	 * @return the local pathname to find the web sources
	 */
	public String localPathname() default "web-sources";
 }