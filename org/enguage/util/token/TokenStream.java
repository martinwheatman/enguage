package org.enguage.util.token;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;

import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.audit.Audit;

public class TokenStream implements AutoCloseable {

	private static final Audit  audit = new Audit( "TokenStream" );

	private final Reader is;
	
	public enum Origin{ FROM_FILE, FROM_STRING }
	
	public TokenStream( String fname ) {this( Origin.FROM_FILE, fname );}
	public TokenStream( Origin origin, String string ) {
		Reader tmp = null;
		if (origin == Origin.FROM_FILE) {
			try {
				tmp = new InputStreamReader(
							new FileInputStream( string )
					  );
			} catch (FileNotFoundException ex) {
				Audit.log( "FileNotFoundException:"+ ex );
			}
		} else
			tmp = new StringReader( string );
		is = tmp;
	}
	
	public void close() {
		try {is.close();} catch (IOException ignore) {/*ignore*/}
	}
	// ************************************************************************
	
	private String type = "unknown";
	public  String type() {return type;}
	public  void   type( String t ) {type = t;}
	
	private boolean dumpDoubles = false;
	public  void    dumpDoubleQuotes (boolean dd) {dumpDoubles=dd;}
	
	private boolean     doSqString = true;
	public  TokenStream doSqString(boolean b) {doSqString = b; return  this;}
	
	private int  readAhead = 0;
	private void readAhead(int n) {readAhead = n;}
	
	private int  gotch = 0;
	public  int  gotch(){return gotch;}
	
	private int getCh( Reader is ) throws IOException {
		int ch = is.read();
		if (ch != -1) gotch++;
		return ch;
	}
	private int doAscii( Reader is ) throws IOException {
		// interpret: "&#8211;" as '-'
		int ch = getCh( is );// read another
		if (ch == '#') {
			StringBuilder sb = new StringBuilder();
			ch = getCh( is );
			while (ch != ';') {
				sb.append( (char)ch );
				ch = getCh( is );
			}
			try { // this breaks Apple's Founded value :-/
				int i = Integer.parseInt( sb.toString() );
				switch (i) {
					case   40: ch =  '('; break;
					case   41: ch =  ')'; break;
					case 8211: ch = 8211; break; // en-dash...
					case 8212: ch = 8212; break; // any others?
					default: ch = ' '; // plus, many unprintable chars!!
				}
			} catch (Exception x) {
				ch = ' '; // unprintable?
			}
		} else {
			readAhead( ch );
			ch = '&';
		}
		return ch;
	}
	private int filterChar(int ch) throws IOException {
		// &nbsp; == Non-breaking spaces... Â or &#160; ...
		switch (ch) {
			case 195: // ...195-130 sequence... in desktop Wikipedia page
				ch = getCh( is );
				if (ch == 130) {
					ch = ' ';
				} else {
					readAhead( ch );
					ch = 195;
				}
				break;
			case 194: // ...194-160 sequence... in mobile Wikipedia page
				ch = getCh( is );
				if (ch == 160) {
					ch = ' ';
				} else {
					readAhead( ch );
					ch = 194;
				}
				break;
			case '&':
				ch = doAscii( is );
				break;
			case '•':
			case  160: // a non-breaking space, read as one character
			case 8203: // a zero-width space
				ch = ' ';
				break;
			default:
		}
		return ch;
	}
	private int  getChar() throws IOException {
		int ch;
		if (readAhead == 0) {
			ch = getCh( is );
		} else { // check "&#160;" sequence...
			ch = readAhead;
			readAhead = 0;
		}
		return filterChar( ch );
	}
	
	private void doDigits( StringBuilder sb ) throws IOException {
		int ch;
		while (-1 != (ch = getChar())) 
			if (Character.isDigit( ch ))
				sb.append( (char)ch );
			else {
				readAhead( ch );
				break;
	}	}
	private void doDqString( StringBuilder sb ) throws IOException {
		int ch;
		while (-1 != (ch = getChar())) 
			if ('"' == ch ) {
				sb.append( (char)ch );
				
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
			} else
				sb.append( (char)ch );
	}
	private void doSqString( StringBuilder sb ) throws IOException {
		int ch;
		while (-1 != (ch = getChar())) { 
			sb.append( (char)ch );
			if ('\'' == ch )
				break;
	}	}
	private void doChs( StringBuilder sb ) throws IOException {
		int ch;
		while (-1 != (ch = getChar())) 
			if (Character.isLetter( ch ) ||
				Character.isDigit(  ch ) || // alphanums
				ch == '-'                || // embedded hyphens
				ch == '\''                 )// embedded apostrophe's
				sb.append( (char)ch );
			else {
				readAhead( ch );
				break;
	}		}
	private int doWsp( StringBuilder wsb ) throws IOException {
		int ch;
		while (-1 != (ch = getChar()))
			
			if (Character.isWhitespace( ch ))
				wsb.append( (char)ch );
			else
				break;
		
		return ch;
	}
	
	private Token getToken() {
		
		StringBuilder wspbuf = new StringBuilder();
		StringBuilder strbuf = new StringBuilder();
		
		gotch = 0; // manipulated within getChar()
		
		try {
			//process whitespace, spitting out 1st non-whitespace
			int ch = doWsp( wspbuf );
			if (-1 != ch) {
				strbuf.append( (char)ch ); // 1st non-whitespace
			
				// now process that non-whitespace char
				if (Character.isLetter( ch ))
					doChs( strbuf );
					
				else if (Character.isDigit( ch ))
					doDigits( strbuf );
				
				else if ('"' == ch)
					doDqString( strbuf );
				
				else if ('\'' == ch && doSqString) // read SQ string
					doSqString( strbuf );
			}
			
		} catch (IOException ignore) {/* ignore */}
		
		return new Token( wspbuf.toString(), strbuf.toString() );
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
		
		Audit.on();
		String[] testStrings =
			{	"George Ryan's <a href=\"/wiki/Payday_loan\" title=\"Payday loan\">payday loan</a> regulation's" //,
					
//				// non-breaking space is 1 char
//				"<td> Martin&#160;Wheatman</td>",
//				
//				// non-breaking space, here, is 2 chars
//				"mÂW",
//				
//				// there's an Â between 'aged' and '95' (10 chs)
//				"(aged 95)",
//
//				// here there isn't (9 chars)
//				"(aged 95)",
//				
//				"m–w",
//				
//				"m°N"
			};
		
		audit.tracing( true );
		audit.debugging( true );
		
		for (String s: testStrings)
			
			try (TokenStream ts =
					new TokenStream( Origin.FROM_STRING, s ))
			{
				while (ts.hasNext()) {
					Token t = ts.getNext();
					Audit.log( "token: "+ t );
					if (t.isEmpty()) Audit.log( "end of tx" );
				}
				
			} catch (Exception ex) {/* ignore */}
}	}
