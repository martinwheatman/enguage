package org.enguage.util.html;

import org.enguage.signs.sign.interpretant.intentions.Reply;
import org.enguage.util.Strings;
import org.enguage.util.audit.Audit;

public class Topic {
	
	private String name; // e.g. "Queen Elizabeth The Second"
	private static final Audit audit = new Audit( "TOPIC" );
	
	private static final String        WARNING = "I had difficulty getting the topic"; 
	private static final Strings TOPIC_WARNING = new Strings( WARNING );
	
	public  Topic( String fname ) {
		// fname = "./fsroot/source/Queen_Elizabeth_The_Second.html"
		String[] source = fname.split( "\\." );
		if (source.length < 2) {
			audit.error( WARNING );
			Reply.sayAppend( TOPIC_WARNING );
		} else {
			String[] path = source[ source.length - 2 ].split( "/" );
			name          = path[ path.length - 1 ].replace( "_", " " );
	}	}
	
	public  String toString() {return name;}

	public  static String decodeSource( String fname ) {
		// e.g. "./fsroot/wikipedia/topic.html" => "wikipedia"
		String[] source = fname.split( "/" );
		// can't be certain of the length of the path...
		// ...so take if from the end!
		return source.length>=2 ? source[ source.length - 2 ] : "";
	}
}
