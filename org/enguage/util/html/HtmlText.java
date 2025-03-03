package org.enguage.util.html;

import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;
import org.enguage.util.audit.Trace;

public class HtmlText {

	private static final String NAME = "HtmlText";
	private static final Trace trace = new Trace( NAME );
	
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
		Attributes ats    = new Attributes();
		trace.in( "doParagraph", "" );
		
		Strings value     = hs.getText();
		boolean appending = true;
		
		Html html = hs.getHtml();
		while (!html.isEmpty() &&
				!(html.type() == Html.Type.END &&
				  html.name().equalsIgnoreCase("p")))
		{
			if (appending)
				value.addAll( hs.getText());
			
			html = hs.getHtml();
			if (html.name().equals( "sup" ))
				appending = html.type() == Html.Type.END;
		}
		if (!value.isEmpty())
			ats.add( new Attribute( attrName, value.toString() ));
		
		trace.out( ats );
		return ats;
	}
	private String doHeader( HtmlStream hs, String tagName ) {
		Strings strs = hs.getText();
		trace.in( "doHeader", "" );
		Html html = hs.getHtml();
		while (!html.isEmpty()  &&
				!(html.type() == Html.Type.END &&
				  html.name().equals(tagName)))
		{
			strs.addAll( hs.getText() );
			html = hs.getHtml();
		}
		return trace.out( strs.toString() );
	}

	public Attributes getHtmlPara( HtmlStream hs ) {
		Attributes as = new Attributes();
		Html html = hs.getHtml();
		trace.in( "getHtmlPara", "html="+ html );
		
		if (hs.findTag( "p" ))
			as.addAll( doParagraph( hs ));
		
		return (Attributes) trace.out( as );
	}
	public Attributes getHtmlHnP( HtmlStream hs ) {
		Attributes as = new Attributes();
		Html html = hs.getHtml();
		trace.in( "getHtmlHnP", "html="+ html );
		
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
		return (Attributes) trace.out( as );
	}
}
