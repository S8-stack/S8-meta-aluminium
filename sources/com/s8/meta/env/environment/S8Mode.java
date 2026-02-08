package com.s8.meta.env.environment;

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

	
	

	public static S8Mode parse(String prop) {
		switch(prop) {
		
		case "dev" :
		case "d" :
		case "Dev" :
		case "DEV" :
			return S8Mode.DEV;

		case "prod" :
		case "p" :
		case "Prod" :
		case "PROD" :
			return S8Mode.PROD;


		default :  return S8Mode.UNDEFINED;
		}

	}
}
