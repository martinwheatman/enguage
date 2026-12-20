package org.enguage.util.audit;

public class Test {
	
	private Test(){}
	
	private static int  numberIgnored = 0;
	public  static void ignore() {numberIgnored++;}
	public  static void ignore(String s) {Audit.log( s ); ignore();}
	
	private static int  numberOfExpected = 0;
	private static int  numberOfAlts     = 0;
	public  static int  numberOfTests() {return numberOfExpected + numberOfAlts;}
	public  static void pass() {numberOfExpected++;}
	public  static void pass( String msg ) {Audit.log( msg ); numberOfExpected++;}
	public  static void passAlts( String msg ) {Audit.log( msg ); numberOfAlts++;}
	
	public  static void passed() {
		Audit.log( "+++ "
			 + (numberIgnored==0?"ALL ":"")
			 + numberOfTests()
			 + " tests "
			 + (numberOfAlts==0 ? "" : "(split: "+numberOfExpected+"/"+numberOfAlts+") ")
			 + (numberIgnored==0 ?
			 	"passed ":
				"PASSED (plus "
				+ numberIgnored
				+ " IGNORED)"
			   )
			 + " in "
			 + Audit.interval()
			 + "ms +++"
		);
}	}
