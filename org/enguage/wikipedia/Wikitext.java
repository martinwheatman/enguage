package org.enguage.wikipedia;

import org.enguage.util.attr.Attributes;
import org.enguage.util.html.Attribution;
import org.enguage.util.html.HtmlStream;
import org.enguage.util.html.HtmlText;

public class Wikitext extends HtmlText {
	
	private final String fname;
	private final Attributes attrs;
	public  final Attributes attrs() {return attrs;}
	
	private final String source;
	public  String source() {return source;}
	
	public Wikitext( String fn ) {
		fname  = fn;
		source = Attribution.decodeSource( fname );
		
		// Get text contents as attributes...
		attrs = new Attributes();
		
		// ...but we need to ignore 'Contents' headers
		// which are before the first paragraph:
		HtmlStream hs = new HtmlStream( fname );
		attrs.addAll( getHtmlPara( hs ));
		attrs.addAll( getHtmlHnP( hs ));
	}

	public boolean isaDisabiguationPage() {
		return attrs.size() == 1;
}	}
