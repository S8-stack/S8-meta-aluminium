package com.s8.meta.modular;

public enum S8Mode {

	UNDEFINED {
		@Override
		public boolean isJar() {
			return false;
		}
	},
	
	DEV {
		@Override
		public boolean isJar() {
			return false;
		}
	},
	

	PROD {
		@Override
		public boolean isJar() {
			return true;
		}
	};

	public abstract boolean isJar();

}
