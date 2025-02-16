package org.enguage.util.wiki;

import java.util.ListIterator;

import org.enguage.repertoires.Repertoires;
import org.enguage.sign.factory.Written;
import org.enguage.sign.interpretant.Felicity;
import org.enguage.sign.object.Variable;
import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;
import org.enguage.util.audit.Trace;
import org.enguage.util.html.Attribution;
import org.enguage.util.html.HtmlStream;
import org.enguage.util.strings.Strings;

public class Extract {
	private Extract() {} // Java needs a 'static' class modifier :^)
	
	public  static final int      ID = 70738021;
	private static final String NAME = "Extract";
	private static final Trace trace = new Trace( NAME );

	public  static final String EXTRACT_CONCEPT = "InfoBoxGen";
	
	// This needs to be able to supply attributes like 
	// HtmlTable.doHtml() and Wikitext.doHtml().
	// Write them to a file for now.
	// Then retrieve the first line of born="value" 

	private static void expandParameters( ListIterator<String> ci ) {
		Attribute.expandNext( ci ); // get
		Attribute.expandNext( ci ); // query="abc"    => abc
		Attribute.expandNext( ci ); // location="xyz" => xyz
	}

	private static String topic; // e.g. "Queen Elizabeth The Second"
	public  static String topic() {return topic;}
	private static String decodeTopic( String pathname ) {
		// fname = "./selftest/wikipedia/Queen_Elizabeth_The_Second.html"
		// return "Queen Elizabeth The Second"
		// Think: "./selftest/wikipedia/Charles_A.Morris.html"
		trace.in( "decodeTopic", "path="+ pathname );
		String[] source = pathname.split( "/" );
		String    fname = source[ source.length - 1 ];
		Strings  topica = new Strings( fname.split( "\\." ));
		topica.remove( topica.size() - 1 );
		return trace.out( topica.toString().replace( "_", " " ));
	}

	private static String source = "";
	public  static String source() {return source;}
	
	private static void ensignOptions( String websrc, String name, Attributes opts ) {
		// "wikipedia", "height", ["architectural='300m'"]
		// ...create signs...
		for( Attribute a : opts) {
			// e.g. "tip height", "Architectural height", ... 
			Repertoires.signs().insert(
				new Written(
					"On \""+ a.name() +" "+ name +"\", "
					+ "reply \"According to "+ websrc +", "
					+ "the "+ a.name() +" "+ name 
					+ " of "+ topic +" is "+ a.value() +"\""
				).toSign(),
				EXTRACT_CONCEPT
			);
		}
	}
	private static Attributes listHdrValues( HtmlStream hs ) {
		Attributes opts = new Attributes();
		Attributes as = hs.getTags(
				new Strings( "th td" ),
				HtmlStream.quantifier.ALL
		);
		ListIterator<Attribute> li = as.listIterator();
		while (li.hasNext()) {
			Attribute name = li.next();
			if (li.hasNext()) {
				Attribute value = li.next();
				if (value.name().equals( "th" ))
					break;
				else
					opts.add( new Attribute( name.value(), value.value() ));
		}	}
		return opts;
	}
	private static Strings getInfoboxValue( String fname, String cmd, String type ) {
		/* Infobox: is an html table with the class="infobox vcard"
		 *      it is a 2 column table of th and td tags.
		 *      This class reads and presents it as an Attributes list.
		 *      E.g.:
		 *      +-----------------------+----------------------------+
		 *      |            Queen Elizabeth the Second              |
		 *      +-----------------------+----------------------------+
		 *      | Reign                 | <1st date>  --  <2nd date> |
		 *      +-----------------------+----------------------------+
		 *      |                                                    |
		 *      +-----------------------+----------------------------+
		 *      | Born                  | Princess Elizabeth of York |
		 *      |                       | 21 April 1926              |
		 *      |                       | Mayfair London England     |
		 *      +-----------------------+----------------------------+
		 *
		 *      +----------------------------------------------------+
		 *      |                      Height                        |
		 *      +-----------------------+----------------------------+
		 *      | Architectural         | 300m                       |
		 *      +-----------------------+----------------------------+
		 *      | Tip                   | 330m                       |
		 *      +-----------------------+----------------------------+
		 *      | Top Floor             | 276m                       |
		 *      +-----------------------+----------------------------+
		 *      
		 * doHtml() => header="Elizabeth II" Born="..." Died="..." ...
		 *      
		 * For testing, see:- get_the-page_from-.entry
		 */
		Strings rc;
		// info box value - looking for a th/td pair
		HtmlStream hs = new HtmlStream( fname );
		int n = hs.find( "th", new Strings( cmd ));
		
		if (n==-1)
			rc = Felicity.notOkay( "this "+ cmd +" tag was not found" );
		
		else {
			rc = hs.expectNext( "td",  type );
			
			if (Felicity.typeFromStrings(rc)==Felicity.Type.NO) {
				
				// On "no", we need to list the header values...
				Attributes opts = listHdrValues( hs );
				String value = cmd;
				ensignOptions( Attribution.decodeSource( fname ), cmd, opts );
				
				// ...and prompt user to say one of these options:
				// [ "tip height", "or", "Architectural height", "or", ... 
				rc = Felicity.notOkay( "did you mean "+ opts.names().toString( " ", " "+value +" or ", " "+ value ));
				
			} else if (Felicity.typeFromStrings(rc)==Felicity.Type.SOZ)
				rc = Felicity.notOkay( "tag not found" );
		}
		return rc;
	}
	private static Strings initials( Strings args ) {
		Strings rc = new Strings();
		StringBuilder word = new StringBuilder();
		for (String s : args )
			
			if (s.equals( "and" )) {
				rc.add( word.toString() );
				word = new StringBuilder();
				
			} else {
				if      (s.startsWith( "one" ))
					word.append( "1" );
				
				else if (s.startsWith( "two" ))
					word.append( "2" );
				
				else if (s.startsWith( "three" ))
					word.append( "3" );
				
				else
					word.append( s.substring( 0, 1 ));
			}
		rc.add( word.toString() );
		return rc;
	}

