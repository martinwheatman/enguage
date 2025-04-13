package org.enguage.wikipedia;

import org.enguage.util.Strings;
import org.enguage.util.Terminator;
import org.enguage.util.audit.Audit;
import org.enguage.util.token.Token;
import org.enguage.util.token.TokenStream;
import org.enguage.util.token.TokenStream.Origin;

public class Paragraph {
	
	private Strings sentences;
	public  Strings sentences() {return sentences;}
	
	public  String  sentence( int n ) {
		return n >= sentences.size() ? "" : sentences.get( n );
	}
	
	public Paragraph( String s ) {
		sentences = paraToSentences( stripTags( s ));
	}
	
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
	// see also /org/enguage/wikipedia/HtmlStream.java
	private Strings paraToSentences( String sc ) {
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
	// see also /org/enguage/wikipedia/HtmlStream.java
	public String toString() {
		return sentences().toString( "", ".\n", "." );
	}
	public static void xmain( String[] args ) {
		String s = "Barack Hussein Obama II (born August 4, 1961) is an American politician who was the 44th president of the United States from 2009 to 2017. A member of the Democratic Party, he was the first African-American president. Obama previously served as a U.S. senator representing Illinois from 2005 to 2008 and as an Illinois state senator from 1997 to 2004.";
//				"the mid- to late U.S. 1960s, "
//				+ "\"<a href='asd'>prog</a>\" the early-to-mid 1970s. "
//				+ "And 1973. "
//				+ "Initially, nothing.";
		Paragraph p = new Paragraph( s );
		Audit.log( p.sentence( 0 ));
		Audit.log( "["+ new Strings( s ). toString( Strings.DQCSV ) +"]" );
		Audit.log( ""+ p );
}	}
