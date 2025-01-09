package org.enguage.util.http;

import java.nio.charset.StandardCharsets;
import java.util.ListIterator;

import org.enguage.repertoires.Repertoires;
import org.enguage.repertoires.concepts.Autoload;
import org.enguage.sign.factory.Written;
import org.enguage.sign.interpretant.Response;
import org.enguage.sign.symbol.when.Date;
import org.enguage.sign.symbol.where.Address;
import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;
import org.enguage.util.audit.Audit;
import org.enguage.util.strings.Strings;
import org.enguage.util.token.TokenStream;

public class InfoBox {
	
	public  static final int      ID = 113445711;
	private static final String NAME = "Infobox";
	private static final Audit audit = new Audit( NAME );
	
	/* Infobox: is an html table with the class="infobox vcard"
	 *          it is a 2 column table of th and td tags.
	 *          This class reads and presents it as an Attributes list.
	 *          E.g.:
	 *          +-----------------------+----------------------------+
	 *          |            Queen Elizabeth the Second              |
	 *          +-----------------------+----------------------------+
	 *          | Reign                 | <1st date>  --  <2nd date> |
	 *          +-----------------------+----------------------------+
	 *          |                                                    |
	 *          +-----------------------+----------------------------+
	 *          | Born                  | Princess Elizabeth of York |
	 *          |                       | 21 April 1926              |
	 *          |                       | Mayfair London England     |
	 *          +-----------------------+----------------------------+
	 *
	 *          +----------------------------------------------------+
	 *          |                      Height                        |
	 *          +-----------------------+----------------------------+
	 *          | Architectural         | 300m                       |
	 *          +-----------------------+----------------------------+
	 *          | Tip                   | 330m                       |
	 *          +-----------------------+----------------------------+
	 *          | Top Floor             | 276m                       |
	 *          +-----------------------+----------------------------+
	 *          
	 * For testing, see:- get_the-page_from-.entry
	 */
	
	private static final class Commands {
		public  static final String      GET =        "get";
		public  static final String LIST_VAL = "listValues";
		public  static final String LIST_HDR = "listHeader";
		public  static final String    GROUP =      "group";
		public  static final String     TEXT =       "text";
	}
	
	private static final String INFO_BOX_CONCEPT = "InfoBoxGen";
	private static final String           HEADER = "header";
	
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

	private InfoBox( String fn ) {
		fname  = fn;
		attrs  = HtmlTable.doHtml( new HtmlStream( fname ));
		topic  = decodeTopic(  fname );
		source = decodeSource( fname );
	}
	
	private static String wsrc = "";
	public  static String wikiSource() {return wsrc;}
	public  static void   wikiSource( String s ) {wsrc = s;}
	
	// this is only when replying to the user...
	public static Strings attributeSource( Strings reply ) {
		if (!wikiSource().equals( "" ) ) {
			// only attribute successful replies...
			if (!(reply.begins( Response.Type.SOZ.value() ) &&
			      reply.get( Response.Type.SOZ.value().size() ).equals( "," )))
			{
				if (reply.begins( Response.Type.OK.value() ) &&
					reply.get( Response.Type.OK.value().size() ).equals( "," ))
				{
					reply.remove( 0, 1 + Response.Type.OK.value().size() );
				}
				for (String s : attributing)
					reply.add( 0, s.equals( "X" ) ? wikiSource() : s );
			}
			// ...and finally, we want to scrub a source whether or not it was used!
			wikiSource( "" );
		}
		return reply;
	}

	// Set in Config.java/config.xml
	private static Strings attributing = new Strings( "according to X," ).reverse();
	public  static Strings attributing() {return attributing;}
	public  static Strings attributing( String a ) {
		attributing = new Strings( a ).reverse();
		return attributing;
	}

