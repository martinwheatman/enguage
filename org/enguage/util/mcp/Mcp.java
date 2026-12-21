package org.enguage.util.mcp;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.enguage.signs.semiosis.concepts.Autoload;
import org.enguage.signs.semiosis.concepts.Concept;
import org.enguage.util.Strings;
import org.enguage.util.sys.Fs;

/** perform "mcp ..." - lets a repertoire use any Model Context Protocol server.
 *
 *  Called in-process with a list of words: no shell is involved.  Every command
 *  answers in speakable text beginning "ok," or "sorry,".  Identifiers, addresses
 *  and tokens stay in here; the engine only ever sees words.
 *
 *    mode live|replay|record|dry       search WORDS           connect SERVER      done
 *    disconnect SERVER              servers                tools SERVER
 *    describe SERVER TOOL           call SERVER TOOL ARGS  confirm | cancel    more
 *    journal last|count             refresh SERVER
 *    resources SERVER               read SERVER NAME       prompts SERVER      prompt SERVER NAME
 */
public class Mcp {
	private Mcp() {}

	public  static final int ID = 8882; // Strings.hash( "mcp" )

	private static final String RPT = "mcp/"; // concept name prefix: rpts/mcp/<server>.txt

	// well-known servers; more come from "search" or from <root>/mcp/servers.json
	private static final String KNOWN =
			"{\"notion\":  {\"url\":\"https://mcp.notion.com/mcp\"},"+
			" \"deepwiki\":{\"url\":\"https://mcp.deepwiki.com/mcp\"},"+
			" \"gmail\":   {\"url\":\"https://gmailmcp.googleapis.com/mcp/v1self\"},"+
			" \"calendar\":{\"url\":\"https://calendarmcp.googleapis.com/mcp/v1self\"},"+
			" \"todoist\": {\"url\":\"https://ai.todoist.net/mcp\"},"+
			" \"linear\":  {\"url\":\"https://mcp.linear.app/mcp\"},"+
			" \"asana\":   {\"url\":\"https://mcp.asana.com/mcp\"},"+
			" \"slack\":   {\"url\":\"https://mcp.slack.com/mcp\"},"+
			" \"maps\":    {\"url\":\"https://mapstools.googleapis.com/mcp\"},"+
			" \"weather\": {\"url\":\"https://gateway.pipeworx.io/weather/mcp\"},"+
			" \"jira\":    {\"url\":\"https://mcp.atlassian.com/v2/mcp\"},"+
			" \"faceabot_wikipedia\":{\"url\":\"https://faceabot.com/tools-mcp/wikipedia\"}}";

	// ------------------------------------------------------------------ state
	private static String mode    = env( "ENGUAGE_MCP", "live" ); // live | replay | record
	private static String variant = "";                           // replay fixture suffix
	private static final Map<String,Wire>   wires     = new HashMap<>();
	private static final Map<String,Object> contracts = new HashMap<>();
	private static final List<String>       journal   = new ArrayList<>();
	private static final Set<String>        checked   = new HashSet<>();
	private static Object[] pending  = null; // server, tool, args
	private static String   awaiting = null; // server whose sign-in is in the browser
	private static final Session session = new Session();

	/** What the last result left behind, so that "it" and "the second one" mean something. */
	public static class Session {
		public String server = "";
		public final List<String[]> items = new ArrayList<>(); // {id, label}
		public int    focus = -1;
		public String more  = "";

		private static final List<String> ORDINALS = Arrays.asList(
				"first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth" );

		public final Map<String,String> fields = new HashMap<>(); // of the last single thing: runid -> r1

