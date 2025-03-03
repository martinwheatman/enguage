package org.enguage.util.token;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.audit.Audit;
import org.enguage.util.sys.Fs;

public class TokenStream implements AutoCloseable {

	private static final Audit  audit = new Audit( "TokenStream" );

	private final InputStream is;
	
	public TokenStream( String fname ) {
		is = new ByteArrayInputStream(
				Fs.stringFromFile( fname )
					.getBytes( StandardCharsets.UTF_8 )
			 );
	}
	public TokenStream( byte[] bs ) {
		is = new ByteArrayInputStream( bs );
	}
	
	public void close() {
		try {is.close();} catch (IOException ignore) {}
	}
	// ************************************************************************
	
	private String type = "unknown";
	public  String type() {return type;}
	public  void   type( String t ) {type = t;}
	
	private boolean dumpDoubles = false;
	public  void    dumpDoubleQuotes (boolean dd) {dumpDoubles=dd;}
	
	private int  readAhead = 0;
	private void readAhead(int n) {
		readAhead = n==160?32:n;
		gotch--;
	}
	
	private int getCh( InputStream is ) throws IOException {
		int ch = is.read();
		if (ch != -1) gotch++;
		return ch; 
	}
	
	private int  gotch = 0;
	public  int  gotch(){return gotch;}
	
	private int  getChar() throws IOException {
		int ch;
		// &nbsp; == Non-breaking spaces... Â or &#160; ...
		if (readAhead == 0) {
			ch = getCh( is );
			if (ch == 195) { // ... check 195-130 sequence... found in desktop page
				ch = getCh( is );
				if (ch == 130) {
					ch = ' ';
				} else {
					readAhead( ch );
					ch = 195;
				}
			} else if (ch == 194) { // ...check 194-160 sequence... found on mobile page
				ch = getCh( is );
				if (ch == 160) {
					ch = ' ';
				} else {
					readAhead( ch );
					ch = 194;
				}
			}
		} else { // check "&#160;" sequence...
			ch = readAhead; gotch++;
			if (ch == '&') {
				ch = getCh( is );// read another
				if (ch == '#') {
					while (ch != ';')
						ch = getCh( is );
					
					readAhead = 0; // remove '&'
					ch = ' '; // replace &#nnn; with space
				} else {
					readAhead( ch );
					ch = '&';
				}
			} else
				readAhead = 0;
		}
		return ch;
	}
	
	/* found 'Rory Stewart' the case where
	 * <a href=...">fred</a>'s name -- where apostrophe is embedded
	 * but may also have
	 * name='s is the 20th letter' -- where it isn't
	 */
	private boolean     isEquals = false;
	private boolean    wasEquals = false;
	
	private Token getToken() {
		String wsp;
		StringBuilder wspbuf = new StringBuilder();
		StringBuilder strbuf = new StringBuilder();
		
		gotch = 0; // manipulated within getChar()
		
		try {
			int ch;
			
			//process whitespace
			while (-1 != (ch = getChar())) {
				if (Character.isWhitespace( ch )) {
					wspbuf.append( (char)ch );
				} else {
					strbuf.append( (char)ch ); // 1st non-whitespace
					wasEquals = isEquals;
					isEquals  = ch == '='; 
					break;
			}	}
			wsp = wspbuf.toString();
			
			// now process that non-whitespace char
			if (Character.isLetter( ch )) {
				while (-1 != (ch = getChar())) 
					if (Character.isLetter( ch ) ||
						Character.isDigit(  ch ) || // alphanums
						ch == '\'')                 // embedded apostrophe's
						strbuf.append( (char)ch );
					else {
						readAhead( ch );
						break;
					}
				
			} else if (Character.isDigit( ch )) {
				while (-1 != (ch = getChar())) 
					if (Character.isDigit( ch ))
						strbuf.append( (char)ch );
					else {
						readAhead( ch );
						break;
					}
			
			} else if ('"' == ch) {
				while (-1 != (ch = getChar())) 
					if ('"' == ch ) {
						strbuf.append( (char)ch );
						
						/* a bug? in wikipedia places a double quote at
						 * the end of the mobile 'search' input widget.
						 * e.g.:  <input .... name="value"">
						 * BUT:-
						 * Style tags contain abutted double quotes:
						 *     "\"""\"""'""'"
						 */
						if (dumpDoubles) {
							ch = getChar();
							if ('"' != ch )
								readAhead( ch );
						}
						break;
					}
					else
						strbuf.append( (char)ch );
			
			} else if ('\'' == ch 
					 &&	!wsp.isEmpty()  // ...> '...
					 && !wasEquals    ) // ...= '...
			{ // read SQ string
				
				while (-1 != (ch = getChar())) 
					if ('\'' == ch ) {
						strbuf.append( (char)ch ); // load last '
						break;                     // and finish!
					} else {
						if ('\\' == ch ) ch = getChar();
						strbuf.append( (char)ch );
					}
			}
			
		} catch (IOException ignore) {
			wsp = "";
			audit.error( "doPrefix(): error reading chars" );
		}
		String str = strbuf.toString();
		return new Token( wsp, str );
	}
	
