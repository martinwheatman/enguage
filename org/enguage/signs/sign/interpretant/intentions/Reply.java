package org.enguage.signs.sign.interpretant.intentions;

import java.util.ListIterator;

import org.enguage.Config;
import org.enguage.signs.sign.referent.Attribution;
import org.enguage.signs.sign.referent.Felicity;
import org.enguage.signs.sign.referent.Format;
import org.enguage.signs.sign.symbol.Utterance;
import org.enguage.signs.sign.symbol.config.Plural;
import org.enguage.util.Strings;
import org.enguage.util.Terminator;
import org.enguage.util.attr.Context;
import org.enguage.util.audit.Audit;
import org.enguage.util.objectspace.Variable;

public class Reply {

	private static Audit audit= new Audit( "Reply" );

	public Reply() {}
	public Reply( Felicity.Type t ) {type = t;}
	public Reply( Strings a ) {
		this( Felicity.typeFromStrings( a ));
		answer( a.toString() );
	}
	
	/** a Reply is a 'formatted' 'answer', with possibly a 'say' prefix
	 * [ prefix = "according to Douglas Adams"
	 *   answer = '42',
	 *   format = "the answer to life, the universe and everything is ..."
	 * ]
	 */
	
	public  static final String ANSWER_PH = "whatever"; // Placeholder

	private boolean repeated = false;
	public  void    repeated( boolean s ) {repeated = s;}
	public  boolean repeated()            {return repeated;}
	
	// This is used to control Intentions.mediate() loop
	private boolean done = false;
	public  Reply   doneIs( boolean b ) {done = b; return this;}
	public  boolean isDone() {return done;}
	
	private Felicity.Type  type = Felicity.Type.DNU;
	public  Felicity.Type  type() {return type;}
	public  Reply          type( Felicity.Type t ) {type = t; return this;}
	
	public boolean isFelicitous() {
		return  type == Felicity.Type.YES ||
				type == Felicity.Type.OK  ||
				type == Felicity.Type.CHS;
	}
	/* ------------------------------------------------------------------------
	 * Say list
	 */
	private static  Strings say = new Strings();
	public  static  Strings sayOutput() {
		Strings tmp = say;
		say = new Strings();
		return tmp;
	}
	public  static  void    sayAppend( Strings sa ) {
		say.addAll( Terminator.addTerminator( sa ));
	}
	private static String sayToString() {return say.isEmpty()? "" : "SAY: "+ say +"; ";}
	
	/* ------------------------------------------------------------------------
	 * Answer - a simple string "42" or list "coffee and biscuits"?
	 */
	private static final String NO_ANSWER = "";
	
	// Multiple answers: on running commands, one line for each.
	private Strings answers = new Strings();
	public  void    answersAdd( String a ) {answers.add( a );} // will be called from RunHook!!!
	private String  answers() {return answers.toString( Config.andListFormat() );}

	// Backwards compatible: one answer in a single string, e.g. "a coffee and a biscuit"
	public  Reply   answer( String a ) {answers = new Strings(); answers.add( a ); return this;}
	public  String  answer() {return answers();}
	public  boolean answerPlural() {return !answers.isEmpty() && answers.size()!=1;}
	
	private String  answerToString() {return answer().equals("") ? "" : "ANSWER: "+ answer() +"; ";}
	
	/* ------------------------------------------------------------------------
	 * Format - the shape of the reply "x y Z" intention, e.g. x y 24
	 */
	private Format format = new Format();
	public  Reply  format( Strings f ) {
		format.format( Context.deref( f ));
		return this;
	}

	// ------------------------------------------------------
	public String toString() { return sayToString() + format + answerToString();}
	
	private static  boolean verbatim = false; // set to true in handleDNU()
	private static  boolean isVerbatim() {return verbatim;}
	private static  void    verbatimIs( boolean val ) { verbatim = val; }

	/* previous() is used to retrieve the reply from the previous thought. It is
	 * used in implementing imagination.  If the imagination session goes ok,
	 * we need the reply from that session. Was implemented with the equiv 
	 * intention in previous C incarnation.
	 */
	private static  Strings previous = new Strings( "" );
	public  static  Strings previous( Strings rep ) { previous = rep; return previous; }
	public  static  Strings previous() {return previous;}
	
	/* ------------------------------------------------------------------------
	 * Common replies....
	 */
	public void toDnu( Strings thought ) {
		verbatimIs( true ); // repeat exactly on DNU
		// Construct the DNU format
		format( new Strings( Felicity.dnu() + ", ..." ));
		answer( thought.toString() );
		// must come after answer()
		type( Felicity.Type.SOZ );
		verbatimIs( false );
	}
	public void toIdk() {
		format( Felicity.dnk());
		type( Felicity.Type.DNK );
		answer( NO_ANSWER ); // reset
	}
	
	/* ------------------------------------------------------------------------
	 * To strings....
	 */
	private static final String PL_STR = "PL-";
	private static final int     PL_SZ = PL_STR.length();
	
	private Strings pluralise( Strings format, boolean plural ) {
		audit.in( "pluralise", "Fmt="+ format );
		int n = plural ? 2:1;
		ListIterator<String> li = format.listIterator();
		while ( li.hasNext() ) {
			String s = li.next();
			if (s.length() > PL_SZ &&
				s.substring(0, PL_SZ).equals(PL_STR)) // "PL-...." == "PL-" ?
					li.set( Plural.ise( n, s.substring( PL_SZ ) ));
		}
		return audit.out( format );
	}
	private Strings injectAnswer(Strings format, String answer, Strings said) {
		audit.in( "injectAnswer", "fmt="+ format +", ans="+ answer );
		if (format.isEmpty()) {
			
			if (answer.isEmpty())
				format = new Strings( Felicity.dnu() + ", "+ said );
			else // no reply "", run "" answer
				format.append( answer );
			
		} else {
			
			pluralise( format, answerPlural() );
			
			// if required put in answer (verbatim!)
			if (format.contains( Strings.ELLIPSIS ))
				format.replace( Strings.ELLIPSIS_STR, new Strings( answer ));
			
			else if (format.contains( Config.placeholder() ))
				format.replace( Config.placeholder(), new Strings( answer ));
		}
		audit.out( format );
		return format;
	}
	
	public Strings toReferent( Strings said ) {

		Strings reply = format.format(); // don't alter format ;-)
		
		audit.in( "toRef", "[(Reply)"+ this +"]");
		
		if (reply.isEmpty()) { // on: run hook
			reply.append( answer() );
			
		} else { 
			if (Utterance.understoodIs( type() != Felicity.Type.DNU )) {
				// used in disambiguation ordering! >:-O
				if (!repeated())
					previous( reply );
				
			} else
				toDnu( Utterance.previous() );
		}

		// "According to Wikipedia", ...  (set in config.xml)
		// If we've used up a source, attribute it!
		reply = Attribution.attributeSource( reply );
		
		// .. then we can prepend things to say, e.g. caveats
		reply = sayOutput().appendAll( reply );		
		
		// Dereference variables in the format only: the answer is someone
		// else's text, e.g. "A key is needed" is not about a variable A.
		// N.B. before previous(), which keeps this list as the answer goes in.
		reply = Variable.derefOrPop( reply.listIterator());
		
		// finally, remember what we've said...
		previous( reply );
		
		/* ********************************************************************
		 * new strings (below): with, as before, 
		 *                      without breaks formatting of run output.
		 */
		reply = injectAnswer( reply,  answer(), said );
		
		reply = Utterance.externalise( reply, isVerbatim() );
		
		audit.out( reply );
		return reply;
}	}