		/** a spoken reference => the identifier it stands for; anything else is returned as given.
		 *  "it" for a parameter the last result had a field for means that field: after a run
		 *  that returned a datasetId, "dataset id it" is that dataset, not the run.
		 */
		public String resolve( String said, String param ) {
			String v = said.toLowerCase().replaceAll( "^(the|number) | one$", "" ).trim();
			int n = -1;
			if (v.matches( "it|that|this" )) {
				String want = Speak.norm( param );
				for (Map.Entry<String,String> f : fields.entrySet())
					if (f.getKey().equals( want ) || (want.length() > 2 && f.getKey().endsWith( want ))) return f.getValue();
				n = focus >= 0 ? focus : items.size() == 1 ? 0 : -2;
			} else if (ORDINALS.contains( v )) n = ORDINALS.indexOf( v );
			else if (v.equals( "last" ))     n = items.size() - 1;
			else if (v.matches( "\\d+" ) && said.toLowerCase().startsWith( "number" )) n = Integer.parseInt( v ) - 1;
			else { // by what it was called, if that picks out exactly one
				int hit = -1, hits = 0;
				for (int i = 0; i < items.size(); i++)
					if (items.get( i )[ 1 ].toLowerCase().contains( v )) {hit = i; hits++;}
				if (hits == 1) n = hit;
			}
			if (n == -1) return said;
			if (n < 0 || n >= items.size() || items.get( n )[ 0 ].isEmpty())
				throw new IllegalArgumentException( "which one is that" );
			focus = n;
			return items.get( n )[ 0 ];
		}
		/** a name => an address, from <root>/mcp/contacts.json {"ruth":"ruth@example.com"} */
		public String address( String name ) {
			File f = new File( root(), "contacts.json" );
			String a = f.exists() ? Json.text( Json.parse( Fs.stringFromFile( f.getPath())), name.toLowerCase()) : "";
			if (a.isEmpty()) throw new IllegalArgumentException( "there is no address for "+ name );
			return a;
	}	}

	// ------------------------------------------------------------------ files
	private static String env( String name, String def ) {
		String v = System.getProperty( name, System.getenv( name ));
		return v == null ? def : v;
	}
	private static File root() {return new File( Fs.root(), "mcp" );}
	public  static File dir( String server ) {return new File( root(), server );}
	private static File contractFile( String server ) {return new File( dir( server ), "contract.json" );}
	private static File repertoireFile( String server ) {return new File( Concept.spokenName( RPT + server ));}

	private static Map<String,Object> directory() {
		Map<String,Object> d = Json.map( Json.parse( KNOWN ));
		File f = new File( root(), "servers.json" );
		if (f.exists())
			for (Map.Entry<String,Object> e : Json.map( Json.parse( Fs.stringFromFile( f.getPath()))).entrySet()) {
				Map<String,Object> entry = Json.map( d.get( e.getKey())); // add to a built-in one, e.g. a client id
				entry.putAll( Json.map( e.getValue()));
				d.put( e.getKey(), entry );
			}
		return d;
	}
	/** url, command, client_id, client_secret for a server; null if unknown */
	public static Object settings( String server ) {
		return directory().get( server );
	}
	private static void remember( String server, Object entry ) {
		File f = new File( root(), "servers.json" );
		Map<String,Object> d = f.exists() ? Json.map( Json.parse( Fs.stringFromFile( f.getPath()))) : Json.obj();
		Map<String,Object> merged = Json.map( d.get( server )); // keep a key or client id added by hand
		merged.putAll( Json.map( entry ));
		d.put( server, merged );
		root().mkdirs();
		Fs.stringToFile( f.getPath(), Json.str( d ));
	}
	private static List<String> connected() {
		Set<String> s = new TreeSet<>();
		String[] names = root().list();
		if (names != null)
			for (String n : names) if (contractFile( n ).exists()) s.add( n );
		return new ArrayList<>( s );
	}
	private static List<Object> tools( String server ) {
		if (!contracts.containsKey( server ) && contractFile( server ).exists())
			contracts.put( server, Json.parse( Fs.stringFromFile( contractFile( server ).getPath())));
		return Json.list( Json.at( contracts.get( server ), "tools" ));
	}
	private static Object tool( String server, String said ) {
		for (Object t : tools( server )) {
			String name = Json.text( t, "name" );
			if (Speak.norm( name ).equals( Speak.norm( said )) ||
			    Speak.norm( Speak.spoken( name, server )).equals( Speak.norm( said ))) return t;
		}
		return null;
	}

