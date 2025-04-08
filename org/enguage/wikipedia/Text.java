package org.enguage.wikipedia;

import org.enguage.util.Strings;
import org.enguage.util.Terminator;
import org.enguage.util.audit.Audit;
import org.enguage.util.sys.Fs;
import org.enguage.util.token.Token;
import org.enguage.util.token.TokenStream;

public class Text extends Strings {
	
	public  static final long serialVersionUID = 0;

	public Text( String s ) {super( s, ' ' );}
	
	public static Strings toSentences( String s ) {
		Strings sentences = new Strings();
		StringBuilder sb = new StringBuilder();
		
		// Do a simple copy of the first sentence.
		boolean lastWasStop = false;
		for (int i = 0; i<s.length(); i++) {
			char ch = s.charAt( i );
			if (ch == ' ' && lastWasStop) {
				sentences.append( sb.toString() );
				sb = new StringBuilder();
			}
			sb.append( ch );
			lastWasStop = ch == '.';
		}
		
		s = sb.toString();
		if (!s.equals( "" )) sentences.append( s );
		
		return sentences;
	}
	public static String stripTags( String s ) {
		StringBuilder rc = new StringBuilder();
		boolean remove = false;
		
		for (int i = 0; i<s.length(); i++ ) {
			Character ch = s.charAt( i );
			
			if (ch == '<')
				remove = true;
			
			else if (ch == '>')
				remove = false;
			
			if (!remove && ch != '>')
				rc.append( ch );
		}
		return rc.toString();
	}
	// see also /org/enguage/wikipedia/HtmlStream.java
	public static Strings get1stSentence( String s ) {
		boolean lastWasStop = false;
		boolean          uc = true;
		StringBuilder    sb = new StringBuilder();
		
		for (int i = 0; i<s.length(); i++) {
			char ch = s.charAt( i );
			if (ch == ' ' && lastWasStop && !uc)
				break; // "a-z. " - EoS
			sb.append( ch );
			if (Character.isLetter( ch ))
				uc = Character.isUpperCase( ch );
			lastWasStop = ch == '.';
		}
		
		// remove full stops...
		Strings rc = new Strings( sb.toString(), ' ' );
		if (rc.get( rc.size() - 1 ).equals( "." ))
			rc.remove( rc.size() - 1 );
		
		return rc;
	}
	// see also /org/enguage/wikipedia/HtmlStream.java
	public static Strings getSentences( String s ) {
		// gives: ["The cat sat on the mat", "The quick brown fox"]
		Strings rc = new Strings();
		
		boolean lastWasStop = false;
		boolean          uc = true;
		StringBuilder    sb = new StringBuilder();
		
		for (int i = 0; i<s.length(); i++) {
			char ch = s.charAt( i );
			if (ch == ' ' && lastWasStop && !uc) {
				rc.append( sb.toString());
				sb = new StringBuilder();
			}
			sb.append( ch );
			uc = Character.isLetter(    ch ) &&
			     Character.isUpperCase( ch );
			lastWasStop = ch == '.';
		}
		String tmp = sb.toString();
		if (!tmp.equals(""))
			rc.append(tmp);
		
		// remove full stops... ...too early?
		rc = Terminator.stripTerminator( rc );
		
		return rc;
	}
	private static final String TNAME = "tmp.txt";
	private static Strings paraToSentences( String para ) {
		Strings rc = new Strings();
		Fs.stringToFile( TNAME, para );
		boolean lastWasStop = false;
		boolean lastWasUc   = false;
		try (TokenStream ts = new TokenStream( TNAME )) {
			while (ts.hasNext()) {
				Token t = ts.getNext();
				
				Audit.log( 
						(lastWasUc?"^":">")+
						(lastWasStop?".":">")+
						"> "+ t.string() );
				
				lastWasStop = t.string().equals( "." );
				lastWasUc   = Strings.isUpperCase( t.string() );
		}	}
		Fs.destroy( TNAME );
		return rc;
	}
	public static void main( String[] args ) {
		String s = "the mid- to late U.S. 1960s, "
				+ "\"<a href='asd'>prog</a>\" the early-to-mid 1970s. "
				+ "Initially, nothring.";
		Audit.log( "["+ new Strings( s ). toString( Strings.DQCSV ) +"]" );
		String st = stripTags( s );
		Audit.log( "stripped> "+ st );
		Text t = new Text( st );
		Strings strs = get1stSentence( t.toString() );
		Audit.log( strs );
		Audit.log( paraToSentences( s ));
}	}
