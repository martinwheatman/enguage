package org.enguage.util.objectspace.sofa;

import org.enguage.signs.sign.referent.Felicity;
import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.audit.Audit;
import org.enguage.util.audit.Test;
import org.enguage.util.sys.Fs;

public class Link {
	public  static final String NAME = "link";
	public  static final int      ID = 217371; //Strings.hash( "link" );
	private static       Audit audit = new Audit( "Link" );
	
	/* Need to support:
	 *   Composites : martin/hand holding ruth/hand: martin/hand/holding = "ruth/hand"
	 *   Relatives  : martin/lhand holding ../rhand: martin/lhand/holding = "../rhand"
	 */

	// **************
	// ************** FS Helpers - java fs model is s...  symlink-less!
	// **************
	public static final String EXT = ".symlink" ;
	public static boolean isLink( String s ) {
		return	s.length() > EXT.length()
				&& s.substring( s.length() - EXT.length()).equals( EXT );
	}
	public static String linkName( String name ) {return isLink( name ) ? name : name + EXT;}
	public static boolean fromString( String nm, String val ) {
		return Fs.stringToFile( Overlay.fname( linkName( nm ), Overlay.MODE_WRITE ), val );
	}
	public static String content( String nm ) { return Fs.stringFromFile( linkName( nm ));}
	
	// **************
	// ************** two recursive Link commands:
	// **************

	private static boolean exists(String entity, String attr, String value ) {
		Value  v   = new Value( entity, attr );
		String val = v.get();
		return v.exists() && (val.equals( value ) || exists( val, attr, value ));
	}
	private static boolean attribute(String e, String l, String a, String val ) {
		Value v;
		return !e.equals( "" ) &&
				(((v = new Value( e, a     )).exists() && v.equals( val )) ||
				 ((v = new Value( e, l+EXT )).exists() && attribute( v.get(), l, a, val )));
	}
	//---
	private static void usage( Strings a ) { usage( a.toString());}
	private static void usage( String a ) {
		audit.error(
				"Usage: link: [set|get|exists|attribute|destroy|delete] <ent> <link> [<value>]\n"+
				"given: "+ a );
	}
	public static Strings perform( Strings args ) {
		audit.in( "perform", "["+ args.toString( Strings.CSV ) +"]" ); 
		Strings rc = Felicity.notOkay( "unable to perform link command" );
		int argc = args.size();
		if (argc >= 3 && argc <= 5) {
			rc = Felicity.okay();
			String	cmd    = args.remove( 0 );
			String	entity = args.remove( 0 );
			String	attr   = args.remove( 0 );
			String	target = argc > 3 ? args.remove( 0 ) : "";
			String	value  = argc > 4 ? args.remove( 0 ) : "";
			
			// We now get passed and un-stripped attribute...
			if (Attribute.isAttribute( entity )) entity = new Attribute( entity ).value();
			if (Attribute.isAttribute( attr   )) attr   = new Attribute( attr   ).value();
			if (Attribute.isAttribute( target )) target = new Attribute( target ).value();
					
			if (cmd.equals("set") || cmd.equals( "create" ))
				rc = new Value( entity, attr+EXT ).set( target ) ?
						Felicity.okay( "created "+ entity+ " "+ attr ) :
							Felicity.notOkay( "unable to create "+ entity +" "+ attr );
				
			else if (cmd.equals("get"))
				rc = new Strings( new Value( entity, attr+EXT ).get());
				
			else if (cmd.equals("exists"))
				rc = (target.equals( "" ) ?
						new Value( entity, attr+EXT ).exists() ?
								Felicity.yes() : Felicity.no()
						: exists( entity, attr+EXT, target ) ?
								Felicity.yes() : Felicity.no());
				
			else if (cmd.equals("delete"))
				if (target.equals( "" ) ||
					exists( entity, attr+EXT, target ))
					new Value( entity, attr+EXT ).ignore();
			
				else
					rc =  Felicity.notOkay("problems deleting "+ entity +"'s "+ target );
				
			else if (cmd.equals("attribute"))
				rc = attribute( entity, attr, target, value ) ?
						Felicity.okay( entity+" "+attr+" exists ") :
							Felicity.notOkay( entity+" "+attr+" does not exist" );
			
			else
				usage( "cmd="+ cmd +", ent="+ entity +", attr="+ attr +", [ "+ args +" ]" );
		} else
			usage( args );
		return audit.out( rc );
	}
	private static Strings test( String cmd, String expected ) {
		Strings reply = perform( new Strings( cmd ).contract( "/" ));
		if (expected != null && !reply.equals( new Strings( expected )))
			audit.FATAL( cmd + "\nExpecting: "+ expected + "\n  but got: "+ reply );
		else
			Test.pass();
		return reply;
	}
	public static void xmain( String[] args ) {
		
		Fs.root( null );
		
		Overlay.attach( "Link" );
		
		test( "create martin loves ruth",          Felicity.okay().toString() );
		test( "create martin hates name=\"ruth\"", Felicity.okay().toString() );
		test( "delete martin hates ruth",          Felicity.okay().toString() );
		test( "exists martin hates",        "no" );
		test( "exists martin hates ruth",   "no" );
		test( "exists martin loves",        "yes" );
		test( "exists martin loves ruth",   "yes" );
		test( "create engineer isa person", Felicity.okay().toString() );
		test( "create martin isa engineer", Felicity.okay().toString() );
		test( "exists martin isa",          "yes" );
		test( "exists martin isa person",   "yes" );
		test( "exists person isa martin",   "no" );
		
		new Value( "person", "age" ).set( "42" );
		test( "attribute martin isa age 42",     Felicity.okay().toString() );
		test( "attribute martin isa age 55",     Felicity.notOkay("").toString() );
			
		Test.passed();
}	}
