package com.s8.meta.aluminium.modular;

public class S8ModuleException extends Exception {

	private static final long serialVersionUID = 2687544534691789767L;

	
	public final String module;

	public S8ModuleException(Module module, String message) {
		super(message + " @" + module.getName());
		this.module = module.getName();
	}
	
	
}