	// ************************************************************************
	// a 'modern' interface... hasNext() getNext()
	
	// two lookahead tokens...
	private Token   nn   = null;
	private Token   next = null;
	private Token   prev = null;
	private Token   pp   = null;
	
	private int offset = 0;
	public  int offset() {return offset;}

	public  boolean hasNext() { // sets up 'next' and quantifies it
		if (next == null) next = getToken();
		return !next.isEmpty();
	}
	public  Token   getNext() {
		Token rc = next == null ? getToken() // just take one blind
				                  : next;    // if not been set up
		
		// shift buffers forwards
		pp   = prev;
		prev = rc;
		next = nn;
		nn   = null;
		
		offset++;
		return rc;
	}
	public  void putBack() {
		if (nn == null) { // buffers not full !!
			// shift buffers forwards
			nn   = next;
			next = prev;
			prev = pp;
			pp = null;
		
			offset--;
	}	}
	public boolean skip( int n ) {
		while (n-->0 && hasNext())
			getNext();
		return hasNext();
	}
	
	// ************************************************************************
	// Helper functions
	
	public String getString() {return getNext().string();}
	
	public  boolean expectLiteral( String expected ) {
		boolean rc = false;
		if (hasNext()) {
			Token t = getNext();
			rc = t.string().equals( expected );
			if (!rc)
				audit.error(
					"expecting '"+ expected
					+ "', got '"+ t.string() + "'"
				);
		}
		return rc; 
	}
	public  boolean expectEither( String sep, String term ) {
		boolean rc = false;
		if (hasNext()) {
			Token t = getNext();
			rc = t.string().equals( sep );
			if (!rc) {
				if (t.string().equals( term ))
					putBack();
				else
					audit.error(
						"got '"+ t.string() +
						"' was expecting '"+ sep
					);
		}	}
		return rc;
	}
	public boolean parseLiteral( String target ) {
		boolean rc = false;
		if (hasNext()) {
			if (getNext().string().equals( target )) // we've finished
				rc = true;
			putBack();
		}
		return rc;
	}
	public boolean doLiteral( String target ) {
		if (parseLiteral( target )) {
			getNext();
			return true;
		}
		return false;
	}
	public boolean parseDqString() {
		boolean rc = 
			hasNext() && '"' == getNext().string().charAt( 0 );
		putBack();
		return rc;
	}
	public boolean expectDqString() {
		if (parseDqString()) return true;
		String got = getString();
		audit.error(
				"expecting '\"',"
				+ " got '"+ got
		);
		return false;
	}
	
	public Attribute getAttribute() {
		Attribute attribute = new Attribute( "", "" );
		String  name = getString();
		if (name.matches( "[a-zA-Z_]+")) {
			if (getString().equals("=")) { // '='
				String value = Strings.trim( Strings.trim( getString(), '"' ), '\'' );
				attribute.name( name ). value( value ); 
			}
		} else
			putBack();
		return attribute;
	}

	// ************************************************************************
	// Test code
	//
	public static void xmain( String[] args ) {
		Audit.resume();
		//Audit.on()
		String[] testStrings =
			{	// non-breaking space is 1 char
//				"<td> Martin&#160;Wheatman</td>",
				
				// non-breaking space, here, is 2 chars
				"mÂW",
				
//				// there's an Â between 'aged' and '95' (10 chs)
//				"(aged 95)",

//				// here there isn't (9 chars)
				"(aged 95)",
//				
				"m°N"
			};
		
		audit.tracing( true );
		audit.debugging( true );
		
		for (String s : new Strings( testStrings )) {
			int size = 0;
			Audit.subtl( s +" (strlen=" +s.length() +")" );
			try (TokenStream ts = new TokenStream(s.getBytes( StandardCharsets.UTF_8 ))) {
				size = 0;
				while (ts.hasNext()) {
					Token t = ts.getNext();
					if (t.isEmpty())
						Audit.log( "end of tx" );
					else
						size += ts.offset();
				}
				
				Audit.log( s +": counted = "+ size );
				
			} catch (Exception ex) {/* ignore */}
			
			try (TokenStream ts = new TokenStream( s.getBytes( StandardCharsets.UTF_8 ))) {
				ts.skip( size - 1 );
				int ch = ts.getChar();
				Audit.log( "last char = "+ ch + " >" + ((char)ch) +"< (skipped: "+ (size-1) +")");
			} catch (Exception ex) {/* ignore */}
		}
}	}
