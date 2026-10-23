package org.enguage.util.objectspace;

import java.util.Iterator;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.enguage.signs.sign.interpretant.intentions.hooks.Perform;
import org.enguage.signs.sign.referent.Felicity;
import org.enguage.signs.sign.symbol.config.Plural;
import org.enguage.signs.sign.symbol.pattern.Pattern;
import org.enguage.util.Strings;
import org.enguage.util.attr.Attributes;
import org.enguage.util.audit.Audit;
import org.enguage.util.audit.Test;
import org.enguage.util.objectspace.sofa.Overlay;
import org.enguage.util.objectspace.sofa.Value;

public class Variable {
	/* As part of the Sofa library, variable manages persistent values:
	 * /a/b/c/_NAME -> value, which is the persistent equivalent of NAME="value".
	 * Because $ has special significance in the filesystem/shell
	 * prefix variables with '_'
	 */
	public  static  final String CNAME = "variable";
	public  static  final int       ID = 262169728; //Strings.hash( NAME )
	private static        Audit  audit = new Audit( "Variable" );
	
	private static TreeMap<String,String> cache = encache();

	// If overlays are modified, variables need to be encached...
	public  static TreeMap<String,String> encache() {return encache( Overlay.get() );}

	private static TreeMap<String,String> encache( Overlay o ) {
		//audit.in( "encache", Ospace.location())
		cache = new TreeMap<>();
		for( String name : o.list( CNAME ))
			if (name.equals( name.toUpperCase( Locale.getDefault()) )) // if valid variable name
				cache.put( name, new Value( CNAME, name ).get());
		//audit.out()
		return cache;
	}
	private static void printCache() {
		Audit.title( "Printing cache" );
		Set<Map.Entry<String,String>> entries = cache.entrySet();
		Iterator<Map.Entry<String,String>> ei = entries.iterator();
		Audit.incr();
		while (ei.hasNext()) {
			Map.Entry<String,String> e = ei.next();
			audit.debug( e.getKey()  +"='"+  e.getValue()  +"'" );
		}
		Audit.decr();
	}

	private String name;
	private Value  value;
	
	public Variable( String nm ) {
		name = nm.toUpperCase( Locale.getDefault());
		value = new Value( CNAME, name );
		cache.put( name, value.get());
	}
	public Variable( String nm, String val ) {
		name = nm.toUpperCase( Locale.getDefault());
		value = new Value( CNAME, name );
		set( val );
	}
	public String     get() {return cache.get( name );}
	public boolean  isSet( String value ) {return cache.get( name ).equals( value );}
	public Variable   set( String val ) {
		cache.put( name, val );
		value.set( val );
		return this;
	}
	public Variable unset() {
		cache.remove( name );
		value.ignore();
		return this;
	}
	
	// need to have lowercase variables too - so concept scripts can set them
	// 		 Can't be UPPERCASE, unless TAGs passes through u/c unmatches vars.
	// 		 May match - then difficult bugs to find!
	// for backward compatibility, keeping these statics 
	public  static String set( String name, String val ) { new Variable( name ).set( val ); return val;}
	public  static void unset( String name ) { new Variable( name ).unset(); }
	public  static String get( String name ) { return cache.get( name.toUpperCase( Locale.getDefault()) ); } // raw name
	public  static String get( String name, String def ) {
		boolean reflect = name.startsWith( Pattern.EXTERN_PREFIX );
		if (reflect)
			name = name.substring( Pattern.EXTERN_PREFIX.length() );
		
		boolean first = name.startsWith( Pattern.FIRST_PREFIX );
		if (first)
			name = name.substring( Pattern.FIRST_PREFIX.length() );
		
		boolean rest = name.startsWith( Pattern.REST_PREFIX );
		if (rest)
			name = name.substring( Pattern.REST_PREFIX.length() );
		
		String value = cache.get( name );
		if (reflect)
			value = Attributes.reflect( new Strings( value )).toString();
		
		if (first) { // "martin and ruth" => "martin"
			int old = value.length();
			value = new Strings( value ).before( "and" ).toString();
			if (old == value.length())
				value = new Strings( value ).before( "or" ).toString();
			
		} else if (rest) { // "martin or ruth" => "ruth"
			String newValue = new Strings( value ).after( "and" ).toString();
			if (!newValue.isEmpty())
				value = newValue;
			else
				value = new Strings( value ).after( "or" ).toString();
		}
		
		return value==null || value.equals("") ? def : value;
	}
	public  static boolean isSet( String name, String value ) {
		String val = new Variable( name ).get();
		return  val != null &&
				((value == null && !val.equals( "" )  ) ||
				 (value != null && val.equals( value ))   );
	}

