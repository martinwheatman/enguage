package org.enguage.wikipedia;

import org.enguage.sign.interpretant.Felicity;
import org.enguage.util.Strings;
import org.enguage.util.audit.Trace;
import org.enguage.util.html.Attribution;

public class Wikipedia {
	
	private Wikipedia() {}
	
	public  static final int      ID = 277584273;
	private static final String NAME = "Wikipedia";
	private static final Trace trace = new Trace( NAME );

	private static final class InfoboxCmd {
		public  static final String      GET =        "get";
		public  static final String LIST_VAL = "listValues";
		public  static final String LIST_HDR = "listHeader";
		public  static final String    GROUP =      "group";
	}
	
	private static Strings getText( String cmd, Wikitext text ) {
		Strings rc = Felicity.notOkay( "wikipedia wikitext get <topic>" );
		Attribution.source( text.source() ); // e.g. wikipedia
		if (cmd.equals( "get" )) {
			rc = new Strings( text.attrs().value( "intro" ));
			/* need to:
			 *     compress abbreviations. In Strings()? e.g. "U.S."
			 *     compress hyphenated words "mid-to-late".
			 *     remove names are replace with pronouns. Config!
			 */
			rc = Strings.copyUntil( rc.listIterator(), "." );
		}
		return rc;
	}
	
	public static Strings perform( Strings args ) {
		Strings rc = Felicity.dnu( "wikipedia "+ args );
		trace.in( "perform", "args=["+ args.toString( Strings.SQCSV )+"]");

		String fname = Strings.trim( args.remove( args.size() - 1 ), '"' );
		String cmd = args.remove( 0 );
		if (cmd.equals( "disambiguation" )) {
			
			cmd = args.remove( 0 );
			if (cmd.equals( "query" ))
				rc = Disambiguation.disambiguationQuery( fname );
			
			
		} else if (cmd.equals( "text" )) {
			
			cmd = args.remove( 0 );
			Wikitext text = new Wikitext( fname );
			
			if (text.isaDisabiguationPage())
				rc = Disambiguation.disambiguate( cmd, args, fname );
	
			else
				rc = getText( cmd, text );
		
		
		} else if (cmd.equals( "infobox" )) {
			
			cmd = args.remove( 0 );
			InfoBox ib = new InfoBox( fname );
			Attribution.source( ib.source() ); // e.g. wikipedia
			
			if      (cmd.equals( InfoboxCmd.GET      ))
				// get VALUE PAGE
				rc = ib.doGet( args );
			
			else if (cmd.equals( InfoboxCmd.GROUP    ))
				// group GROUP NAME PAGE
				rc = ib.doGroup( args );
				
			else if (cmd.equals( InfoboxCmd.LIST_HDR ))
				// listHeader PAGE
				rc = ib.doListHdr( args );
				
			else if (cmd.equals( InfoboxCmd.LIST_VAL ))
				// listValues PAGE
				rc = ib.doListVal();
		}
		return trace.out( rc );
}	}
