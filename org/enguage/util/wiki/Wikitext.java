package org.enguage.util.wiki;

import org.enguage.sign.interpretant.Felicity;
import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;
import org.enguage.util.audit.Audit;
import org.enguage.util.html.Attribution;
import org.enguage.util.html.Html;
import org.enguage.util.html.HtmlStream;
import org.enguage.util.strings.Strings;

public class Wikitext {
	
	public  static final int      ID = 277584377;
	private static final String NAME = "Wikitext";
	private static final Audit audit = new Audit( NAME );
	
	/* Text   : is an html table with the class="infobox vcard"
	 *          it is a 2 column table of th and td tags.
	 *          This class reads and presents it as an Attributes list.
	 *          E.g.:  Section title:     paragraphs
	 *          +-----------------------+----------------------------+
	 *          |                       | <p>Barack Hussein Obama... |
	 *          +-----------------------+----------------------------+
	 *          |                       | <p>                        |
	 *          +-----------------------+----------------------------+
	 *          | <h3> Early Life </h3> | <p>                        |
	 *          +-----------------------+----------------------------+
	 *          |                       | <p>...                            |
	 *          
	 * For testing, see:- get_the-page_from-.entry
	 */
	
	private final String fname;
	private final Attributes attrs;

	private final String topic; // e.g. "Queen Elizabeth The Second"
	public  String topic() {return topic;}
	private static String decodeTopic( String fname ) {
		// fname = "./selftest/wikipedia/Queen_Elizabeth_The_Second.html"
		// return "Queen Elizabeth The Second"
		String[] source = fname.split( "\\." );
		String[]   path = source[ source.length - 2 ].split( "/" );
		String    topic = path[ path.length - 1 ];
		return topic.replace( "_", " " );
	}
	
	private final String source;
	public  String source() {return source;}
	private static String decodeSource( String fname ) {
		// "./selftest/wikipedia/topic.html" => "wikipedia"
		String[] source = fname.split( "/" );
		// can't be certain of the length of the path...
		// ...so take if from the end!
		return source[ source.length - 2 ];
	}
	
	private String attrName = "intro";
	
	private Attributes doP( HtmlStream hs ) {
		Attributes ats    = new Attributes();
		audit.in( "doP", "" );
		
		Strings value     = hs.getText();
		boolean appending = true;
		
		Html html = hs.getHtml();
		while (!html.isEmpty() &&
				!(html.type() == Html.Type.END &&
				  html.name().equalsIgnoreCase("p")))
		{
			if (appending)
				value.addAll( hs.getText());
			
			html = hs.getHtml();
			if (html.name().equals( "sup" ))
				appending = html.type() == Html.Type.END;
		}
		if (!value.isEmpty())
			ats.add( new Attribute( attrName, value.toString() ));
		
		audit.out( ats );
		return ats;
	}
	private String doHeader( HtmlStream hs, String tagName ) {
		audit.in( "doHeader", "" );
		Strings strs = hs.getText();
		Html html = hs.getHtml();
		while (!html.isEmpty()  &&
				!(html.type() == Html.Type.END &&
				  html.name().equals(tagName)))
		{
			strs.addAll( hs.getText() );
			html = hs.getHtml();
		}
		return audit.out( strs.toString() );
	}
	private Attributes doHtml( HtmlStream hs ) {
		Attributes as = new Attributes();
		Html html = hs.getHtml();
		audit.in( "doHtml", "html="+ html );
		
		boolean parasfound = false;  // 'Contents' header is before paras
		
		while (!html.isEmpty()  &&
				!(html.type() == Html.Type.END &&
				  html.name().equalsIgnoreCase("html")))
		{
			if (parasfound &&
				(html.name().equalsIgnoreCase( "h2" ) ||
				 html.name().equalsIgnoreCase( "h3" ) ||
				 html.name().equalsIgnoreCase( "h4" )   ) &&
				 html.type() != Html.Type.END)
			{
				attrName = doHeader( hs, html.name() );
				
			} else if (html.name().equalsIgnoreCase(  "p" ) &&
					   html.type() != Html.Type.END)
			{
				parasfound = true;
				as.addAll( doP( hs ));
			} else
				hs.getText();
			
			html = hs.getHtml();
		}
		audit.out( as );
		return as;
	}
	
	private Wikitext( String fn ) {
		fname  = fn;
		attrs  = doHtml( new HtmlStream( fname ));
		topic  = decodeTopic(  fname );
		source = decodeSource( fname );
	}
	
	private       boolean isaDisabiguationPage() {return attrs.size() == 1;}
	
	public static Strings perform( Strings args ) {
		// args = [ '<cmd>', ... , '"<page>"' ]
		audit.in( "perform", "args="+ args.toString( Strings.SQCSV ));
		Strings    rc = Felicity.dnu( "infobox perform "+ args );
		String    cmd = args.remove( 0 );
		String  fname = Strings.trim( args.remove( args.size()-1 ), '"' );
		
		Wikitext text = new Wikitext( fname );
		
		if (text.isaDisabiguationPage())
			rc = Disambiguation.disambiguate( cmd, args, fname );

		else {
			Attribution.source( text.source() ); // e.g. wikipedia
			if (cmd.equals( "get" )) {
				rc = new Strings( text.attrs.value( "intro" ));
				/* need to:
				 *     compress abbreviations. In Strings()? e.g. "U.S."
				 *     compress hyphenated words "mid-to-late".
				 *     remove names are replace with pronouns. Config!
				 */
				rc = Strings.copyUntil( rc.listIterator(), "." );
		}	}
		
		audit.out( rc );
		return rc;
}	}
