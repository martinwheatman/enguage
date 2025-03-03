package org.enguage.util.html;

import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;
import org.enguage.util.audit.Trace;

public class HtmlDisambiguationPage {

	private HtmlDisambiguationPage() {}

	private static final String NAME = "HtmlDisambiguation";
	private static final Trace trace = new Trace( NAME );

	private static final String SEP = "@";
	private static String attribsName = "";
	private static String sectionName = "";

	private static Attributes doA( HtmlStream hs, Attributes a ) {
		Attributes ats    = new Attributes();
		trace.in( "doA", "attributes="+ a );
		
		// ======== read the anchor - but ignore!
		Strings value     = hs.getText();
		Html html = hs.getHtml();
		while (!html.isEmpty() &&
				!(html.type() == Html.Type.END &&
				  html.name().equalsIgnoreCase("a")))
		{
			value.addAll( hs.getText());
			html = hs.getHtml();
		}
		
		// ======== ...but do add the relevant details from the a:OPEN
		ats.add(
			new Attribute(
				sectionName +" "+ attribsName,
				a.value( "title" ) +SEP+ a.value( "href" )
		)	);
		
		trace.out( ats );
		return ats;
	}
	private static Attributes doLi( HtmlStream hs ) {
		Attributes ats    = new Attributes();
		trace.in( "doLi", "" );
		Strings value     = hs.getText(); // ignoring this ftm
		
		Html html = hs.getHtml();
		while (!html.isEmpty() &&
				!(html.type() == Html.Type.END &&
				  html.name().equalsIgnoreCase("li")))
		{
			if (html.name().equals( "a" )) {
				ats.addAll( doA( hs, html.attributes() ));
				
			} else {
				Strings s = hs.getText();
				value.addAll( s ); // ignoring this ftm
			}
			
			html = hs.getHtml();
		}
		trace.out( ats );
		return ats;
	}
	private static String doHeader( HtmlStream hs, String tagName ) {
		trace.in( "doHeader", "" );
		Strings strs = hs.getText();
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
	public static Attributes doHtml( HtmlStream hs ) {
		Attributes as = new Attributes();
		Html html = hs.getHtml();
		boolean parasfound = false;  // 'Contents' header is before paras
		trace.in( "doHtml", "html="+ html );
		while (!html.isEmpty() &&
				!(parasfound && html.name().equalsIgnoreCase("style")))
		{
			if (html.name().equalsIgnoreCase( "div" ) &&
				html.attributes().contains("class","mw-heading"))
			
				parasfound = true;
				
			else if (parasfound &&
					(html.name().equalsIgnoreCase( "h2" ))&&
							 html.type() != Html.Type.END) {
				
				sectionName = doHeader( hs, html.name() );
				attribsName = "";
			
			} else if (parasfound &&
					(html.name().equalsIgnoreCase( "h3" )) &&
					 html.type() != Html.Type.END) {
			
				attribsName = doHeader( hs, html.name() );
				sectionName = "";
				
				
			} else if (parasfound &&
					html.name().equalsIgnoreCase(  "li" ) &&
					html.type() != Html.Type.END)
			
				as.addAll( doLi( hs ) );
			
			html = hs.getHtml();
		}
		trace.out( as );
		return as;
}	}