	private static Strings getWikiText( HtmlStream.quantifier quant, String fname, Strings args ) {
		Strings rc = new Strings();
		trace.in( "getAllWikiText", "Fname="+ fname +", args=["+ initials( args ) +"]");
		
		HtmlStream hs = new HtmlStream( fname );
		Attributes as = hs.getTags(
				initials( args ),
				quant
		);
		
		if (!as.isEmpty())
		{
			new Variable( "extract.attrs", as.toString( "\n" ));
			// try building : "extracted.attrs, 150 paragraphs and 7 "
			// + "header threes in file extracted.attrs" 
			rc = new Strings(
					quant==HtmlStream.quantifier.ONE ?
						as.get( 0 ).value()
						: "file is extract.attrs"
				 );
		}
		return trace.out( rc );
	}

	private static Strings getSentence( Strings para ) {
		/* need to:
		 *     compress abbreviations. In Strings()? e.g. "U.S."
		 *     compress hyphenated words "mid-to-late".
		 *     remove names are replace with pronouns. Config!
		 */
		return Strings.copyUntil( para.listIterator(), "." );
	}
	
	public  static Strings perform( Strings args ) {
		Strings rc = Felicity.notOkay( "no values found" );
		trace.in( "perform", "args="+ args.toString( Strings.SQCSV ));

		if (!args.isEmpty()) {
			// expand variables nm="val" => val, and vars in progString
			expandParameters( args.listIterator() );
			args.prepend( Variable.stringExpand( args.remove( 0 )));
			
			// unwrap fname
			String fname = Strings.trim( args.remove( args.size()-1 ), '"' );
			Attribution.source( Attribution.decodeSource( fname )); // e.g. wikipedia
			topic = decodeTopic( fname );
			
			if (args.isEmpty())
				rc = Felicity.notOkay( "this is an empty query" );
			
			else {
				String cmd = args.remove( 0 );
				if (cmd.equals( "one" ))
					rc = getSentence( 
							getWikiText( HtmlStream.quantifier.ONE, fname,  args )
						 );
					
				else if (cmd.equals( "all" )) 
					rc = getWikiText( HtmlStream.quantifier.ALL, fname, args );
					
				else if (!args.isEmpty()) {
					String type = args.get( 0 ); 
					if (type.equals( "value" ) ||
						type.equals(  "date" ) ||
						type.equals(  "name" ) ||
						type.equals( "place" )    )
					{
						rc = getInfoboxValue( fname, cmd, type );
					}
		}	}	}
		return trace.out( rc );
}	}
