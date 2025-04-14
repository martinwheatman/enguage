package org.enguage.util.html;

import org.enguage.util.Strings;
import org.enguage.util.Terminator;
import org.enguage.util.token.Token;
import org.enguage.util.token.TokenStream;
import org.enguage.util.token.TokenStream.Origin;

public class Paragraph {
	
	private Strings sentences;
	public  Strings sentences() {return sentences;}
	
	private static String stripTags( String s ) {
		StringBuilder sb = new StringBuilder();
		boolean   remove = false;
		for (int i = 0; i<s.length(); i++ ) {
			switch (s.charAt( i )) {
				case '<': remove = true;  break;
				case '>': remove = false; break;
				default:
					if (!remove)
						sb.append( s.charAt( i ));
		}	}
		return sb.toString();
	}
	private Strings toSentences( String sc ) {
		Strings rc = new Strings();
		StringBuilder sb = new StringBuilder();
		boolean lastWasStop = false;
		boolean lastUc      = false;
		boolean prevUc      = false;
		
		try (TokenStream ts = new TokenStream( Origin.FROM_STRING, sc )) {
			
			while (ts.hasNext()) {
				
				Token t = ts.getNext();
				if (   !prevUc  
					&& lastWasStop 
					&& !t.space().equals("")
					&& Strings.isCapitalised(t.string()) )
				{
					rc.append( sb.toString().trim() );
					sb = new StringBuilder();
				}
				sb.append( t );
				
				lastWasStop = t.string().equals( "." );
				prevUc      = lastUc;
				lastUc      = Strings.isUpperCase( t.string() );
			}
			if (sb.length() > 0) {
				String s = sb.toString().trim();
				if (!s.equals(""))
					rc.append( s );
		}	}
		return Terminator.stripTerminators( rc );
	}
	
	public String toString() {
		return sentences().toString( "", ".\n", "." );
	}
	public  String  sentence( int n ) {
		return n >= sentences.size() || n<0 ? "" : sentences.get( n );
	}
	public Paragraph( String s ) {
		sentences = toSentences( stripTags( s ));
}	}