	// ------------------------------------------------------------------- wire
	private static Wire wire( String server ) throws IOException {
		Wire w = wires.get( server );
		if (w == null) {
			Object s = settings( server );
			if (offline())                                  w = new Wire.Replay( server, variant );
			else if (s == null)                             throw new IOException( server +" is new to me" );
			else if (!Json.text( s, "command" ).isEmpty())  w = new Wire.Stdio( Json.text( s, "command" ));
			else                                            w = new Wire.Http( server, Json.text( s, "url" ));
			wires.put( server, w );
		}
		return w;
	}
	/** replay answers from recordings; dry needs only the stored contract and says what it would call */
	private static boolean offline() {return mode.equals( "replay" ) || mode.equals( "dry" );}
	private static Object rpc( String server, String method, Object params ) throws IOException {
		if (env( "ENGUAGE_MCP_DEBUG", null ) != null) // see exactly what is sent
			System.err.println( "mcp> "+ server +" "+ method +" "+ Json.str( params ));
		Object result = wire( server ).rpc( method, params );
		if (mode.equals( "record" )) Wire.record( server, method, params, result );
		return result;
	}
	private static List<Object> listAll( String server, String method, String member ) throws IOException {
		List<Object> all = new ArrayList<>();
		Object cursor = null;
		do {
			Object page = rpc( server, method, cursor == null ? null : Json.obj( "cursor", cursor ));
			all.addAll( Json.list( Json.at( page, member )));
			cursor = Json.at( page, "nextCursor" );
		} while (cursor != null && all.size() < 1000);
		return all;
	}
	private static void forget( String server ) {
		Wire w = wires.remove( server );
		if (w != null) w.close();
		contracts.remove( server );
	}

