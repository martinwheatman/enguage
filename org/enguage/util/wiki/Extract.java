package org.enguage.util.wiki;

import java.util.ListIterator;

import org.enguage.sign.interpretant.Felicity;
import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;
import org.enguage.util.audit.Trace;
import org.enguage.util.html.Html;
import org.enguage.util.html.HtmlStream;
import org.enguage.util.strings.Strings;
import org.enguage.util.sys.Fs;

public class Extract {
	private Extract() {} // needs a 'static' class modifier for Java :^)
	
	public  static final int      ID = 70738021;
	private static final String NAME = "Extract";
	private static final Trace trace = new Trace( NAME );

	// This needs to be able to supply attributes like 
	// HtmlTable.doHtml() and Wikitext.doHtml().
	// Write them to a file for now.
	// Then retrieve the first line of born="value" 
	
	private static Attributes extract( Strings args, HtmlStream hs ) {
		// e.g. '"th=spouse"' or 'td' <empty value>
		Attributes as = new Attributes();
		trace.in( "extract", "args='"+ args +"'" );
		Html     html = hs.getHtml();
		
		// remove query string: th/born
		String[] attr = Strings.trim( args.remove( 0 ), '"').split( "/" );
		String   name = attr[ 0 ];
		Strings value = new Strings();
		if (attr.length == 2)
				value = new Strings( attr[ 1 ]);
		
		//Audit.log( "name="+ name +", value="+ value )
		
		while (!html.isEmpty()) {
			
			if (html.name().equalsIgnoreCase( name ) &&
				html.type() != Html.Type.END)
			{
				// <tag><style ignore/>get this tag's full text</tag>
				Strings text = hs.getContent( name ); // ==> </name>

				if (value.isEmpty()) { // if we're looking for a value...
					if (!text.isEmpty()) {
						//Audit.log( "Adding: "+ name +"='"+ text +"'" )
						as.add( new Attribute( name, ""+text ));
						// ... and we're done.
						break;
					}
					
				// if not, go on to extract the next level
				} else if (text.equals( value )) 
					as.addAll( extract( args, hs ));
			}
			html = hs.getHtml();
		}
		trace.out();
		return as;
	}
	private static void expandParameters( ListIterator<String> ci ) {
		Attribute.skipNext(   ci ); // get
		Attribute.expandNext( ci ); // query="abc"    => abc
		Attribute.expandNext( ci ); // location="xyz" => xyz
	}
	public  static Strings perform( Strings args ) {
		Strings rc = new Strings( "no values found" );
		
		trace.IN( "perform", "args="+ args.toString( Strings.SQCSV ));
		if (!args.isEmpty()) {
			expandParameters( args.listIterator() );
			
			String fname = Strings.trim( args.remove( args.size()-1 ), '"' );
			if (args.isEmpty())
				rc = Felicity.notOkay( "empty query" );
			else {
				// Unwrap and run query...
				Attributes as = extract(
					new Strings( Strings.trim( args.get( 0 ), '"' ).split( " " )),
					new HtmlStream( fname )
				);
				
				if (!as.isEmpty()) {
					rc = new Strings( as.get( 0 ).value());
				}
		}	}
		return trace.OUT( rc );
}	}
