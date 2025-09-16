package com.s8.meta.modular;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.MODULE)
public @interface S8StaticAssets {
	
	/**
	 * 
	 * @return the local pathname to find the web sources
	 */
	public String localPathname() default "static-assets";
 }