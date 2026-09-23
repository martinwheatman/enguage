package org.enguage.signs.sign.interpretant.intentions.hooks;

public class HookType {
	private HookType() {}
	public  static final String   RUN_HOOK = "run";		// external code/program
	public  static final String    DO_HOOK = "perform"; // internal code/class
	public  static final String REPLY_HOOK = "reply";	// Referent object
	public  static final String FNLLY_HOOK = "finally";	// housekeeping
}
