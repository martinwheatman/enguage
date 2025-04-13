package org.enguage.util.html;

import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;

public class HtmlText {

	//private static final String NAME = "HtmlText"
	//private static final Trace trace = new Trace( NAME )
	//private static final Audit audit = new Audit( NAME )
	
	/* Text   : is the HTML content of the paragraphs and their headers.
	 *          This class reads them into an Attributes list.
	 *          E.g.:  Section title:     paragraphs
	 *          +-----------------------+----------------------------+
	 *          |                       | <p>Barack Hussein Obama... |
	 *          +-----------------------+----------------------------+
	 *          |                       | <p>                        |
	 *          +-----------------------+----------------------------+
	 *          | <h3> Early Life </h3> | <p>                        |
	 *          +-----------------------+----------------------------+
	 *          |                       | <p>...                            |
	 *          
	 * For testing, see:- get_the-page_from-.entry
	 */

	private String attrName = "intro";
	
	private Attributes doParagraph( HtmlStream hs ) {
		Attributes    ats = new Attributes();
		StringBuilder  sb = new StringBuilder();
		boolean appending = true;
		
		sb.append( hs.getTextAsString() );
		Html html = hs.getHtml();
		while (!html.isEmpty() &&
				!(html.type() == Html.Type.END &&
				  html.name().equalsIgnoreCase("p")))
		{
			if (appending)
				sb.append( hs.getTextAsString());
			
			html = hs.getHtml();
			if (html.name().equals( "sup" ))
				appending = html.type() == Html.Type.END;
		}

		// ignore empty paragraphs
		if (!sb.toString().trim().equals(""))
			ats.add( new Attribute( attrName, sb.toString().trim() ));
		
		return ats;
	}
	private String doHeader( HtmlStream hs, String tagName ) {
		Strings strs = hs.getText();
		Html html = hs.getHtml();
		while (!html.isEmpty()  &&
				!(html.type() == Html.Type.END &&
				  html.name().equals(tagName)))
		{
			strs.addAll( hs.getText() );
			html = hs.getHtml();
		}
		return strs.toString();
	}

	public Attributes getHtmlPara( HtmlStream hs ) {
		Attributes as = new Attributes();
		if (hs.findNextTag( "p" ))
			as.addAll( doParagraph( hs ));
		return as;
	}
	public Attributes getHtmlHnP( HtmlStream hs ) {
		Attributes as = new Attributes();
		Html html = hs.getHtml();
		
		while (!html.isEmpty()) {
			if (html.type() != Html.Type.END &&
				   (html.name().equalsIgnoreCase( "h2" ) ||
					html.name().equalsIgnoreCase( "h3" ) ||
					html.name().equalsIgnoreCase( "h4" )   ))
				attrName = doHeader( hs, html.name() );
				
			else if (html.name().equalsIgnoreCase(  "p" ) &&
					   html.type() != Html.Type.END)
				as.addAll( doParagraph( hs ));
				
			else
				hs.getText(); // read to next '<'
			
			html = hs.getHtml();
		}
		return as;
	}
}
