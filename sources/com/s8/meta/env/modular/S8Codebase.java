package com.s8.meta.env.modular;

import java.util.ArrayList;
import java.util.List;


/**
 * 
 */
public class S8Codebase {


	/**
	 * 
	 */
	private List<Class<?>> rowClasses;
	
	
	/**
	 * 
	 */
	private List<Class<?>> spaceClasses;

	
	/**
	 * 
	 */
	private List<Class<?>> repoClasses;
	

	public S8Codebase() {
		super();
	}
	
	
	public S8Codebase(Class<?>[] rowClasses, Class<?>[] spaceClasses, Class<?>[] repoClasses) {
		
		if(rowClasses != null) { 
			this.rowClasses = new ArrayList<>(); 
			for(Class<?> objectClass : rowClasses) { this.rowClasses.add(objectClass); }
		}
		
		if(spaceClasses != null) { 
			this.spaceClasses = new ArrayList<>(); 
			for(Class<?> objectClass : spaceClasses) { this.spaceClasses.add(objectClass); }
		}
		
		if(repoClasses != null) { 
			this.repoClasses = new ArrayList<>(); 
			for(Class<?> objectClass : repoClasses) { this.repoClasses.add(objectClass); }
		}
	}


	public void addRowClass(Class<?> objectClass) {
		if(rowClasses == null) { rowClasses = new ArrayList<>(); }
		this.rowClasses.add(objectClass);
	}

	
	/**
	 * 
	 * @param objectClasses
	 */
	public void addRowClasses(Class<?>... objectClasses) {
		if(rowClasses == null) { rowClasses = new ArrayList<>(); }
		for(Class<?> objectClass : objectClasses) { this.rowClasses.add(objectClass); }
	}
	
	public void addSpaceClass(Class<?> objectClass) {
		if(spaceClasses == null) { spaceClasses = new ArrayList<>(); }
		this.spaceClasses.add(objectClass);
	}
	

	/**
	 * 
	 * @param objectClasses
	 */
	public void addSpaceClasses(Class<?>... objectClasses) {
		if(spaceClasses == null) { spaceClasses = new ArrayList<>(); }
		for(Class<?> objectClass : objectClasses) { this.spaceClasses.add(objectClass); }
	}

	
	public void addRepoClass(Class<?> objectClass) {
		if(repoClasses == null) { repoClasses = new ArrayList<>(); }
		this.repoClasses.add(objectClass);
	}

	
	/**
	 * 
	 * @param objectClasses
	 */
	public void addRepoClasses(Class<?>... objectClasses) {
		if(repoClasses == null) { repoClasses = new ArrayList<>(); }
		for(Class<?> objectClass : objectClasses) { this.repoClasses.add(objectClass); }
	}


	
	/**
	 * 
	 * @param additional
	 */
	public void merge(S8Codebase additional) {
		
		if(additional.rowClasses != null) {
			if(rowClasses == null) { rowClasses = new ArrayList<>(); }
			for(Class<?> objectClass : additional.rowClasses) { this.rowClasses.add(objectClass); }
		}
		
		if(additional.spaceClasses != null) {
			if(spaceClasses == null) { spaceClasses = new ArrayList<>(); }
			for(Class<?> objectClass : additional.spaceClasses) { this.spaceClasses.add(objectClass); }
		}
		
		if(additional.repoClasses != null) {
			if(repoClasses == null) { repoClasses = new ArrayList<>(); }
			for(Class<?> objectClass : additional.repoClasses) { this.repoClasses.add(objectClass); }
		}
	}
	
	

	
	/**
	 * 
	 * @return
	 */
	public Class<?>[] getRowClasses() {
		return rowClasses != null ? rowClasses.toArray(n -> new Class<?>[n]) : new Class<?>[0];
	}
	
	
	
	/**
	 * 
	 * @return
	 */
	public Class<?>[] getSpaceClasses() {
		return spaceClasses != null ? spaceClasses.toArray(n -> new Class<?>[n]) : new Class<?>[0];
	}
	
	
	/**
	 * 
	 * @return
	 */
	public Class<?>[] getRepoClasses() {
		return repoClasses != null ? repoClasses.toArray(n -> new Class<?>[n]) : new Class<?>[0];
	}
	
}