	public  static Strings exists( String name ) {
		return isSet( name, null ) ?
				Felicity.okay( name +" exists" )
				: Felicity.notOkay( name+" does not exist" );
	}
	public static String stringExpand( String args ) {
		// "th/NAME td" + NAME="born" => "th/born td"
		Strings tmp = Strings.splitUlCaseStrings( args );
		ListIterator<String> li = tmp.listIterator();
		while (li.hasNext()) {
			String value =  Variable.get( li.next() );
			if (value != null)
				li.set( value );
		}
		return Strings.joinUlCaseStrings( tmp );
	}

	public  static String derefUc( String in ) {
		String       word = "";
		StringBuilder out = new StringBuilder();
		char[] buffer = in.toCharArray();
		for (char ch : buffer) {
			if (Character.isUpperCase( ch ))
				word += ch;
			else {
				if (!word.equals( "" )) {
					word = Variable.get( word );
					if (word == null) word = "";
					out.append( word );
					word = "";
				}
				out.append( ch );
		}	}
		return out.toString();
	}
	
	private static Strings exceptions = new Strings();
	public  static  void exceptionAdd( Strings excepts ) {
		for (String s : excepts ) if (!exceptions.contains( s )) exceptions.add( s );
	}
	private static void exceptionRemove( Strings excepts ) {
		for (String s : excepts ) exceptions.remove( s );
	}
	private static Strings exception(Strings args) {
		Strings  rc = Felicity.okay();
		String direction = args.remove( 0 );
		if (direction.equals( "add" ))
			exceptionAdd( args );
		else if (direction.equals( "remove" ))
			exceptionRemove( args );
		else
			rc = Felicity.notOkay( "unknown direction "+ direction );
		return rc;
	}

	
	private static Strings deref( String name ) {
		// must return strings for case where variable value is 'hello world'
		// must contract( "=" ) for case where 'name' is "SUBJECT='fred'"
		return (!exceptions.contains( name ) && Strings.isUCwHyphUs( name )
				 ?	new Strings( get( name, name )).replace( ",", "and" )
				 :	new Strings( name )).contract( "=" );
	}
	public  static Strings derefOrPop( ListIterator<String> ai ) { return derefOrPop( ai, false ); }
	public  static Strings derefOrPop( ListIterator<String> ai, boolean internal ) {
		// "QUANTITY='2' UNITS='cup' of" => "2 cups of"
		// "LOCATION='here' LOCATOR=''"  => ""
		Strings b = new Strings();
		while (ai.hasNext()) {
			String next = ai.next();
			if (next.equals( "[" ))
				b.appendAll( derefOrPop( ai, true ));
			else if (next.equals( "]" ))
				break;
			else {
				Strings c = deref( next ); // deref ...
				if (internal)
					for (String d : c)
						if (!exceptions.contains( d )
								&& Strings.isUCwHyphUs( d )) { // ... POP!
							//audit.debug( "popping on "+ d )
							while (ai.hasNext() && !ai.next().equals( "]" ));
							return new Strings();  // or null?
						}
				b.appendAll( c );
		}	}
		return b;
	}
	public  static Strings deref( Strings in ) {
		Strings out = new Strings();
		Iterator<String> it = in.iterator();
		while (it.hasNext())
			out.appendAll( deref( it.next() )); // preserve name='value'
		return out;
	}
	private static Strings equals( String name, Strings args ) {
		return isSet( name, args.toString()) ? Felicity.okay("equal") : Felicity.notOkay( "not equal" );
	}
	private static Strings doGet( String name ) {
		return new Strings( get( name.toUpperCase( Locale.getDefault() )));
	}
	private static Strings doSet( String name, Strings args ) {
		return new Strings( set( name, args.toString() ));
	}
	
