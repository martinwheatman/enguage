package org.enguage.util.objectspace;

import java.util.ListIterator;

import org.enguage.signs.sign.interpretant.intentions.hooks.Perform;
import org.enguage.signs.sign.referent.Felicity;
import org.enguage.signs.sign.symbol.number.Number;
import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.audit.Audit;
import org.enguage.util.objectspace.sofa.Overlay;
import org.enguage.util.objectspace.sofa.Value;
import org.enguage.util.sys.Fs;

public class Numeric extends Value {
	public  static final String NAME = "numeric";
	public  static final int      ID = 176168105; //Strings.hash( NAME );
	private static       Audit audit = new Audit( "Numeric" );
	
	public Numeric( String e, String a ) { super( e, a ); }
	
	public void  set( Float val ) {
		Fs.stringToFile(
				name( ent, attr, Overlay.MODE_WRITE ),
				Float.toString( val ));
	}
	public Float get( Float def ) {
		Float val = def;
		try {
			val = Float.valueOf( 
					Fs.stringFromFile( name( ent, attr, Overlay.MODE_READ ))
			);
		} catch (Exception e) {
			set( def ); // set a default
		}
		return val;
	}
	public boolean increase( String value ) {
		boolean rc = true;
		Float v = get( 0f );
		if (Float.isNaN( v )) {
			rc = false;
			audit.error("Numeric.increase(): NaN found in "+ ent +"/"+ attr );
		} else {
			v += Float.valueOf( value );
			set( v );
		}
		return rc;
	}
	public boolean decrease( String value ) {
		boolean rc = true;
		Float v = get( 0f );
		if (Float.isNaN( v )) {
			rc = false;
			audit.error("Numeric.decrease(): NaN found in "+ ent +"/"+ attr );
		} else {
			v -= Float.valueOf( value );
			set( v );
		}
		return rc;
	}
	private static String deref( String s ){
		try {
			s = Number.floatToString( Float.parseFloat( s ));
		} catch ( Exception e ) {
			if (s.equals( "-" )) s = "minus";
			else if (s.equals( "+" )) s = "plus";
			else if (s.equals( "*" )) s = "times";
			else if (s.equals( "/" )) s = "divided by";
		} // otherwise fail silently!
		return s;
	}
	public static Strings deref( Strings sa ){
		ListIterator<String> i = sa.listIterator();
		while (i.hasNext())
			i.set( deref( i.next()));
		return sa;
	}
	private static Strings usage( Strings a ) {
		audit.error(
				"Usage: numeric [set|get|remove|increase|decrease|exists|equals|delete] <ent> <attr>[ / <attr> ...] [<values>...]\n"+
				"given: "+ a.toString( Strings.CSV ));
		return Perform.unknownCommand( a.get( 0 ), NAME );
	}
	public static Strings perform( Strings a ) {
		// interpret( ["increase", "device", "textSize", "4"] )
		audit.in( "interpret", a.toString( Strings.DQCSV ));
		Strings rc = Felicity.okay();
		if (a.size() > 1) {
			String cmd = a.get( 0 );
			
			if (cmd.equals("isAbs")) { // => Numeric.java?
				char firstChar = a.get( 1 ).charAt( 0 ); 
				rc = firstChar == '-' || firstChar == '+' ?
						Felicity.notOkay( "expecting plus or minus" ) : Felicity.okay();
				
			} else if (cmd.equals( "evaluate" )) {
				// parameters no longer expanded in sofa...!
				int i = 0;
				for (String s : a) {
					if (Attribute.isAttribute( s ))
						a.set( i, new Attribute( s ).value()) ;
					i++;
				}
				ListIterator<String> ai = a.normalise().listIterator();
				if (ai.hasNext()) {
					ai.next(); // read over command
					Number number = new Number( ai );
					rc = new Strings( number.valueOf() + a.copyAfter( 1 + number.representamen().size()).toString());
				} else
					rc = Felicity.notOkay("we've run out of numbers");
				
			} else if (a.size() > 2) {
				int i = 2;
				String entity = a.get( 1 );
				StringBuilder attribute = new StringBuilder();
				if (i<a.size()) { // components? martin car / body / paint / colour red
					attribute.append( a.get( i ));
					while (++i < a.size() && a.get( i ).equals( "/" ))
						attribute.append ( "/"+ a.get( i ));
				}
				Numeric n = new Numeric( entity, attribute.toString() );

				// [ "4", "+", "3" ] => [ "7" ] ???? at some point!
				ListIterator<String> ai = a.listIterator();
				String value = new Number( ai ).valueOf().toString(); /* <<<< this could 
				 * have "another", coz it has context. In practice, this is a single figure for 
				 * increase or decrease.
				 */
				
				if (cmd.equals( "increase" )) 
					rc = n.increase( value ) ? Felicity.okay() : Felicity.notOkay( "increase failed" );
				else if (cmd.equals( "decrease" ))
					rc = n.decrease( value ) ? Felicity.okay() : Felicity.notOkay( "decrease failed" );
				else
					rc = usage( a );
			}
		} else
			rc = usage( a );
		audit.out( rc );
		return new Strings( rc );
}	}