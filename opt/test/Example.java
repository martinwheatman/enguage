package opt.test;

import org.enguage.Enguage;
import org.enguage.util.Strings;
import org.enguage.util.audit.Audit;

public class Example {

	private static final String defaultUtterance = "i need a coffee";

	public static void main( String[] args ) {
		// "Strings" is simply an array of 'String'
		Strings utterance =
					args.length==0 ? 
							new Strings( defaultUtterance )
							: new Strings( args );
		Enguage enguage = new Enguage(); // default space is Enguage.RW_SPACE 
		
		String reply = enguage.mediateDefaultDebug( utterance );
		Audit.log( reply );
	}
}