	// ========================================================================
	public  static Strings perform( Strings args ) {
		audit.in( "perform", args.toString() );
		String  cmd = args.remove( 0 );
		Strings  rc = Perform.unknownCommand( cmd, CNAME );
		int      sz = args.size();
		if (sz > 0) {
			String name = args.remove( 0 );
			if (sz > 1) {
				if (cmd.equals( "set" ))
					rc = doSet( name, args );

				else if (cmd.equals( "equals" ))
					rc = equals( name, args );
			
				else if (cmd.equals( "exception" ))
					rc = exception( args );
				
			} else { // sz == 1, name and no params
				if (cmd.equals( "exists" ))
					rc = exists( name );
				
				else if (cmd.equals( "unset" )) { 
					unset( name );
					rc = Felicity.okay();
					
				} else if (cmd.equals( "get" ))
					rc = doGet( name );
			}
		} else if (cmd.equals( "show" ))
			printCache();
		
		return audit.out( rc );
	}

	// ========================================================================
	// Replacing variable components within a String which we can convert to 
	// Strings, as this will introduce spacing between tokens

	private enum Case {UNKNOWN, UPPER, LOWER, MIXED} 
	private enum Pluralise {UNK, AS_IS, FORCE_PLURAL, FORCE_SINGULAR} 
	
	private static final String UPPR="UC";
	private static final String LOWR="LC";
	private static final String MIXD="MC";
	
	private static final String toMixedCase( String string ) {
		// "catalogue service" -> CatalogueService
		StringBuilder sb = new StringBuilder();
		Strings strs = new Strings( string );
		for (String s : strs) {
			sb.append( Character.toUpperCase(s.charAt(0)));
			sb.append( s.substring(1));
		}
		return sb.toString();
	}
	private static Case caseType( String strArr ) {
		Case rc = Case.UNKNOWN;
		if (strArr.equals( MIXD )) rc = Case.MIXED;
		if (strArr.equals( UPPR )) rc = Case.UPPER;
		if (strArr.equals( LOWR )) rc = Case.LOWER;
		return rc;
	}
	private static Pluralise pluralise( String variable ) {
		Pluralise pluralise = Pluralise.UNK;

		if (variable.equals( "PL" )) {
			audit.debug( "found PL" );
			pluralise = Pluralise.FORCE_PLURAL;
			
		} else if (variable.equals( "SI" )) {
			pluralise = Pluralise.FORCE_SINGULAR;
			
		} else if (variable.equals( "AI" )) {
			pluralise = Pluralise.AS_IS;
		}
		return pluralise;
	}
	private static String gettAndTranslVar( String variable, Pluralise pluralise, Case c ) {
		
		audit.in( "gettAndTranslVar", "variable="+variable );
		
		String val = new Variable( variable ).get();
		if (val.equals("")) // then suspect it is simply uppercase!
			val = variable;
		
		if (pluralise == Pluralise.FORCE_PLURAL)
			val = Plural.plural( val );	
		else if (pluralise == Pluralise.FORCE_SINGULAR)
			val = Plural.singular( val );
		
		if (c == Case.MIXED)
			val = toMixedCase( val );
		else if (c == Case.UPPER )
			val = val.toUpperCase();
		else if (c == Case.LOWER )
			val = val.toLowerCase();
		
		return audit.out( val );
	}
	
	// ------------------------------------------------------------------------
	// Called from RunHook.java ...
	private static final String replaceVarCluster( String str, String s ) {
		// "MC-CATALOG-SERVICE" => "CatalogService"
		audit.in( "replaceVariable", "str= ... , s="+ s );
		
		String[] strArr = s.split( "-" );
		// strArr = ["MC", "CATALOG", "SERVICE"]
		if (strArr.length > 0) {
			
			Pluralise pluralise = Pluralise.AS_IS;
			Case c = Case.UNKNOWN;
			String variable;
			StringBuilder sb = new StringBuilder();
			
			for (int i=0; i<strArr.length; i++) {
				
				variable = strArr[ i ];
				
				Case tmp = caseType( variable );
				Pluralise ptmp = pluralise( variable );
				
				if (tmp != Case.UNKNOWN) // skip: ["MC", ...
					c = tmp;
					
				else if (ptmp != Pluralise.UNK)
					pluralise = ptmp; 
					
				else if (!variable.equals( "" ))
					sb.append( gettAndTranslVar( variable, pluralise, c ) );
					
				// else leave as is
			}	
			str = str.replace( s, sb.toString() );
		}
		audit.out();
		return str;
	}
	
