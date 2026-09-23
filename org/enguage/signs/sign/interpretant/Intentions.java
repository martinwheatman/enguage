package org.enguage.signs.sign.interpretant;

import java.util.ArrayList;
import java.util.Iterator;

import org.enguage.signs.sign.interpretant.intentions.Reply;
import org.enguage.signs.sign.referent.Felicity;
import org.enguage.util.Strings;
import org.enguage.util.attr.Attributes;
import org.enguage.util.audit.Audit;

public class Intentions extends ArrayList<Intention> {
	
	//private static final Audit audit = new Audit("Intentions"
	private static final long  serialVersionUID = 0L;

	public Intentions append(        Intention in ){add( in ); return this;}
	public Intentions insert( int i, Intention in ){add( i==-1 ? 0 : i, in ); return this;}
	public Intentions insert( Intention intn ) {
		int sz = size();
		if (sz == 0)
			insert( 0, intn );
		else {
			// reply always goes at the end
			Intention in = get( sz-1 );
			if (in.type() == Intention.N_REPLY)
				insert( sz-1, intn );
			else // end is not a reply, append list
				add( intn );
		}
		return this;
	}

	// Various separators for sep() and toSpokenList()
	private static final String      AND_SEP = "; and, ";
	private static final String     THEN_SEP = "; then, ";
	private static final String     ELSE_SEP = "; otherwise, ";
	private static final String       IF_SEP = "if ";
	private static final String AND_THEN_SEP = "; and then, ";
	
	public static String sep( int type, boolean first ) {
		// a REPLY will force a break in the description.
		if (type == Intention.N_REPLY      ||
		    type == Intention.N_THEN_REPLY ||
		    type == Intention.N_ELSE_REPLY)
			return Intentions.ELSE_SEP;
		else
			return first ? Intentions.THEN_SEP : Intentions.AND_THEN_SEP;
	}


	private String getSep( String sep, String line ) {
		if (line.startsWith( IF_SEP )
				&& (sep.equals( THEN_SEP ) ||
					sep.equals( AND_THEN_SEP )))
		{ // X, and, if so Y
			sep = AND_SEP;
		}
		return sep;
	}

	// ------------------------------------------------------------------------
	// Printing list in various formats...
	public String toXml() {
		StringBuilder sb = new StringBuilder();
		
		Audit.incr();
		for (Intention in : this)
			in.toXml( sb );
		Audit.decr();
		
		return sb.toString();
	}
	// ------------------------------------------------------------------------
	public String toStringIndented( boolean auditIntents ) {
		StringBuilder sb = new StringBuilder();
		int sz = size();
		if (sz == 1)
			sb.append( ", "+ get( 0 ));
		else if (sz > 1) {
			int line = 0;
			for (Intention in : this)
				in.toStringIndented( sb, line++, auditIntents );
		}
		return sb.toString();
	}
	// ------------------------------------------------------------------------
	// ------------------------------------------------------------------------
	// to implies description... "what does X imply"
	// called from Repertoires.perform().Signs.listIntents()
	private Strings toSpoken( String s, Attributes matches ) {
		Strings strs = new Strings();
		if (s.equals( "..." )) // lets not put in Config.placeholder()!
			strs.append( "whatever-it-was" );
			
		else if (Strings.isUpperCase( s ) && !s.equals("A")
				&& !s.equals("I") && !s.equals(","))
		{ // I is ok
			String tmp = matches.deref( s );
			if (!tmp.equals( s ))
				strs.append( tmp );
			else
				strs.append( s.toLowerCase() );
			
		} else
			strs.append( s );

		return strs;
	}
	private Strings fromRemovedQuotes( Attributes matches, String str ) {
		Strings strs = new Strings();
		for (String s : new Strings( str )) {
			if (Strings.isQuoted( s )) {
				s = Strings.stripQuotes( s );
				for (String t : new Strings( s ))
					strs.addAll( toSpoken( t, matches ));
			} else
				strs.addAll( toSpoken( s, matches ));
		}
		return strs;
	}
	public Strings toSpokenList( Attributes matches ) {
		Strings strs = new Strings();
		if (this.isEmpty()) {
			strs.append( "nothing" );
		} else {
			int line = 0;
			String sep = "";
			for (Intention in : this) {
				String str = in.toString();
				sep = getSep( sep, str );
				strs.append( sep );
				
				strs.addAll( fromRemovedQuotes( matches, str ));
				
				sep = sep( in.type(), line==0 );
				line = sep.equals( ELSE_SEP ) ? 0 : ++line;
		}	}
		return strs;
	}
	// ------------------------------------------------------------------------
	// simple printing of list of intentions, "what does this imply"
	// called from Spoken factory - perform().doList()
	public Strings toSpokenList() {
		Strings sb = new Strings();
		if (this.isEmpty()) {
			sb.append( "nothing" );
		} else {
			int line = 0;
			String sep = "";
			for (Intention in : this) {
				String str = in.toString();
				sep = getSep( sep, str );
				sb.append( sep );
				
				// "SOMETHING" -> "that something"
				for (String s : new Strings( str )) { // English-isms
					if (Strings.isUpperCase( s ) && !s.equals("A")
							&& !s.equals("I") && !s.equals(",")) // I is ok
						sb.append( "that" );
					sb.append( s.toLowerCase() );
				}

				sep = sep( in.type(), line==0 );
				line = sep.equals( ELSE_SEP ) ? 0 : ++line;
		}	}
		return sb;
	}
	// ------------------------------------------------------------------------
	// ------------------------------------------------------------------------
	
	public Reply mediate() {
		// It's 'okay' if there are no intentions (e.g. "i can say X")
		Reply r = new Reply( Felicity.okay() );
		
		Iterator<Intention> ai = this.iterator();
		while (ai.hasNext()) {
			Intention in = ai.next();

			if (in.type() == Intention.N_FINALLY)
				in.andFinally();

			else if (!r.isDone()) // 'done' is maintained within r
				// think, do, say...
				// ...think (&run) will replace r
				r = in.mediate( r );
		}
		return r;
}	}
