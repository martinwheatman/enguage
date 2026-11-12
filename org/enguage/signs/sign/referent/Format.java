package org.enguage.signs.sign.referent;

import org.enguage.signs.sign.symbol.config.Plural;
import org.enguage.util.Strings;
import org.enguage.util.audit.Audit;
import org.enguage.util.audit.Test;
import org.enguage.util.objectspace.Variable;

public class Format {
	private static final Audit audit = new Audit( "format" );
	
	// ------------------------------------------------------------------------
	
	private enum Case {UNK, UPPER, LOWER, MIXED} 
	
	private static final String UPPR="UC";
	private static final String LOWR="LC";
	private static final String MIXD="MC";

	private static Case caseType( String strArr ) {
		Case rc = Case.UNK;
		if (strArr.equals( MIXD )) rc = Case.MIXED;
		if (strArr.equals( UPPR )) rc = Case.UPPER;
		if (strArr.equals( LOWR )) rc = Case.LOWER;
		return rc;
	}

	// ------------------------------------------------------------------------

	private enum Pluralise {NONE, FORCE_PLURAL, FORCE_SINGULAR} 
	
	private static final String PL="PL";
	private static final String SL="SL";
	
	private static Pluralise pluralise( String variable ) {
		Pluralise pluralise = Pluralise.NONE;
		if (variable.equals( PL )) {
			audit.debug( "found PL" );
			pluralise = Pluralise.FORCE_PLURAL;
			
		} else if (variable.equals( SL )) {
			pluralise = Pluralise.FORCE_SINGULAR;
			
		}
		return pluralise;
	}
	
	// ------------------------------------------------------------------------

	public enum Connector {UNK, US, HY, AB}
	
	private static final String US="US"; // '_' Underscore
	private static final String HY="HY"; // '-' Hyphen
	private static final String AB="AB"; // ''  Abuttment
	
	private static Connector connector( String variable ) {
		Connector c = Connector.UNK;
		if (variable.equals( US )) {
			audit.debug( "found US" );
			c = Connector.US;
		} else if (variable.equals( HY )) {
			audit.debug( "found HY" );
			c = Connector.HY;
		} else if (variable.equals( AB )) {
			audit.debug( "found AB" );
			c = Connector.HY;
		}
		return c;
	}
	

	// ========================================================================
	// Format represents the double-quoted content of Run and Reply strings,
	// and how this looks: reply "ok, i need ..."; run "curl -G 'SERVER...
	
	// ========================================================================
	// Replacing variable components within a String which we can convert to 
	// Strings, as this will introduce spacing between tokens

	private static final String toMixedCase( String string, Connector cn ) {
		// "catalogue service" -> CatalogueService
		return Strings.toMixedCase( 
					new Strings( string ),
					cn==Connector.US?Strings.UNDERSC:Strings.CONCAT
			   );
	}
	private static String gettAndTranslVar( String variable, Pluralise p, Case cs, Connector cn ) {
		
		audit.in( "gettAndTranslVar", "variable="+variable );
		
		String val = new Variable( variable ).get();
		if (val.equals("")) // then suspect it is simply uppercase!
			val = variable;
		
		if (p == Pluralise.FORCE_PLURAL)
			val = Plural.plural( val );	
		else if (p == Pluralise.FORCE_SINGULAR)
			val = Plural.singular( val );
		
		if (cs == Case.MIXED)
			val = toMixedCase( val, cn );
		else if (cs == Case.UPPER )
			val = val.toUpperCase();
		else if (cs == Case.LOWER )
			val = val.toLowerCase();
		
		if (cn==Connector.US)
			val = val.replace( " ", "_" );
		else if (cn==Connector.HY)
			val = val.replace( " ", "-" );
		else if (cn==Connector.AB)
			val = val.replace( " ", "" );
		
		return audit.out( val ); // val; //
	}
	
	// ------------------------------------------------------------------------
	// Called from RunHook.java ...
	private static final String replaceVarCluster( String str, String s ) {
		audit.in( "replaceVarCluster", "str="+ str +", s="+ s );
		// "MC-CATALOG-SERVICE" => "CatalogService"
		
		String[] strArr = s.split( "-" );
		if (strArr.length > 0) {
			audit.debug( "processing:"+ new Strings( strArr ).toString( Strings.DQCSV ));
			Case cs = Case.UNK;
			Connector cn = Connector.UNK;
			Pluralise pluralise = Pluralise.NONE;
			String variable;
			StringBuilder sb = new StringBuilder();
			
			for (int i=0; i<strArr.length; i++) {
				
				variable = strArr[ i ];
				
				Case ctmp = caseType( variable );
				Pluralise ptmp = pluralise( variable );
				Connector conn = connector( variable ); 
				
				if (ctmp != Case.UNK) // skip: ["MC", ...
					cs = ctmp;
					
				else if (conn != Connector.UNK) // skip: ["MC", ...
					cn = conn;
					
				else if (ptmp != Pluralise.NONE)
					pluralise = ptmp; 
					
				else if (!variable.equals( "" ))
					sb.append( gettAndTranslVar( variable, pluralise, cs, cn ) );
					
				// else leave as is
			}	
			str = str.replace( s, sb.toString() );
		}
		return audit.out( str );
	}
	
	private static Strings swaps = new Strings();
	public  static String replaceVariablesString( String orig ) {
		audit.in( "replaceVariablesString", "orig="+ orig );
		// 'my NAME is "FIRST SECOND"' => 'my name is "martin wheatman"'
		Strings words = new Strings( orig );
		for (String word : words) {
			
			if (Strings.isQuoted( word ))
				replaceVariablesString( Strings.stripQuotes( word ));
			
			if (Strings.isUCwHyphUs( word ))
				swaps.lengthwiseInsert( word );
		}
		for( String w : swaps)
			orig = replaceVarCluster( orig, w ); // "MC-PL-CATALOG-SI-SERVICE"
		
		return audit.out( orig );
	}

	public  static String replaceVariablesString( Strings frags ) {
		audit.in("replaceVariablesString", "frags="+ frags.toString( Strings.LINES ));
		StringBuilder sb = new StringBuilder();
		for (String frag : frags)
			sb.append( replaceVariablesString( frag ));
		return audit.out( sb.toString() );
	}
	
	// ========================================================================
	// non-statics...
	
	private Strings format;
	public  Strings format() {return format;}
	public  void    format( Strings f ) {format = f;}
	
	public Format() {format = new Strings();}
	
	public  String toString() {return format.isEmpty()?"":"FORMAT: "+ format +"; ";}
	
	// ========================================================================
	private static void test() {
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
		String pattern = "curl -s 'PROTOCOL://SERVER:PORT/odata/v4/" +"MC-SERVICE-SERVICE" +"_LIT/MC-PL-ITEMS?$filter=FIELD%20gt%20VALUE'";
		
		Audit.log( "replaceVariables( \""+ pattern +"\" )"  );
		String got=replaceVariablesString( pattern );
		
		if (wanted.equals(got)) {
			Audit.log( "WE got:"+ got );
			Test.pass();
		} else {
			Audit.log("wanted="+ wanted );
			Audit.log("   got="+ got );
		}
	}

	public  static void xmain( String[] args ) {
		Audit.on();
		test();
		Test.passed();
}	}
