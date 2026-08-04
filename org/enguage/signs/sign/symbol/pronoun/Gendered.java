package org.enguage.signs.sign.symbol.pronoun;

import java.util.ArrayList;
import java.util.ListIterator;

import org.enguage.signs.sign.referent.Felicity;
import org.enguage.util.Strings;

// ////////////////////////////////////////////////////////////////////////
// gender...
//
public class Gendered {
	// neutral is second to hold all plural pronouns...
	public static final    int         PERSONAL = 0;
	public static final    int MIN =   PERSONAL;
	public static final    int          NEUTRAL = 1;
	public static final    int        MASCULINE = 2;
	public static final    int         FEMININE = 3;
	public static final    int       UNGENDERED = 4;
	public static final    int MAX = UNGENDERED;
	
	public static final String    neutral = "neutral";
	public static final String   feminine = "feminine";
	public static final String  masculine = "masculine";
	public static final String   personal = "personal";
	
	static class Genders extends ArrayList<Gendered> {
		public static final long serialVersionUID = 0l;
		public Genders append( Gendered g ) {super.add( g ); return this;}
	}
		
	public Gendered( String nm, int gdr ) { name = nm; gender = gdr;}

	int gender = -1;
	
	private String name;
	public  String name() { return name;}
	
	static Strings add (Strings sa) {
		// e.g. add masculine martin feminine ruth
		Strings rc = Felicity.okay();
		while (rc.equals( Felicity.okay() ) && sa.size() > 1) {
			String gender = sa.remove( 0 );
			if (gender.equals( masculine ))
				masculineIs( sa.remove( 0 ));
			else if (gender.equals( feminine ))
				feminineIs( sa.remove( 0 ));
			else if (gender.equals( personal ))
				personalIs( sa.remove( 0 ));
			else if (gender.equals( neutral ))
				neutralIs( sa.remove( 0 ));
			else
				rc = Felicity.notOkay( gender +" is an unknown gender" );
		}
		return rc;
	}

	static Genders gendered = new Genders()
		.append( new Gendered( "he",  MASCULINE ))
		.append( new Gendered( "his", MASCULINE ))
		.append( new Gendered( "him", MASCULINE ))
		.append( new Gendered( "she", FEMININE  ))
		.append( new Gendered( "her", FEMININE  ))
		.append( new Gendered( "she", FEMININE  ))
		.append( new Gendered( "i",   PERSONAL  ))
		.append( new Gendered( "me",  PERSONAL  ))
		.append( new Gendered( "my",  PERSONAL  ))
		.append( new Gendered( "it",   UNGENDERED  ))
		.append( new Gendered( "they",  UNGENDERED  ))
		.append( new Gendered( "them",  UNGENDERED  ))
		.append( new Gendered( "he or she",  NEUTRAL  ))
		.append( new Gendered( "him or her",  NEUTRAL  ))
		.append( new Gendered( "his or her",  NEUTRAL  ))
		.append( new Gendered( "their",       NEUTRAL  ));
	
	
	static int valueMfn( String s ) {
		if (Pronoun.possessive( s )) s = s.substring( 0, s.length()-Pronoun.possession().length());
		return isNeutral(      s ) ? UNGENDERED
				: isPersonal(  s ) ? PERSONAL
				: isMasculine( s ) ? MASCULINE
				: isFeminine(  s ) ? FEMININE : NEUTRAL ;
	}
	static void    neutralIs(   String wd ) {
		removeAll( wd );
		gendered.add( new Gendered( wd, NEUTRAL ));
	}
	static boolean isNeutral(   String wd ) { return isGendered( wd, NEUTRAL );}
	static void    feminineIs(  String wd ) {
		removeAll( wd );
		gendered.add( new Gendered( wd, FEMININE ));
	}
	static boolean isFeminine(  String wd ) { return isGendered( wd, FEMININE );}
	static void    masculineIs( String wd ) {
		removeAll( wd );
		gendered.add( new Gendered( wd, MASCULINE ));
	}
	static boolean isMasculine( String wd ) { return isGendered( wd, MASCULINE );}
	static void    personalIs( String wd ) {
		removeAll( wd );
		gendered.add( new Gendered( wd, PERSONAL ));
	}
	static boolean isPersonal( String wd ) { return isGendered( wd, PERSONAL );}
	static void removeAll( String name ) {
		ListIterator<Gendered> gi = gendered.listIterator();
		while (gi.hasNext())
			if (gi.next().name().equals( name )) 
				gi.remove();
	}
	static boolean isGendered( String name, int gender ) {
		ListIterator<Gendered> gi = gendered.listIterator();
		while (gi.hasNext()) {
			Gendered g = gi.next();
			if (g.name().equals( name ) && g.gender == gender )
				return true;
		}
		return false;
}	}
