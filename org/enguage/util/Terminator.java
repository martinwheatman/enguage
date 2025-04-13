package org.enguage.util;

import java.util.ListIterator;

public class Terminator {
	
	private Terminator() {}
	
	private static Strings terminators = new Strings( ". ? !" );
	public  static Strings terminators() {return terminators;}
	public  static void    terminators(Strings t) {terminators = t;}
	
	private static boolean isTerminator( char ch ) {
		return ch == '.' || ch == '?' || ch == '!';
	}
	private static boolean isTerminated( String a ) {
		return isTerminator( a.charAt( a.length() - 1 ));
	}
	public static String stripTerminator(String s) {
		return isTerminated( s ) ? s.substring(0, s.length()-1) : s;
	}
	public static Strings stripTerminators(Strings strs) {
		Strings stripped = new Strings();
		ListIterator<String> lis = strs.listIterator();
		while (lis.hasNext()) {
			String s = lis.next();
			if (isTerminated( s ))
				stripped.append( stripTerminator( s ));
		}
		return stripped;
	}

	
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
	public static Strings addTerminator( Strings a, String terminator ) {
		a.add( terminators.contains( terminator ) ? terminator : terminators.get( 0 ));
		return a;
	}
	public static Strings addTerminator( Strings a ) {
		return addTerminator( a, terminators.get( 0 ));
}	}
