package org.enguage.util.html;

import org.enguage.util.attr.Attribute;
import org.enguage.util.audit.Audit;
import org.enguage.util.audit.Indentation;
import org.enguage.util.html.Html.Type;
import org.enguage.util.strings.Strings;
import org.enguage.util.token.Token;
import org.enguage.util.token.TokenStream;

public class HtmlStream {
	
	public  static final int         ID = 154478; // "html"
	private        final TokenStream ts;

	public HtmlStream( String fname ) {ts = new TokenStream( fname );}
	
	private Attribute getAttribute( TokenStream ts ) {
		String  name = ts.getString();
		String value = "";
		if (name.matches( "[a-zA-Z-]+")) {
			if (ts.getString().equals("=")) { // '='
				value = ts.getString();
				value = Strings.trim( value, '\'' );
				value =	Strings.trim( value, '"' );
			} else
				value = name; // name => name'name'
		} else { // '/' or '>'
			ts.putBack();
			name = "";
		}
		return new Attribute( name, value );
	}
	public Html getHtml() {
		// double quotes: <name="value""> -- yes, dump this
		ts.dumpDoubleQuotes( true );
		Html html = new Html();
		while (ts.hasNext()) {
			if (ts.getString().equals( "<" )) {
				html.name( ts.getString() );
				if (html.name().equals("/")) {
					html.type( Html.Type.END );
					html.name( ts.getString() );
					ts.expectLiteral( ">" );
				} else {
					Attribute a = getAttribute( ts );
					while (!a.name().equals("")) { // isEmpty() !
						html.add( a );
						a = getAttribute( ts );
					}
					String word = ts.getString();
					if (word.equals( "/" )) {
						html.type( Type.STANDALONE );
						ts.getString();
				}	}
				break;
		}	}
		return html;
	}
	public Strings getText() {
		// double quotes: "\"""\"""'""'" -- don't dump
		ts.dumpDoubleQuotes( false );
		Strings text = new Strings();
		while (ts.hasNext()) {
			Token token = ts.getNext();
			if (token.string().equals("<")) {
				ts.putBack();
				break;
			}
			text.add( token.string() );
		}
		return text;
	}
	private Strings filterText() {
		Strings text = new Strings();
		Strings tmp  = getText();
		if (!tmp.isEmpty()) {
			if (tmp.get( 0 ).equals("&") && tmp.size() == 4) {
				String ch = tmp.get( 2 ); 
				if (ch.equals( "40" ))
					text.add( "(" );
				else if (ch.equals( "41" ))
					text.add( ")" );
				// else ignore
			} else
				text.addAll( tmp );
		}
		return text;
	}
	private Strings skipTag( Html html ) {
		int n = 1;
		String nm = html.name();
		while (n > 0) {
			html = getHtml(); // move to the next tag
			//Audit.log( "Skipping: "+ html.name() +" "+ (html.type() == Type.END ? "close" : "open"));
			if (html.name().equals( nm ))
				n += html.type() == Type.END ? -1 : 1;
		}
		return filterText(); // return any trailing text!
	}
	public Strings getContent( String name ) {
		Strings text = getText();
		Html    html = getHtml();
		
		while (!html.name().equals( name ) ||
				html.type() != Type.END )
		{
			// in case text is broken into sections
			if (html.name().equals( "br" )) text.add( ";" );
			
			// skip style content
			if (html.name().equals( "style" ))
				getText(); // move to the next tag
			
			// skip hidden content
			else if (html.attributes().contains( "style", "display:none" ))
				text.addAll( skipTag( html ));
			
			else
				text.addAll( filterText() );
			html = getHtml();
		}
		return text;
	}
	public void prettyPrint() {
		Indentation ind = new Indentation();
		StringBuilder sb = new StringBuilder();
		
		Strings strs = getText();
		if (!strs.isEmpty())
			sb.append( strs.toString() +"\n" );
		
		Html html = getHtml();
		while (!html.isEmpty()) {
			
			sb.append( ind.toString() + html.toString() );
			
			strs = getText();
			sb.append( strs.toString() +"\n" );
			
			if (html.type() == Type.BEGIN) ind.incr();
			else if (html.type() == Type.END) ind.decr();
			
			html = getHtml();
		}
		Audit.log( sb.toString() );
}	}
