package org.enguage.util.html;

import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;

public class HtmlText {

	/* HtmlText : the content of the paragraphs and headers.
	 *   This class reads them into an in-memoryAttributes list.
	 *       +-----------------------+---------------------------+
	 *       | <p>Barack Hussein Obama...                        |
	 *       +-----------------------+---------------------------+
	 *       | <p>                                               |
	 *       +-----------------------+---------------------------+
	 *       | <h3> Early Life </h3> <p>                         |
	 *       +-----------------------+---------------------------+
	 *       | <p>...
	 *      
	 *   => intro="Barack Hussein Obama..."
	 *      early life="..."
	 */

	private String attrName = "intro";
	
	private final String fname;
	private final Attributes attrs;
	public  final Attributes attrs() {return attrs;}
	
	private final String source;
	public  String source() {return source;}
	
	private Topic  topic; // e.g. "Queen Elizabeth The Second"
	public  Topic  topic() {return topic;}
	
	/* --- Simple HTML text (P/Hn) interpreter --- */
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

		// ignore empty paragraphs -- strip tags earlier?
		String str = sb.toString().trim();
		if (!str.equals(""))
			ats.add( new Attribute( attrName, str ));
		
		return ats;
	}
	private String doHeader( HtmlStream hs, String tagName ) {
		Strings strs = hs.getText();
		Html    html = hs.getHtml();
		
		while (!html.isEmpty()  &&
				!(html.type() == Html.Type.END &&
				  html.name().equals(tagName)))
		{
			strs.addAll( hs.getText() );
			html = hs.getHtml();
		}
		return strs.toString();
	}
	private Attributes getHtmlPara( HtmlStream hs ) {
		Attributes as = new Attributes();
		if (hs.findNextTag( "p" ))
			as.addAll( doParagraph( hs ));
		return as;
	}
	private Attributes getHtmlHnP( HtmlStream hs ) {
		Attributes as = new Attributes();
		Html html = hs.getHtml();
		
		while (!html.isEmpty()) {
			if (html.type() != Html.Type.END &&
				   (html.name().equalsIgnoreCase( "h2" ) ||
					html.name().equalsIgnoreCase( "h3" ) ||
					html.name().equalsIgnoreCase( "h4" )   ))
				attrName = doHeader( hs, html.name() );
				
			else if (html.name().equalsIgnoreCase( "p" ) &&
					   html.type() != Html.Type.END)
				as.addAll( doParagraph( hs ));
				
			else
				hs.getText(); // read to next '<'
			
			html = hs.getHtml();
		}
		return as;
	}
	/* --- */
	
	public HtmlText( String fn ) {
		fname  = fn;
		source = Attribution.decodeSource( fname );
		topic  = new Topic(  fname );
		
		// Get text contents as attributes...
		attrs = new Attributes();
		
		// ...this may be heavily weighted towards Wikipedia...
		// ...but we need to ignore 'Contents' headers
		// which are before the first paragraph:
		HtmlStream hs = new HtmlStream( fname );
		attrs.addAll( getHtmlPara( hs ));
		attrs.addAll( getHtmlHnP(  hs ));
}	}
