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
	
	private InfoBox() {} // 'static' class
	
	public  static final int      ID = 113445711;
	private static final String NAME = "Infobox";
	private static final Audit audit = new Audit( NAME );

	private static final String INFO_BOX_CONCEPT = "InfoBoxGen";
	private static final String           HEADER = "header";
	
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
	private static Strings attributing = InfoBox.attributing( "according to X," );
	public  static Strings attributing() {return attributing;}
	public  static Strings attributing( String a ) {
		attributing = new Strings( a ).reverse();
		return attributing;
	}

	private static String decodeSource( String fname ) {
		// "./selftest/wikipedia/topic.html" => "wikipedia"
		String[] source = fname.split( "/" );
		// can't be certain of the length of the path...
		// ...so take if from the end!
		return source[ source.length - 2 ];
	}

	private static String topic = ""; // e.g. "Queen Elizabeth The Second"
	public  static String topic() {return topic;}
	public  static void   topic( String t ) {topic = t;}
	private static String decodeTopic( String fname ) {
		// fname = "./selftest/wikipedia/Queen_Elizabeth_The_Second.html"
		// return "Queen Elizabeth The Second"
		String[] source = fname.split( "\\." );
		String[]   path = source[ source.length - 2 ].split( "/" );
		String    topic = path[ path.length - 1 ];
		return topic.replace( "_", " " );
	}
	
	private static Attributes listHeaderAttributes( String name, Attributes attrs ) {
		Attributes rc = new Attributes();
		boolean printMe = false;
		// extract attributes for the appropriate header
		ListIterator<Attribute> ni = attrs.listIterator();
		while (ni.hasNext()) {
			Attribute a = ni.next(); 
			if (a.name().equals( HEADER ))
				printMe = a.value().equalsIgnoreCase( name );
			else if (printMe)
				rc.add( a );
		}
		return rc;
	}
	private static String getType( Strings name ) {
		String  type = name.get( name.size()-1 ); // [value|date|name|address]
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
	private static Strings doGet( Strings args, Attributes attrs ) {
		Strings rc = null;
		Strings name = new Strings( args.get( 0 ));
		// [html retrieve] largest_city_date ["./wiki/Queen_Elizabeth.wikipedia"]
		// attrs => [name="value", name1="value1", ... ]

		String type = getType( name );
		
		// Obtain the named value - split into sub-values
		String value = attrs.match( name );
		if (value.equals(""))
			rc = Response.notOkay( topic() +" does not have a '"+ name +"' attribute" );
		
		else {
			Strings  subvals = new Strings( value.split( ";" ));
			
			rc = new Strings( "sorry, I don't know" );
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
	private static Strings doList( Strings args, Attributes attrs ) {
		Strings rc = new Strings();
		String option = args.remove( 0 ); // "values" or "header"

		if (option.equals( "values" )) {
			
			Strings names = attrs.names();
			ListIterator<String> ni = names.listIterator();
			while (ni.hasNext())
				if (ni.next().equals( HEADER ))
					ni.remove();
			
			rc = new Strings( ""+ names.toString( Strings.DQCSV ));
			
			
		} else if (option.equals( HEADER )) {
			
			rc = new Strings();
			String header = args.remove( 0 );
			Attributes headerAttrs = listHeaderAttributes( header, attrs );
			
			if (headerAttrs.isEmpty())
				rc = Response.notOkay( "the "+ header +" is not a header" );
			else {
				ListIterator<Attribute> ai = headerAttrs.listIterator();
				while (ai.hasNext()) {
					Attribute adjective = ai.next();
					String name = removeJunkBeforeColon( adjective.name() );
					
					// e.g. "tip height", "Architectural height", ... 
					// see "according_to" dictionary entry
					rc.append( name +" "+ header );
					Repertoires.signs().insert(
							new Written( 
										"On \""+ name +" "+ header +"\""
										+ ", according to wikipedia "
										+ "what is the "+ name +" of "+ header 
										+" from "+ topic()
								).toSign().concept( INFO_BOX_CONCEPT )
					);
				}
				// [ "tip height", "or", "Architectural height", "or", ... 
				rc = new Strings( rc.toString( "", " or ", "" ));
				// Let Autoload know we've signs to remove...
				Autoload.put( INFO_BOX_CONCEPT );
		}	}
		return rc;
	}
	private static Strings doGroup( Strings args, Attributes attrs  ) {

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
	private static Strings doHeader( Strings args, Attributes attrs  ) {
        args.remove( 0 ); // "value"
		String param = args.remove( 0 ); // ATTR
		
		Attributes headerAttrs = listHeaderAttributes( param, attrs );
		return headerAttrs.size() == 1 ?
			Response.okay(
					" the "
					+ headerAttrs.get( 0 ).name() 
					+ " "
					+ param 
					+ " of "
					+ topic() 
					+ " is "
					+ headerAttrs.get( 0 ).value()
			)
			: Response.notOkay(
					"there is more than one header value"
			);
	}
	public  static Strings perform( Strings args ) {
		
		audit.in( "perform", "args="+ args.toString( Strings.SQCSV ));
		Strings rc = Response.notOkay( "i don't understand" );
		String cmd = args.remove( 0 );

		// get the filename- last parameter - and set the source && topic
		String fname = Strings.trim( args.remove( args.size()-1 ), '"' );
		// source is now 2nd portion of cached name
		wikiSource( decodeSource( fname )); // e.g. wikipedia
		topic( decodeTopic( fname ));

		Attributes attrs = HtmlTable.doHtml( new HtmlStream( fname ));
		
		if (cmd.equals( "group" ))
			rc = doGroup( args, attrs );
			
		else if (cmd.equals( "list" ))
			rc = doList( args, attrs );
			
		else if (cmd.equals( "get" ))
			rc = doGet( args, attrs );
			
		else if (cmd.equals( "header" ))
			rc = doHeader( args, attrs );

		audit.out( rc );
		return rc;
}	}