	// --------------------------------------------------------------- commands
	private static String hash( Object o ) {
		return Integer.toHexString( Json.str( o ).hashCode());
	}
	/** fetch the tool list, store it as the contract and (re)write the server's repertoire */
	private static List<Object> generate( String server ) throws IOException {
		List<Object> tools = listAll( server, "tools/list", "tools" );
		dir( server ).mkdirs();
		Fs.stringToFile( contractFile( server ).getPath(), Json.str( Json.obj( "tools", tools )));
		contracts.remove( server );

		File pack = Roles.file( server, "pack.txt" ); // optional hand-written shortcuts that name the server
		File rpt  = repertoireFile( server );
		rpt.getParentFile().mkdirs();
		Fs.stringToFile( rpt.getPath(), Speak.repertoire(
				server, tools, hash( tools ), pack.exists() ? Fs.stringFromFile( pack.getPath()) : "" ));
		Autoload.unloadConditionally( RPT + server ); // so the next utterance loads the new one
		Concept.add( RPT + server );
		checked.add( server );
		return tools;
	}
	private static String count( int n, String what ) {return n +" "+ what + (n == 1 ? "" : "s");}
	private static String connected( String server, List<Object> tools ) {
		int bad = Roles.misfits( server, tools ).size();
		return "ok, "+ server +" is connected, it has "+ count( tools.size(), "tool" )
				+ (bad == 0 ? "" : ", "+ count( bad, "shortcut" ) +" no longer fit it, say check "+ server +" shortcuts");
	}
	// ------------------------------------------------------------------ roles
	private static File prefs() {return new File( root(), "roles.json" );}
	private static String provider( String role ) {
		List<String> able = new ArrayList<>();
		for (String s : connected()) if (Roles.plays( s, role )) able.add( s );
		String pref = prefs().exists() ? Json.text( Json.parse( Fs.stringFromFile( prefs().getPath())), role ) : "";
		if (able.contains( pref )) return pref;
		if (able.size() == 1) return able.get( 0 );
		if (able.isEmpty()) {
			List<String> could = Roles.known( role );
			throw new IllegalArgumentException( could.isEmpty() ? "nothing here does "+ role
					: "nothing connected does "+ role +", say connect "+ String.join( " or connect ", could ).replace( '_', ' ' ));
		}
		throw new IllegalArgumentException( Speak.join( able ).replace( '_', ' ' ) +" can do "+ role
				+", say use "+ able.get( 0 ).replace( '_', ' ' ) +" for "+ role );
	}
	/** "tasks add milk": find who does tasks, and what "add milk" is to them */
	private static String role( String role, String said ) throws IOException {
		String server = provider( role );
		session.server = server;
		Roles.Answer a = Roles.find( server, role +" "+ said, session );
		if (a == null) return "sorry, "+ server +" has no way to "+ said;
		Object t = null;
		for (Object each : tools( server )) if (Json.text( each, "name" ).equals( a.tool )) t = each;
		if (t == null) return "sorry, "+ server +" no longer has "+ Speak.spoken( a.tool, server );
		if (a.sure || Speak.readOnly( t, server )) return "ok, "+ execute( server, t, a.args );
		pending = new Object[]{ server, t, a.args };
		return "ok, "+ (a.say.isEmpty() ? Speak.call( t, a.args, server ) : a.say) +", shall i go ahead";
	}
	private static String connect( String server ) throws IOException {
		if (!offline() && settings( server ) == null)
			return "sorry, "+ server +" is new to me, say search integrations for "+ server;
		forget( server );
		try {
			return connected( server, generate( server ));
		} catch (Wire.Unauthorized u) {
			Auth.begin( server, Json.text( settings( server ), "url" ), u.challenge );
			awaiting = server;
			return "ok, your browser is open, sign in to "+ server +" then say done";
	}	}
	private static String done() throws IOException {
		if (awaiting == null) return "sorry, nothing is waiting";
		String server = awaiting, p = Auth.progress( server );
		for (int n = 0; n < 30 && p.equals( "waiting" ); n++) { // the redirect may be a moment behind
			try {Thread.sleep( 100 );} catch (InterruptedException e) {Thread.currentThread().interrupt();}
			p = Auth.progress( server );
		}
		if (p.equals( "waiting" )) return "sorry, "+ server +" is still waiting for you to sign in";
		awaiting = null;
		if (!p.equals( "ok" )) return p.isEmpty() ? "sorry, sign in failed" : p;
		forget( server );
		return connected( server, generate( server ));
	}
	private static String disconnect( String server ) {
		if (!contractFile( server ).exists()) return "sorry, "+ server +" is not connected";
		forget( server );
		Auth.forget( server );
		contractFile( server ).delete();
		repertoireFile( server ).delete();
		dir( server ).delete();
		Autoload.unloadConditionally( RPT + server );
		Concept.remove( RPT + server );
		return "ok, "+ server +" is disconnected";
	}
	private static String refresh( String server ) throws IOException {
		if (!contractFile( server ).exists()) return "sorry, "+ server +" is not connected";
		Map<String,String> before = new HashMap<>();
		for (Object t : tools( server )) before.put( Json.text( t, "name" ), Json.str( Json.at( t, "inputSchema" )));
		forget( server );
		List<String> changes = new ArrayList<>();
		for (Object t : generate( server )) {
			String name = Json.text( t, "name" ), was = before.remove( name );
			if (was == null) changes.add( "added "+ Speak.spoken( name, server ));
			else if (!was.equals( Json.str( Json.at( t, "inputSchema" )))) changes.add( "changed "+ Speak.spoken( name, server ));
		}
		for (String gone : before.keySet()) changes.add( "removed "+ Speak.spoken( gone, server ));
		return changes.isEmpty() ? "ok, "+ server +" has not changed"
		                         : "ok, "+ server +" has "+ Speak.join( changes );
	}
	private static String call( String server, String toolId, String said ) throws IOException {
		if (!contractFile( server ).exists()) return "sorry, "+ server +" is not connected";
		String note = "";
		if (mode.equals( "live" ) && checked.add( server )) { // once a run: has the server changed?
			String r = refresh( server );
			if (!r.endsWith( "has not changed" )) note = r.substring( 4 ) +", ";
		}
		Object t = tool( server, toolId );
		if (t == null) return "sorry, "+ note + server +" no longer has "+ Speak.spoken( toolId, server );
		session.server = server;
		Map<String,Object> args;
		try {
			args = Speak.args( t, said, session );
		} catch (IllegalArgumentException e) {
			return "sorry, "+ e.getMessage();
		}
		if (!Speak.readOnly( t, server )) { // anything that may act is read back first
			pending = new Object[]{ server, t, args };
			return "ok, "+ note + Speak.call( t, args, server ) +", shall i go ahead";
		}
		return "ok, "+ note + execute( server, t, args );
	}
	private static String execute( String server, Object t, Map<String,Object> args ) throws IOException {
		journal.add( server +" "+ Speak.call( t, args, server ));
		if (mode.equals( "dry" )) return "would call "+ server +" "+ Speak.call( t, args, server );
		Object res = rpc( server, "tools/call", Json.obj( "name", Json.text( t, "name" ), "arguments", args ));
		session.server = server;
		return Speak.result( res, session );
	}
	@SuppressWarnings("unchecked")
	private static String confirm() throws IOException {
		if (pending == null) return "sorry, there is nothing to go ahead with";
		Object[] p = pending;
		pending = null;
		return "ok, "+ execute( (String)p[ 0 ], p[ 1 ], (Map<String,Object>)p[ 2 ]);
	}
	private static String named( String server, String method, String member, String what ) throws IOException {
		List<String> names = new ArrayList<>();
		for (Object o : listAll( server, method, member )) names.add( Speak.say( Json.text( o, "name" )));
		return names.isEmpty() ? "sorry, "+ server +" has no "+ what : "ok, "+ Speak.join( names );
	}
	private static String read( String server, String said ) throws IOException {
		for (Object r : listAll( server, "resources/list", "resources" ))
			if (Speak.norm( Json.text( r, "name" )).equals( Speak.norm( said ))) {
				Object res = rpc( server, "resources/read", Json.obj( "uri", Json.text( r, "uri" )));
				String text = Json.text( res, "contents", 0, "text" );
				return text.isEmpty() ? "sorry, "+ said +" is not text"
				                      : "ok, "+ Speak.result( Json.obj( "content", Arrays.asList( (Object)Json.obj( "type", "text", "text", text ))), session );
			}
		return "sorry, "+ server +" has no resource called "+ said;
	}
	private static String prompt( String server, String said ) throws IOException {
		for (Object p : listAll( server, "prompts/list", "prompts" ))
			if (Speak.norm( Json.text( p, "name" )).equals( Speak.norm( said ))) {
				Object res = rpc( server, "prompts/get", Json.obj( "name", Json.text( p, "name" )));
				StringBuilder sb = new StringBuilder();
				for (Object m : Json.list( Json.at( res, "messages" ))) sb.append( Json.text( m, "content", "text" )).append( " " );
				return "ok, "+ Speak.result( Json.obj( "content", Arrays.asList( (Object)Json.obj( "type", "text", "text", sb.toString()))), session );
			}
		return "sorry, "+ server +" has no prompt called "+ said;
	}
	/** look servers up in the public MCP registry; what is found can then be connected by name */
	private static String search( String words ) throws IOException {
		List<Object> found = new ArrayList<>();
		if (mode.equals( "replay" ))
			found = Json.list( Json.at( new Wire.Replay( "registry", variant ).rpc( "search", Json.obj( "query", words )), "servers" ));
		else {
			String cursor = "";
			for (int page = 0; page < 5; page++) { // ponytail: 500 entries is plenty to read out
				HttpURLConnection c = (HttpURLConnection)new URL( env( "ENGUAGE_MCP_REGISTRY",
						"https://registry.modelcontextprotocol.io/v0/servers" ) +"?version=latest&limit=100&search="+ URLEncoder.encode( words, "UTF-8" )
						+ (cursor.isEmpty() ? "" : "&cursor="+ URLEncoder.encode( cursor, "UTF-8" ))).openConnection();
				c.setConnectTimeout( 15000 ); c.setReadTimeout( 15000 );
				if (c.getResponseCode() != 200) throw new IOException( "the registry is not answering" );
				Object reply = Json.parse( Wire.slurp( c.getInputStream()));
				found.addAll( Json.list( Json.at( reply, "servers" )));
				cursor = Json.text( reply, "metadata", "nextCursor" );
				if (cursor.isEmpty()) break;
			}
			if (mode.equals( "record" )) Wire.record( "registry", "search", Json.obj( "query", words ), Json.obj( "servers", found ));
		}
		List<String> names = new ArrayList<>();
		int local = 0;
		for (Object e : found) {
			Object s = Json.at( e, "server" ) == null ? e : Json.at( e, "server" );
			String url = Json.text( s, "remotes", 0, "url" ), full = Json.text( s, "name" );
			if (full.isEmpty()) continue;
			if (url.isEmpty()) {local++; continue;} // it has no address: it only runs on one's own machine
			// a name to say: its title, else publisher and repository - never the repository alone,
			// as "wikipedia" from ai.trendsmcp/wikipedia would pass for Wikipedia itself
			String owner = full.contains( "/" ) ? full.substring( 0, full.indexOf( '/' )) : "";
			owner = Speak.spoken( owner.substring( owner.lastIndexOf( '.' ) + 1 ), null );
			String repo  = Speak.spoken( full.substring( full.indexOf( '/' ) + 1 ), null );
			String title = Speak.spoken( Json.text( s, "title" ).split( "[:(|]" )[ 0 ], null );
			String name  = title.isEmpty() || title.split( " " ).length > 5 ? (owner +" "+ repo).trim() : title;
			if (names.contains( name ) || KNOWN.contains( "\""+ id( name ) +"\"" )) name = (owner +" "+ name).trim();
			if (names.contains( name )) continue; // an older version of one already listed
			boolean key = false;
			for (Object h : Json.list( Json.at( s, "remotes", 0, "headers" ))) key |= Boolean.TRUE.equals( Json.at( h, "isRequired" ));
			remember( id( name ), Json.obj( "url", url, "registry", full, "description", Json.text( s, "description" ), "needs_key", key ));
			names.add( name );
		}
		String also = local == 0 ? "" : ", "+ local +" more only "+ (local == 1 ? "runs" : "run") +" on your own computer";
		if (names.isEmpty()) return "sorry, i found no integrations for "+ words + also;
		String list = Speak.join( names );
		session.more = "";
		if (names.size() > Speak.LIST_CAP) {
			session.more = Speak.join( names.subList( Speak.LIST_CAP, names.size()));
			list = String.join( ", ", names.subList( 0, Speak.LIST_CAP )) +", and "+ (names.size() - Speak.LIST_CAP) +" more";
		}
		return "ok, "+ names.size() +" integrations, "+ list + also;
	}
	/** "faceabot wikipedia" => faceabot_wikipedia: one word for files, concepts and signs */
	static String id( String name ) {
		return name.trim().toLowerCase().replaceAll( "[^a-z0-9]+", "_" ).replaceAll( "^_|_$", "" );
	}
	private static boolean known( String server ) {
		return contractFile( server ).exists() || directory().get( server ) != null
				|| (offline() && Wire.fixture( server + variant ).exists());
	}
	/** the server named at the start of these words: the longest known one, else the first word */
	private static int serverWords( List<String> w, int from ) {
		for (int n = w.size(); n > from; n--)
			if (known( id( String.join( " ", w.subList( from, n ))))) return n - from;
		return Math.min( 1, w.size() - from );
	}

