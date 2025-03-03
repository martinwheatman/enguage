package org.enguage.util.html;

import org.enguage.sign.interpretant.intentions.Reply;
import org.enguage.util.Strings;
import org.enguage.util.audit.Audit;

public class Topic {
	
	private String name; // e.g. "Queen Elizabeth The Second"
	private static final Audit audit = new Audit( "TOPIC" );
	
	private static final String WARNING = "I had difficult getting the topic"; 
	private static final Strings TOPIC_WARNING
			= new Strings( WARNING );
	
	public  Topic( String fname ) {
		// fname = "./fsroot/source/Queen_Elizabeth_The_Second.html"
		String[] source = fname.split( "\\." );
		if (source.length < 2) {
			audit.error( WARNING );
			Reply.say( TOPIC_WARNING );
		}
		String[]   path = source[ source.length - 2 ].split( "/" );

		if (source.length == 0) {
			audit.error( WARNING );
			Reply.say( TOPIC_WARNING );
		} else
			name =  path[ path.length - 1 ].replace( "_", " " );
	}
	
	public  String toString() {return name;}
}
