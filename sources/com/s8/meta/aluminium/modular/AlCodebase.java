package com.s8.meta.aluminium.modular;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.s8.api.meta.S8Codebase;


/**
 * 
 */
public class AlCodebase implements S8Codebase {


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
	

	public AlCodebase() {
		super();
	}
	
	
	public AlCodebase(Class<?>[] rowClasses, Class<?>[] spaceClasses, Class<?>[] repoClasses) {
		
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
	@Override
	public void merge(S8Codebase additional) {
		
		if(additional.hasRowClasses()) {
			if(rowClasses == null) { rowClasses = new ArrayList<>(); }
			additional.forEachRowClass(c -> this.rowClasses.add(c));
		}
		
		if(additional.hasSpaceClasses()) {
			if(spaceClasses == null) { spaceClasses = new ArrayList<>(); }
			additional.forEachSpaceClass(c -> this.spaceClasses.add(c));
		}
		
		if(additional.hasRepoClasses()) {
			if(repoClasses == null) { repoClasses = new ArrayList<>(); }
			additional.forEachRepoClass(c -> this.repoClasses.add(c));
		}
	}
	
	

	
	/**
	 * 
	 * @return
	 */
	@Override
	public Class<?>[] getRowClasses() {
		return rowClasses != null ? rowClasses.toArray(n -> new Class<?>[n]) : new Class<?>[0];
	}
	
	
	
	/**
	 * 
	 * @return
	 */
	@Override
	public Class<?>[] getSpaceClasses() {
		return spaceClasses != null ? spaceClasses.toArray(n -> new Class<?>[n]) : new Class<?>[0];
	}
	
	
	/**
	 * 
	 * @return
	 */
	@Override
	public Class<?>[] getRepoClasses() {
		return repoClasses != null ? repoClasses.toArray(n -> new Class<?>[n]) : new Class<?>[0];
	}


	@Override
	public void forEachRowClass(Consumer<Class<?>> consumer) {
		if(rowClasses != null) { rowClasses.forEach(consumer); }
	}


	@Override
	public void forEachSpaceClass(Consumer<Class<?>> consumer) {
		if(spaceClasses != null) { spaceClasses.forEach(consumer); }
	}


	@Override
	public void forEachRepoClass(Consumer<Class<?>> consumer) {
		if(repoClasses != null) { repoClasses.forEach(consumer); }
	}


	@Override
	public boolean hasRowClasses() {
		return rowClasses != null;
	}


	@Override
	public boolean hasSpaceClasses() {
		return spaceClasses != null;
	}


	@Override
	public boolean hasRepoClasses() {
		return repoClasses != null;
	}


	
}
