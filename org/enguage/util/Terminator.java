package org.enguage.util;

public class Terminator {
	
	private Terminator() {}
	
	private static Strings terminators = new Strings( ". ? !" );
	public  static Strings terminators() {return terminators;}
	public  static void    terminators(Strings t) {terminators = t;}
	
	
	public  static boolean isTerminator(   String s ) {
		return terminators.contains( s );
	}
	private static boolean isTerminated(   Strings a ) {
		return isTerminator( a.get( a.size() - 1 ));
	}
	public static Strings stripTerminator( Strings a ) {
		// ["what", "do", "i", "need."] => [ ... , "need", "."]
		a = a.normalise();
		
		if (isTerminated( a ))
			a.remove( a.size() - 1 );
		
		return a;
	}
	public static String stripTerminator( String s ) {
		Strings a = new Strings( s );
		a = stripTerminator( a );
		return a.toString();
	}
	public static Strings addTerminator( Strings a, String terminator ) {
		a.add( terminators.contains( terminator ) ? terminator : terminators.get( 0 ));
		return a;
	}
	public static Strings addTerminator( Strings a ) {
		return addTerminator( a, terminators.get( 0 ));
}	}
