package org.enguage.util.objectspace;

import org.enguage.Assets;
import org.enguage.signs.sign.interpretant.intentions.hooks.Perform;
import org.enguage.signs.sign.referent.Felicity;
import org.enguage.signs.sign.symbol.when.Day;
import org.enguage.signs.sign.symbol.when.When;
import org.enguage.util.Strings;
import org.enguage.util.audit.Audit;

public class Temporal {
	
	public  static final String NAME = "temporal";
	public  static final int      ID = 240152112; //Strings.hash( NAME )
	private static      Audit audit = new Audit( NAME );
	
	private static Strings concepts = new Strings();
	public  static boolean isConcept( String s) { return concepts.contains( s ); }
	public  static void   addConcept( String s ) {if (!concepts.contains( s )) concepts.add( s );}
	public  static void   addConcepts( Strings ss) {for (String s : ss) addConcept( s );}

	public  static String list() { return concepts.toString( Strings.CSV );}
	
	private static Strings doSet( Strings args ) {
		Strings rc = Felicity.okay();
		String arg = args.remove( 0 );
		if ( arg.equals( "future" ))
			When.futureIs();
		else if ( arg.equals( "past" ))
			When.pastIs();
		else if ( arg.equals( "present" ))
			When.presentIs();
		else
			rc = Felicity.notOkay( arg +" is an unknown temporal descriptor");
		return rc;
	}
	public static Strings perform( Strings args ) {
		audit.in( "interpret", args.toString() );
		Strings rc = Felicity.notOkay( "no temporal argument"); // Perform.S_IGNORE
		if (!args.isEmpty()) {
			String cmd = args.remove( 0 );
			rc = Felicity.okay();
			if (args.isEmpty()) {
				if (cmd.equals( "addCurrent" ))
					addConcept( Variable.get( Assets.NAME ));
				else
					rc = Perform.unknownCommand( cmd, NAME );
			} else if (cmd.equals( "dayOfWeek" )) {
				When w = Day.getWhen( args );
				rc = w == null ?
						Felicity.notOkay( args +" is not a day of the week" ) :
						new Strings( Day.name( w.from().moment() ));
			} else if (cmd.equals( "set" )) {
				rc = doSet( args );
				
			} else if (cmd.equals( "add" ))
				addConcepts( args );
			else
				rc = Perform.unknownCommand( cmd, NAME );
		}
		return audit.out( new Strings( rc ));
	}
	public static void main( String[] args ) {
		audit.debug( perform( new Strings( "dayOfWeek 1225" )));
}	}
