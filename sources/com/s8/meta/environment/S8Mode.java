package com.s8.meta.environment;

public enum S8Mode {

	UNDEFINED("undefined") {
		@Override
		public boolean isJar() {
			return false;
		}
	},
	
	DEV("dev") {
		@Override
		public boolean isJar() {
			return false;
		}
	},
	
	
	PROD("prod") {
		@Override
		public boolean isJar() {
			return true;
		}
	};

	public abstract boolean isJar();
	
	
	public final String key;
	
	
	private S8Mode(String key) {
		this.key = key;
	}

}
