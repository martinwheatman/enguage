package org.enguage.signs.repertoires;

import java.util.TreeSet;

import org.enguage.Config;
import org.enguage.signs.Signs;
import org.enguage.signs.repertoires.concepts.Autoload;
import org.enguage.signs.repertoires.concepts.Concept;
import org.enguage.signs.sign.interpretant.intentions.Engine;
import org.enguage.signs.sign.interpretant.intentions.Reply;
import org.enguage.signs.sign.referent.Felicity;
import org.enguage.signs.sign.symbol.Utterance;
import org.enguage.util.Strings;
import org.enguage.util.attr.Attribute;
import org.enguage.util.audit.Audit;
import org.enguage.util.objectspace.Variable;
import org.enguage.util.objectspace.sofa.Perform;

public class Repertoires {
	
	private Repertoires() {}
	
	public  static final String NAME = "repertoires";
	public  static final int      ID = 216434732;
	private static final Audit audit = new Audit( NAME );
		
	private static Signs signs = new Signs( "user" );
	public  static Signs signs() {return signs;}
	
	private static Signs engine = new Signs( Engine.NAME ).add( Engine.commands() );
	private static Signs engine() {return engine;}
	
	// entry point for Enguage, re-entry point for Intentions
	public static Reply mediate( Utterance u ) {
		audit.in( "mediate", "\""+ u.toString() +"\"" );
		
		Autoload.autoload( u.representamen() ); // unloaded up in Enguage.interpret()
		
		/* At this point we need to rebuild utterance with the (auto)loaded concept,
		 * with any colloquialisms it may have loaded...
		 * Needs to be expanded in case we've expanded any parameters (e.g. whatever)
		 */
		u = new Utterance( u.expanded() );
		
		Reply r = signs.mediate( u );
		if (Felicity.Type.DNU == r.type())
			r = engine().mediate( u );
	
		audit.out();
		return r;
	}
	
	// ------------------------------------------------------------------------
	// ------------------------------------------------------------------------
	// ------------------------------------------------------------------------
	private static Strings doShow( Strings cmds ) {
		Strings rc = Felicity.okay();
		String name = cmds.remove( 0 );
		
		if (name.equals("signs") ||
			name.equals("user"))
			signs.show();
			
		else if (name.equals( Engine.NAME ))
			engine().show();

		else if (name.equals( "intents" ))
			// "i need a coffee" => <implications>
			rc = signs.listIntents(
					new Strings( Attribute.getValue( ""+cmds ) )
			);
			
		else if (name.equals( "all" )) {
			engine.show();
			signs.show();
			
		} else
			rc = Perform.unknownCommand( name, NAME );
		
		return rc;
	}
	
	public static Strings perform( Strings cmds ) {
		Strings rc = Felicity.notOkay( "no commands given to repertoire" );
		audit.in( "perform", "cmds="+ cmds );
		if (!cmds.isEmpty()) {
			String cmd = cmds.remove( 0 );
			
			if (cmd.equals("show"))
				rc = doShow( cmds );
				
			else if (cmd.equals( "variable" ))
				rc = Variable.perform( new Strings( "show" ));
				
			else if (cmd.equals( "list" ))
				/* This becomes less important as the interesting stuff 
				 * becomes auto loaded.  Don't want to list all repertoire
				 * once the repertoire base begins to grow?
				 * May want to ask "is there a repertoire for needs" ?
				 */
				rc = new Strings(
						"loaded repertoires include "+
						new Strings( 
								(TreeSet<String>)Concept.loaded()
						).toString( Config.andListFormat() )
				);
			else
				rc = Perform.unknownCommand( cmd, NAME );
		}
		return audit.out( rc );
}	}
