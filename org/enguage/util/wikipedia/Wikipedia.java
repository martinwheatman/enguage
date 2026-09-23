package org.enguage.util.wikipedia;

import org.enguage.signs.sign.referent.Attribution;
import org.enguage.signs.sign.referent.Felicity;
import org.enguage.util.Strings;
import org.enguage.util.audit.Trace;
import org.enguage.util.html.HtmlText;
import org.enguage.util.html.Paragraph;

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
			
			HtmlText text = new HtmlText( fname );
			Attribution.source( text.source() ); // e.g. 'wikipedia' -- tautology ?
			
			//If HTML still gets through, create attributes file...
			//Fs.stringToFile( text.source()+"."+text.topic()+".txt", text.attrs().toString( "\n" ))
			
			if (Disambiguation.isaDisabiguationPage( text.attrs() ))
				rc = Disambiguation.disambiguate( cmd, args, fname );
	
			else if (cmd.equals( "get" )) // get first sentence...
				rc = new Strings()
						.append(
							new Paragraph(
									text.attrs().get( 0 ).value()
							).sentence( 0 )
						 );
			else
				rc = Felicity.notOkay( "wikipedia text get <topic>" );
		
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