	private Strings doGet( Strings name, String type ) {
		Strings rc = null;
		String value = attrs.match( name );
		
		if (value.equals(""))
			rc = Response.notOkay( topic() +" does not have a '"+ name +"' attribute" );
		
		else {
			Strings  subvals = new Strings( value.split( ";" ));
			
			rc = Response.notOkay( "I don't know" );
			if (type.equals( "date" ))
				rc = new Strings( Date.getDate( subvals, "sorry, I can't find a date" ));
				
			else if (type.equals( "place" ))
				rc = new Strings( Address.getAddress( subvals, "sorry, I can't a place" ));
				
			else if (type.equals( "name" )) {
				for (String s : subvals)
					if (!Date.isDate( s ) &&
					    !Address.isAddress( s ))
					{
						rc = new Strings( s );
						break;
					}
			} else if (type.equals( "value" ))
				rc = new Strings( value );
			rc.stripBrackets( "[", "]" ); // e.g. ref: [1] - on mobile page
		}
		return rc;
	}
	private static String removeJunkBeforeColon( String name ) {
		Strings tmp = new Strings();
		try (TokenStream ts = new TokenStream( name.getBytes(StandardCharsets.UTF_8) ))
		{
			while (ts.hasNext()) {
				String str = ts.getString(); 
				if (str.equals( ";" ))
					tmp = new Strings();
				else
					tmp.append( (tmp.isEmpty() ? "" :" ") + str);
			}
		} catch (Exception x) {
			Audit.log( "ex:"+ x );
		}
		return tmp.toString();
	}
	private Strings doListVal() {
		Strings names = attrs.names();
		ListIterator<String> ni = names.listIterator();
		while (ni.hasNext())
			if (ni.next().equals( HEADER ))
				ni.remove();
		
		return new Strings( names.toString( Strings.DQCSV ));
	}
	private Attributes listHeaderGroup( String hname ) {
		Attributes rc = new Attributes();
		boolean list = false;

		ListIterator<Attribute> ni = attrs.listIterator();
		while (ni.hasNext()) {
			Attribute a = ni.next();
			
			if (a.name().equals( HEADER ))
				list = a.value().equalsIgnoreCase( hname );
			
			else if (list)
				rc.add( a );
		}
		return rc;
	}
	private Strings doListHdr( Strings args ) {
		Strings         rc = new Strings();
		String      header = args.remove( 0 );
		Attributes headers = listHeaderGroup( header );
		
		if (headers.isEmpty())
			rc = Response.notOkay( "the "+ header +" is not a header" );
		
		else if (headers.size() == 1)
			Response.okay(
					" the "
					+ headers.get( 0 ).name()
					+ " "
					+ header
					+ " of "
					+ topic
					+ " is "
					+ headers.get( 0 ).value()
			);
		else {
			ListIterator<Attribute> ai = headers.listIterator();
			while (ai.hasNext()) {
				Attribute adjective = ai.next();
				String name = removeJunkBeforeColon( adjective.name() );
				
				// e.g. "tip height", "Architectural height", ... 
				// see "according_to" dictionary entry
				rc.append( name +" "+ header );
				Repertoires.signs().insert(
					new Written( 
						"On \""+ name +" "+ header +"\""
						+ ", according to "+ source +" "
						+ "what is the "+ name +" of "+ header 
						+" from "+ topic
					).toSign().concept( INFO_BOX_CONCEPT )
				);
			}
			
			// [ "tip height", "or", "Architectural height", "or", ... 
			rc = Response.notOkay( "is that "+ rc.toString( "", " or ", "" ));
			
			// Let Autoload know we've signs to remove...
			Autoload.put( INFO_BOX_CONCEPT );
		}
		return rc;
	}
	private Strings doGroup( Strings args ) {

		String    group = args.remove(0);
		String attrName = args.remove(0);
		
		Strings rc = Response.notOkay( "attribute "+ attrName +" not found in "+ group );
		
		boolean checkMe = false;
		ListIterator<Attribute> ai = attrs.listIterator();
		while (ai.hasNext()) {
			Attribute attr = ai.next();
			
			if (attr.name().equals( HEADER ))
				checkMe = attr.value().equalsIgnoreCase(group);
			
			else if (checkMe && attr.name().contains( attrName ))
				rc = new Strings( attr.value());
		}
		return rc;
	}
	// -----------------------------------------
	private static String getType( Strings name ) {
		// type = [value|date|name|address]
		String  type = name.get( name.size()-1 );
		if (type.equals( "date") ||
			type.equals("place") ||
			type.equals( "name") ||
			type.equals("value")   )
			// args is not the attribute name pattern
			type = name.remove( name.size()-1 );
		else
			type = "name";
		return type;
	}
	public  static Strings perform( Strings args ) {
		Strings rc    = Response.dnu( "infobox "+ args );
		audit.in( "perform", "args="+ args.toString( Strings.SQCSV ));
		
		// args = [ '<cmd>', ... , '"<page>"' ]
		String  cmd   = args.remove( 0 );
		String  fname = Strings.trim( args.remove( args.size()-1 ), '"' );
		
		InfoBox ib = new InfoBox( fname );
		wikiSource( ib.source() ); // e.g. wikipedia
		
		if      (cmd.equals( Commands.GET      )) {
			Strings name = new Strings( args.get( 0 ));
			String type = getType( name );
			// get VALUE PAGE
			rc = ib.doGet( name, type );
		
		} else if (cmd.equals( Commands.GROUP    ))
			// group GROUP NAME PAGE
			rc = ib.doGroup( args );
			
		else if (cmd.equals( Commands.LIST_HDR ))
			// listHeader PAGE
			rc = ib.doListHdr( args );
			
		else if (cmd.equals( Commands.LIST_VAL ))
			// listValues PAGE
			rc = ib.doListVal();
			
		else if (cmd.equals( Commands.TEXT )) {
			// reconstruct the call and pass it on...
			Strings tmp = new Strings();
			tmp.add( cmd );
			tmp.addAll( args );
			tmp.add( fname );
			rc = Text.perform( tmp );
		}
			
		audit.out( rc );
		return rc;
}	}
