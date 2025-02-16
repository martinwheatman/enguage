package org.enguage.util.wiki;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;

import org.enguage.sign.object.Variable;
import org.enguage.sign.object.sofa.Overlay;
import org.enguage.sign.object.sofa.Value;
import org.enguage.util.attr.Attribute;
import org.enguage.util.audit.Audit;
import org.enguage.util.audit.Trace;
import org.enguage.util.strings.Strings;
import org.enguage.util.sys.Fs;

import opt.test.UnitTest;

public class Pronouns {
	private Pronouns() {}
	
	private static final Trace trace = new Trace( "Pronouns" );
	
	private static void readLines( String fname ) {
		trace.IN("readLines");
		Value v = new Value( "variable", fname );
		Audit.log( "filename: "+ v.name() );
		File f = new File( v.name() );
		try (BufferedReader br = new BufferedReader(new FileReader(f))) {
			int i = 1;
			String line;
			boolean found = false;
			while (!found && (line = br.readLine()) != null) {
				found = true;
				Audit.log ( "reading line "+ i++ );
				Attribute a = new Attribute( line );
				Strings strs = new Strings( a.value() );
				for (String s : strs) {
					if (   s.equals( "he"  ) 
						|| s.equals( "his" ) 
						|| s.equals( "him" ))
					{
						new Variable( "they",  "he"  );
						new Variable( "their", "his" );
						new Variable( "them",  "him" );
						break;

					} else if (s.equals(  "she"  ) 
							|| s.equals(  "her"  ) 
							|| s.equals(  "hers" ))
					{
						new Variable( "they",  "she"  );
						new Variable( "their", "hers" );
						new Variable( "them",  "her"  );
						break;

					} else if (s.equals( "they"  )
							|| s.equals( "their" )
							|| s.equals( "them"  ))
					{
						new Variable( "they",  "they"  );
						new Variable( "their", "their" );
						new Variable( "them",  "them"  );
						break;
						
					} else if (s.equals( "it" )
							|| s.equals( "its" ))
					{
						new Variable( "they",  "it"  );
						new Variable( "their", "its" );
						new Variable( "them",  "it"  );
						break;
			}	}	}
		} catch (Exception x) {
			Audit.log( "Error reading file: "+ fname );
		}
		trace.OUT();
	}
	
	public static void xmain( String[] args ) {
		Fs.root( UnitTest.UT_LOCATION );
		Overlay.attach( "uid" );
		readLines( "EXTRACT.ATTRS" );
}	}
