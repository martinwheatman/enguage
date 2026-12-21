package org.enguage.util.mcp;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.enguage.util.sys.Fs;

/** Roles let a request be the same whichever service answers it: "tasks add milk"
 *  is add-tasks to Todoist and something else to another provider.
 *
 *  etc/mcp/SERVER/roles.txt holds a server's answers, one per role action:
 *
 *      tasks add WHAT
 *          sure add-tasks {"tasks":[{"content":"{WHAT}"}]}
 *          say add {WHAT} to todoist
 *
 *  Line 1: the role, the action, and CAPITALISED words for what is said.
 *  Line 2: the tool and its arguments as JSON; "sure" means do it without asking.
 *          {WHAT} is the words said, {id WHICH} the identifier "it" or "the second
 *          one" stands for, {address WHO} a contact's address.
 *  Line 3: optional - how to read it back.
 */
public class Roles {
	private Roles() {}

	public static final String DIR = "etc"+ File.separator +"mcp";

	public static class Answer {
		public String  action, tool, json, say = "";
		public boolean sure = false;
		public Map<String,Object> args; // set by fill()
	}
	public static File file( String server, String name ) {
		return new File( DIR + File.separator + server, name );
	}
	public static List<Answer> answers( String server ) {
		List<Answer> out = new ArrayList<>();
		File f = file( server, "roles.txt" );
		if (!f.exists()) return out;
		Answer a = null;
		for (String line : Fs.stringFromFile( f.getPath()).split( "\r?\n" )) {
			if (line.trim().isEmpty() || line.trim().startsWith( "#" )) continue;
			boolean indented = Character.isWhitespace( line.charAt( 0 ));
			line = line.trim();
			if (!indented) {
				a = new Answer();
				a.action = line;
				out.add( a );
			} else if (a != null && a.tool == null) {
				if (line.startsWith( "sure " )) {a.sure = true; line = line.substring( 5 ).trim();}
				int sp = line.indexOf( ' ' );
				a.tool = sp < 0 ? line : line.substring( 0, sp );
				a.json = sp < 0 ? "{}" : line.substring( sp ).trim();
			} else if (a != null && line.startsWith( "say " ))
				a.say = line.substring( 4 ).trim();
		}
		return out;
	}
	public static boolean plays( String server, String role ) {
		for (Answer a : answers( server )) if (a.action.startsWith( role +" " ) || a.action.equals( role )) return true;
		return false;
	}
	/** every server that ships answers for this role, connected or not */
	public static List<String> known( String role ) {
		List<String> out = new ArrayList<>();
		String[] names = new File( DIR ).list();
		if (names != null) {
			java.util.Arrays.sort( names );
			for (String n : names) if (plays( n, role ) && file( n, "README.md" ).exists()) out.add( n ); // not test servers
		}
		return out;
	}
	private static String escape( String s ) {
		String j = Json.str( s );
		return j.substring( 1, j.length() - 1 );
	}
	/** the answer whose action these words fit, its arguments filled in; null if none */
	public static Answer find( String server, String said, Mcp.Session session ) {
		for (Answer a : answers( server )) {
			StringBuilder re = new StringBuilder();
			List<String> vars = new ArrayList<>();
			for (String w : a.action.split( "\\s+" )) {
				if (re.length() > 0) re.append( "\\s+" );
				if (w.matches( "[A-Z]+" )) {vars.add( w ); re.append( "(.+?)" );}
				else re.append( Pattern.quote( w ));
			}
			Matcher m = Pattern.compile( re.toString(), Pattern.CASE_INSENSITIVE ).matcher( said.trim());
			if (!m.matches()) continue;
			String json = a.json, say = a.say;
			for (int i = 0; i < vars.size(); i++) {
				String v = m.group( i + 1 ).trim(), name = vars.get( i );
				if (v.length() > 1 && v.startsWith( "\"" ) && v.endsWith( "\"" )) v = v.substring( 1, v.length() - 1 );
				if (json.contains( "{id "+ name +"}" ))
					json = json.replace( "{id "+ name +"}", escape( session.resolve( v, "id" )));
				if (json.contains( "{address "+ name +"}" ))
					json = json.replace( "{address "+ name +"}", escape( v.contains( "@" ) ? v : session.address( v )));
				json = json.replace( "{"+ name +"}", escape( v ));
				say  = say.replace(  "{"+ name +"}", v );
			}
			Answer filled = new Answer();
			filled.action = a.action; filled.tool = a.tool; filled.sure = a.sure; filled.say = say;
			filled.args = Json.map( Json.parse( json ));
			return filled;
		}
		return null;
	}
	/** the actions whose tool or arguments this server's contract does not have */
	public static List<String> misfits( String server, List<Object> tools ) {
		List<String> bad = new ArrayList<>();
		for (Answer a : answers( server )) {
			Object tool = null;
			for (Object t : tools) if (Json.text( t, "name" ).equals( a.tool )) tool = t;
			boolean ok = tool != null;
			if (ok) try {
				Map<String,Object> args  = Json.map( Json.parse( a.json.replaceAll( "\\{[^{}\"]+\\}", "x" )));
				Map<String,Object> props = Json.map( Json.at( tool, "inputSchema", "properties" ));
				for (String k : args.keySet()) ok &= props.containsKey( k );
				for (Object r : Json.list( Json.at( tool, "inputSchema", "required" ))) ok &= args.containsKey( r.toString());
			} catch (IllegalArgumentException e) {ok = false;}
			if (!ok) bad.add( a.action.replaceAll( "\\s+[A-Z]+\\b", "" ));
		}
		return bad;
	}
	public static int count( String server ) {return answers( server ).size();}
}
