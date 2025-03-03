package org.enguage.wikipedia;

import org.enguage.repertoires.Repertoires;
import org.enguage.sign.Config;
import org.enguage.sign.factory.Written;
import org.enguage.sign.interpretant.Felicity;
import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;
import org.enguage.util.audit.Trace;
import org.enguage.util.html.HtmlDisambiguationPage;
import org.enguage.util.html.HtmlStream;
import org.enguage.util.html.Topic;

public class Disambiguation {
	
	public  static final int      ID = 51973248;
	private static final String NAME = "Disambiguation";
	private static final Trace trace = new Trace( NAME );
	//private static final Trace trace = new Trace( NAME )
	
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
	
	private static final String SEP = "@";

	private final String     fname;
	private final Attributes attrs;
	public        Attributes attrs() {return attrs;}

	private final String source;
	public        String source() {return source;}
	
	private static String decodeSource( String fname ) {
		// "./selftest/wikipedia/topic.html" => "wikipedia"
		String[] source = fname.split( "/" );
		// can't be certain of the length of the path...
		// ...so take if from the end!
		return source[ source.length - 2 ];
	}
	
	private Topic  topic; // e.g. "Queen Elizabeth The Second"
	

	private Disambiguation( String fn ) {
		fname  = fn;
		attrs  = HtmlDisambiguationPage.doHtml( new HtmlStream( fname ));
		topic  = new Topic(  fname );
		source = decodeSource( fname );
	}
	
	private static String query = "are you referring to";
	private static String query() {return query;}
	public  static void   query( String q ) {query = q;}
	
	private static final String DISAMB_CONCEPT = "disamb";
	
	private Strings ensignSections() {
		
		Strings sections = attrs().uniqOrderedNames();
		for (String section : sections )
			Repertoires.signs().insert(
				new Written( 
					"On \""+ section +"\""
					+", list the "+ section  
					+" from the "+ topic +" disambiguation page"
				).toSign().clarification( true ),
				DISAMB_CONCEPT
			);
		
		return Felicity.notOkay(
				"are you looking for "
				+ sections.toString( Config.orListFormat())
			);
	}
	private Strings ensignSection (Strings sectionName) {
		trace.in( "ensignSection", "sectionName=["+ sectionName.toString( Strings.SQCSV )+"]");
		Strings sa = new Strings();
			
		for (Attribute a : attrs()) {
			String name = a.name().trim();
			if (sectionName.contains( name )) {
				String[] strs = a.value().split( SEP );
				String cleanlySpoken = strs[0]
						.replace(".", "")
						.replace(",", "" )
						.toLowerCase(); 
				
				sa.append( cleanlySpoken  );
				Repertoires.signs().insert(
					new Written( 
						"On \""+ cleanlySpoken +"\":"
						+ "get the \""+ strs[0] +"\" web page from wikipedia;"
						+ "if not, reply \"sorry, this page at LOCATION was not found\";"
						+ "set page to ... ;"
						+ "get the wikitext for "+ strs[0] +"."
					).toSign().clarification( true ),
					DISAMB_CONCEPT
				);
		}	}
		Strings rc = Felicity.notOkay(
						query()
						+ " "
						+ sa.toString( Config.orListFormat())
					);
		return trace.out( rc );
	}
	public static Strings disambiguationQuery( String fname ) {
		trace.in( "disabiguationQuery", "fname="+ fname );
		Wikitext w = new Wikitext( fname );
		return trace.out (w.isaDisabiguationPage()?
				Felicity.yes( "it is" ):
				Felicity.no("it isn't"));
	}
	public static Strings disambiguate( String cmd, Strings args, String fname ) {
		Strings rc;
		trace.in( "disambiguate", "args=["+ args.toString( Strings.DQCSV ) +"]");
		
		Disambiguation d = new Disambiguation( fname );
		
		if (cmd.equals( "get" ))
			rc = d.ensignSections();
		
		else if (cmd.equals( "list" ))
			rc = d.ensignSection( args ); 
		
		else
			rc = Felicity.dnu( cmd );
		
		trace.out( rc );
		return rc;
}	}
