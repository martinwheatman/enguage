package org.enguage.signs.semiosis.concepts;

import org.enguage.signs.sign.interpretant.hooks.Perform;
import org.enguage.signs.sign.referent.Felicity;
import org.enguage.signs.sign.symbol.config.Plural;
import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;
import org.enguage.util.audit.Audit;
import org.enguage.util.objectspace.Variable;

public class Similarity {
	public  static final String       NAME = "similarity";
	private static final Audit       audit = new Audit( NAME );
	public  static final int            ID = 230093813; //Strings.hash( "similarity" )

	private static Attributes similarities = new Attributes();
	
	
	private static boolean load( String name, String load, String from, String to ) {
		boolean loaded = (null != Autoload.get( name ));
		if (!loaded) {
			String loadedConcept = Concept.loadConceptFile( load, from, to );
			if (!loadedConcept.equals( "" )) {
				Autoload.put( loadedConcept );
				loaded = true;
		}	}
		return loaded;
	}
	public  static void autoload( Strings utterance ) {
		// utterance="i want a coffee" => load( "want+wants.txt", "need+needs.txt", "need", "want" )
		for (String synonym : similarities.matchNames( utterance )) {
			String existing = similarities.value( synonym );
			if (!load( synonym, existing, existing, synonym )                      &&
				!load( synonym, Concept.dictName( existing ), existing, synonym )  && // pick up dictionary naming format
				!load( synonym+Concept.USECASE_CONNECTOR+Plural.plural( synonym ),
				       existing+Concept.USECASE_CONNECTOR+Plural.plural( existing ),  existing, synonym ) &&
				!load( Plural.plural(  synonym )+Concept.USECASE_CONNECTOR+synonym,
				       Plural.plural( existing )+Concept.USECASE_CONNECTOR+existing, existing, synonym ) &&
				!load( Concept.dictName(synonym)+Concept.VARIABLE_ENDING, Concept.dictName(existing)+Concept.VARIABLE_ENDING, existing, synonym)
				)
			{
				audit.error( "NOT loaded (existing="+ existing +", syn="+ synonym +", "+ Concept.dictName( existing )+")!" );
				audit.error( "NOT loaded (     syn="+ synonym +", plu="+ Concept.dictName(existing)+Concept.VARIABLE_ENDING +", "+ Concept.dictName( existing )+")!" );
		}	}
		//audit.out();
	}
	private  static void autoUnload( String name ) {
		if (Autoload.unloadConditionally( name ) ||
			Autoload.unloadConditionally( name+Concept.USECASE_CONNECTOR+Plural.plural( name )) ||
			Autoload.unloadConditionally( Plural.plural( name )+Concept.USECASE_CONNECTOR+name ) ||
			Autoload.unloadConditionally( Concept.dictName( name +Concept.VARIABLE_ENDING )))
		;
	}
	public  static Strings perform( Strings cmds ) {
		// e.g. ["create", "want", "need"]
		audit.in( "interpret", "cmds="+ cmds );
		Strings rc = Felicity.notOkay( "no "+ NAME +" commands given" );
		if (!cmds.isEmpty()) {
			int     sz = cmds.size();
			String cmd = cmds.remove( 0 );
			rc = Felicity.okay();
			
			if (cmd.equals( "between" ) && sz>3) {
				// e.g. "create want / need"
				Attribute a = new Attribute(
						Attribute.value( cmds.getUntil( "and" )).toString( Strings.UNDERSC ),   //from
						Attribute.value( cmds                  ).toString( Strings.UNDERSC ) ); // to
				if (!similarities.hasName( a.name() )) similarities.add( a );
			
			} else if (cmd.equals( "destroy" ) && sz==2) {
				// e.g. "destroy want"
				String name = cmds.toString( Strings.UNDERSC );
				similarities.remove( name );				
				autoUnload( name );
				
			} else if (cmd.equals( "save" ))
				Variable.set( NAME, similarities.toString());
			
			else if (cmd.equals( "recall" ))
				similarities = new Attributes( Variable.get( NAME ));
			
			else rc = Perform.unknownCommand( cmd, NAME );				
		}
		audit.out( rc );
		return rc;
	}
	public  static void test( String cmd ) {
		perform( new Strings( cmd ));
	}
	public static void xmain( String[] args ) {
		Audit.on();
		test( "create want / need" );
		test( "save" );
		test( "destroy want" );
}	}