	private static Strings swaps = new Strings();
	public  static String replaceVariables( String orig ) {
		audit.in( "replacingVariables", "in: "+ orig );
		Strings words = new Strings( orig );
		for (String word : words) {
			if (Strings.isQuoted( word ))
				replaceVariables( Strings.stripQuotes( word ));
			if (Strings.isUCwHyphUs( word ))
				swaps.lengthwiseInsert( word );
		}
		audit.debug( "replacing: "+ swaps );
		for( String w : swaps) {
			orig = replaceVarCluster( orig, w ); // "MC-PL-CATALOG-SI-SERVICE"
		}
		return audit.out( orig );
	}
	public  static void main( String[] args ) {
		
		Audit.on();
		Variable.set( "PROTOCOL", "http" );
		Variable.set( "ITEMS",    "book" );
		Variable.set( "SERVICE",  "catalog" );
		Variable.set( "SERVER",   "localhost" );
		Variable.set( "PORT",     "8080" );
		Variable.set( "VALUE",    "100" );
		Variable.set( "FIELD",    "stock" );
		Variable.set( "OP",       "stock" );
		Variable.set( "SERVICE_LIT", "service" );
		
		String wanted  = "curl -s 'http://localhost:8080/odata/v4/CatalogService/Books?$filter=stock%20gt%20100'";
		// | jq -r '.value[].title'";
		String pattern = "curl -s 'PROTOCOL://SERVER:PORT/odata/v4/MC-SERVICE-SERVICE_LIT/MC-PL-ITEMS?$filter=FIELD%20gt%20VALUE'";
		
		Audit.log( "replaceVariables( \""+ pattern +"\" )"  );
		String got=replaceVariables( pattern );
		
		if (wanted.equals(got))
			Test.pass();
		else {
			Audit.log("wanted="+ wanted );
			Audit.log("   got="+ got );
		}
		Test.passed();
	}
	// ------------------------------------------------------------------------
	// ------------------------------------------------------------------------
	private static void test( String cmd, String expected ) {
		Strings actual = perform( new Strings( cmd ));
		if (actual.equals( new Strings( expected ))) {
			if (actual.isEmpty())
				audit.debug(   "PASS: "+ cmd );
			else
				audit.debug(   "PASS: "+ cmd +" = '"+ actual +"'" );
		} else
			audit.FATAL( "FAIL: "+ cmd +" = '"+ actual +"' (expected: "+ expected +")" );
	}
	private static void derefOrPopTest( ) {
		Variable.unset( "LOCATOR" );
		Variable.set( "LOCATION", "Sainsburys" );
		Strings b = new Strings( "where [LOCATOR LOCATION] to LOCATION" );
		
		b = derefOrPop( b.listIterator() );

		audit.debug( "b is now '"+ b +"' (should be 'where to Sainsburys')");
	}

	public  static void xmain( String[] args ) {
		
		if (args.length > 0) audit.FATAL("Unexpected args found");
		
		Overlay.attach( CNAME );
		Audit.on();
		
		printCache();
		Variable spk = new Variable( "NAME" );
		String tmp = spk.get();
		audit.debug( "was="+ (tmp==null?"<null>":tmp));
		if ( tmp == null || tmp.equals( "fred" ))
			perform( new Strings( "set NAME billy boy" ));
		else
			spk.set( "fred" );
		tmp = spk.get();
		audit.debug( "now="+ (tmp==null?"<null>":tmp));
		if ( spk.isSet( "fred" ))
			audit.debug( "spk set to Fred" );
		else
			audit.debug( "spk is set to Bill" );
		printCache();
		
		//*		Static test, backwards compat...
		test( "set hello there", "there" );
		test( "get HELLO", "there" );
		test( "equals HELLO there", Felicity.okay().toString() );
		audit.debug( "deref: HELLO hello there="+ deref( new Strings( "HELLO hello there" )));
		test( "unset HELLO", Felicity.okay().toString() );
		test( "get HELLO", "" );
		audit.debug( "PASSED" );
		derefOrPopTest();
		Test.passed();
}	}