	// ---------------------------------------------------------------- perform
	/** ["call","gmail","send_message","args=\"to ruth and body hi\""] => plain words */
	private static List<String> words( Strings a ) {
		List<String> w = new ArrayList<>();
		for (String t : a) {
			java.util.regex.Matcher m = java.util.regex.Pattern.compile( "^\\w+=([\"'])(.*)\\1$", java.util.regex.Pattern.DOTALL ).matcher( t );
			String v = m.matches() ? m.group( 2 ) : t;
			if (v.length() > 1 && v.startsWith( "\"" ) && v.endsWith( "\"" )) v = v.substring( 1, v.length() - 1 ); // said in quotes
			for (String word : v.trim().split( "\\s+" )) if (!word.isEmpty()) w.add( word );
		}
		return w;
	}
	private static String rest( List<String> w, int from ) {
		return from >= w.size() ? "" : String.join( " ", w.subList( from, w.size()));
	}
	public static Strings perform( Strings a ) {
		List<String> w = words( a );
		String cmd    = w.isEmpty()   ? "" : w.get( 0 );
		boolean whole = Arrays.asList( "connect", "disconnect", "refresh", "tools", "resources", "prompts" ).contains( cmd );
		int n = whole ? w.size() - 1 : serverWords( w, 1 ); // how many words name the server
		String server = n < 1 || n > w.size() - 1 ? "" : id( String.join( " ", w.subList( 1, 1 + n )));
		int next = 1 + Math.max( n, 0 );                    // where the rest begins
		String reply;
		try {
			switch (cmd) {
				case "mode":
					mode = w.size() > 1 ? w.get( 1 ) : "live"; variant = w.size() > 2 ? "-"+ w.get( 2 ) : "";
					for (String s : new ArrayList<>( wires.keySet())) forget( s );
					contracts.clear(); journal.clear(); checked.clear(); session.items.clear(); session.fields.clear();
					pending = null; awaiting = null;
					reply = "ok";
					break;
				case "search":     reply = search( rest( w, 1 )); break;
				case "connect":    reply = connect( server ); break;
				case "done":       reply = done(); break;
				case "disconnect": reply = disconnect( server ); break;
				case "refresh":    reply = refresh( server ); break;
				case "servers":
					reply = connected().isEmpty() ? "sorry, nothing is connected" : "ok, "+ Speak.join( connected()).replace( '_', ' ' );
					break;
				case "tools": {
					List<String> names = new ArrayList<>();
					for (Object t : tools( server )) names.add( Speak.spoken( Json.text( t, "name" ), server ));
					reply = names.isEmpty() ? "sorry, "+ server +" is not connected"
							: "ok, "+ server +" can "+ Speak.join( names );
					break;
				}
				case "describe": {
					Object t = tool( server, rest( w, next )), entry = directory().get( id( rest( w, 1 )));
					if (t != null) reply = "ok, "+ Speak.describe( t, server );
					else if (entry != null && !Json.text( entry, "description" ).isEmpty()) // an integration, not a tool
						reply = "ok, "+ Speak.say( Json.text( entry, "description" ))
								+ (Boolean.TRUE.equals( Json.at( entry, "needs_key" )) ? ", it needs a key" : "");
					else if (!tools( server ).isEmpty()) { // not one of its tools: say what they are
						List<String> names = new ArrayList<>();
						for (Object each : tools( server )) names.add( Speak.spoken( Json.text( each, "name" ), server ));
						reply = "sorry, "+ server +" has no "+ rest( w, next ) +", it can "+ Speak.join( names );
					} else reply = "sorry, "+ server +" is not connected";
					break;
				}
				case "call":      reply = call( server, w.size() > next ? w.get( next ) : "", rest( w, next + 1 )); break;
				case "confirm":   reply = confirm(); break;
				case "cancel":
					reply = pending == null ? "sorry, there is nothing to cancel" : "ok, cancelled";
					pending = null;
					break;
				case "more":
					reply = session.more.isEmpty() ? "sorry, there is no more" : "ok, "+ session.more;
					session.more = "";
					break;
				case "journal":
					if (w.contains( "count" )) reply = "ok, "+ journal.size();
					else reply = journal.isEmpty() ? "sorry, nothing has been called" : "ok, "+ journal.get( journal.size() - 1 );
					break;
				case "resources": reply = named( server, "resources/list", "resources", "resources" ); break;
				case "prompts":   reply = named( server, "prompts/list",   "prompts",   "prompts"   ); break;
				case "read":      reply = read(   server, rest( w, next )); break;
				case "prompt":    reply = prompt( server, rest( w, next )); break;
				case "do":     reply = role( w.size() > 1 ? w.get( 1 ) : "", rest( w, 2 )); server = session.server; break;
				case "prefer": { // prefer ROLE SERVER...
					String role = w.size() > 1 ? w.get( 1 ) : "";
					server = id( rest( w, 2 ));
					if (!Roles.plays( server, role )) {reply = "sorry, "+ server +" has no shortcuts for "+ role; break;}
					Map<String,Object> p = prefs().exists() ? Json.map( Json.parse( Fs.stringFromFile( prefs().getPath()))) : Json.obj();
					p.put( role, server );
					root().mkdirs();
					Fs.stringToFile( prefs().getPath(), Json.str( p ));
					reply = "ok, "+ server +" it is for "+ role;
					break;
				}
				case "lint": {
					server = id( rest( w, 1 ));
					List<String> bad = Roles.misfits( server, tools( server ));
					if (tools( server ).isEmpty()) reply = "sorry, "+ server +" is not connected";
					else if (Roles.count( server ) == 0) reply = "sorry, "+ server +" has no shortcuts";
					else reply = bad.isEmpty() ? "ok, "+ count( Roles.count( server ), "shortcut" ) +", all usable"
							: "sorry, "+ bad.size() +" of "+ count( Roles.count( server ), "shortcut" ) +" are no use with "+ server +", "+ Speak.join( bad );
					break;
				}
				case "hint": // "use SERVER ..." matched nothing more specific
					reply = contractFile( server ).exists()
							? "sorry, "+ server +" has no such tool, say what can you do with "+ server
							: "sorry, "+ server +" is not connected";
					break;
				default:          reply = "sorry, "+ cmd +" is an unknown mcp command";
			}
		} catch (Wire.Unauthorized u) {
			reply = "sorry, "+ server +" needs you to sign in again, say connect "+ server;
		} catch (IOException|IllegalArgumentException e) {
			reply = "sorry, "+ Speak.say( e.getMessage() == null ? "that did not work" : e.getMessage());
		}
		// a server is one word to the machinery and several to the listener
		return new Strings( server.contains( "_" ) ? reply.replace( server, server.replace( '_', ' ' )) : reply );
	}
}
