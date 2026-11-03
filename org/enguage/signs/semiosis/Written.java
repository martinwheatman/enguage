package org.enguage.signs.semiosis;

import java.util.Iterator;
import java.util.ListIterator;

import org.enguage.signs.repertoires.concepts.Concept;
import org.enguage.signs.sign.Sign;
import org.enguage.signs.sign.interpretant.Intention;
import org.enguage.signs.sign.symbol.pattern.Pattern;
import org.enguage.util.Strings;

public class Written {

	/**  This class builds signs from a string of words. It has
	 *   a minimal set of tokens to define a structure - a semi-
	 *   colon separated list, e.g. On "X": do a; do b; do c.
	 */
	public static final String    SIGN_START_TOKEN = "On";
	public static final String  PATTERN_COMMA_TERM = ",";
	/*		'On "hello", reply "hello to you too".'
	 */
	public static final String  PATTERN_COLON_TERM  = ":";
	public static final String INTENTION_SEPARATOR  = ";";
	public static final String INTENTION_TERMINATOR = ".";
	/*	 	'On "i need QUOTED-THINGS":
	 *			add THINGS to my needs list
	 *			if not, perform "do this"  
	 *			if so, run "ls -l"         
	 *			reply "ok, you need ...".'
	 */
			
	private final Strings utterance;
	
	public Written( Strings sa ) {utterance = new Strings( sa );}
	public Written( String   s ) {this( new Strings( s ));}

	/** =======================================================================
	 * A SIMPLE semi-colon separated list interpreter:
	 * (The emphasis is not on error detection.)
	 */
	private void insertNewIntention( Sign sign, Strings sa ) {
		String cond = Intention.extractConditional( sa );
		int    type = Intention.extractThought( cond, sa );
		sign.append( new Intention( type, sa ));
	}
	
	private Sign doIntention(Iterator<String> utti, Sign sign) {
		Strings sa = new Strings();
		while (utti.hasNext()) {
			String s = utti.next();
			if (s.equals( INTENTION_SEPARATOR  )) {
				insertNewIntention( sign, sa );
				sa = new Strings();
				
			} else if (s.equals( INTENTION_TERMINATOR ))
				break;

			else
				sa.append( s );
		}
		
		if (!sa.isEmpty()) 
			insertNewIntention( sign, sa );
		
		return sign;
	}
	private Sign doIntentions( Iterator<String> si, Sign sign ) {
		if (si.hasNext()) {
			String string = si.next();			
			if ((string.equals(PATTERN_COMMA_TERM) ||
				 string.equals(PATTERN_COLON_TERM)   ) &&
				si.hasNext() )
			{
				doIntention( si, sign );
		}	}
		return sign;
	}
	private Sign doPattern(Iterator<String> si) {
		Sign sign = null;
		if (si.hasNext()) {
			
			String string = si.next();
			if (Strings.isQuoted( string )) {
			
				sign = new Sign()
						.pattern( new Pattern( Strings.trim( string, '"' )))
						.concept( Concept.current() ); // propagate current name
				
				doIntentions( si, sign );
		}	}
		return sign;
	}
	public  Sign toSign() {
		Sign s = null;
		ListIterator<String> si = utterance.listIterator();
		if (si.hasNext()) {
			String str = si.next();
			if (str.equals(SIGN_START_TOKEN))
				s = doPattern( si );
			else
				si.previous();
		}
		return s;
}	} // Written - a "SignBuilder" factory - builds a sign from 'On "xyz": ...; ... .'
