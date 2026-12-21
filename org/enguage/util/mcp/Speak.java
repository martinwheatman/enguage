package org.enguage.util.mcp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The speakable side of an MCP contract: spoken names, spoken arguments in,
 *  speakable results out, and the repertoire generated from a tool list.
 */
public class Speak {
	private Speak() {}

	public static final int LIST_CAP = 5;  // items read out before "and N more"
	public static final int TEXT_CAP = 40; // words read out before "say more"

	// ------------------------------------------------------------------ names
	/** send_message, sendMessage, notion-search (server notion) => "send message", "search" */
	public static String spoken( String name, String server ) {
		String s = name.replaceAll( "([a-z0-9])([A-Z])", "$1 $2" )
		               .replaceAll( "[^A-Za-z0-9]+", " " )
		               .trim().toLowerCase();
		if (server != null) { // faceabot_wikipedia is said "faceabot wikipedia"
			String said = server.replace( '_', ' ' );
			if (s.startsWith( said +" " )) s = s.substring( said.length() + 1 );
		}
		return s;
	}
	/** for comparing identifiers however they were tokenised */
	public static String norm( String s ) {
		return s.toLowerCase().replaceAll( "[^a-z0-9]", "" );
	}
	/** an identifier that survives being written in a repertoire */
	public static String ident( String name ) {
		return name.replaceAll( "[^A-Za-z0-9]+", "_" ); // one underscore: the engine breaks a word at two
	}
	/** text that can be read aloud and passed back through the engine */
	public static String say( String text ) {
		return text.replaceAll( "https?://\\S+", "a link" )
		           .replace( "@", " at " )
		           .replaceAll( "[_*#`|<>{}\\[\\]\"\\\\:;()]", " " )
		           .replaceAll( "[.!?]+(\\s|$)", ", " )
		           .replaceAll( "\\s+", " " )
		           .replaceAll( "( ,)+", "," )
		           .replaceAll( "^[, ]+|[, ]+$", "" );
	}
	public static String firstSentence( String text ) {
		String t = text.trim().split( "(?<=[.!?])\\s|\n" )[ 0 ];
		return say( t );
	}
	public static String join( List<String> l ) {
		StringBuilder sb = new StringBuilder();
		for (int n = 0; n < l.size(); n++)
			sb.append( n == 0 ? "" : n + 1 < l.size() ? ", " : l.size() == 2 ? " and " : ", and " ).append( l.get( n ));
		return sb.toString();
	}

	// -------------------------------------------------------------- arguments
	private static boolean idLike( String prop ) {
		String p = prop.toLowerCase();
		return p.equals( "id" ) || p.endsWith( "id" ) || p.endsWith( "uri" ) || p.endsWith( "url" );
	}
	private static boolean addressLike( String prop, Object schema ) {
		String p = prop.toLowerCase();
		return "email".equals( Json.text( schema, "format" )) ||
		       Arrays.asList( "to", "cc", "bcc", "email", "recipient", "recipients" ).contains( p );
	}
	private static Object convert( String prop, Object schema, String value, Mcp.Session s ) {
		String type = Json.text( schema, "type" );
		List<Object> options = Json.list( Json.at( schema, "enum" ));
		if (!options.isEmpty()) {
			for (Object o : options)
				if (norm( o.toString()).equals( norm( value ))) return o;
			List<String> names = new ArrayList<>();
			for (Object o : options) names.add( spoken( o.toString(), null ));
			throw new IllegalArgumentException( spoken( prop, null ) +" must be one of "+ join( names ));
		}
		if (type.equals( "boolean" )) {
			if (value.isEmpty() || value.matches( "yes|true|on" )) return Boolean.TRUE;
			if (value.matches( "no|false|off" )) return Boolean.FALSE;
			throw new IllegalArgumentException( spoken( prop, null ) +" must be yes or no" );
		}
		if (value.isEmpty())
			throw new IllegalArgumentException( "what is the "+ spoken( prop, null ));
		if (type.equals( "integer" ) || type.equals( "number" ))
			try {
				return type.equals( "integer" ) ? (Object)Long.valueOf( value.replace( " ", "" ))
				                                : (Object)Double.valueOf( value.replace( " ", "" ));
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException( spoken( prop, null ) +" must be a number" );
			}
		if (type.equals( "array" )) {
			List<Object> l = new ArrayList<>();
			for (String item : value.split( "\\s*,\\s*and\\s+|\\s+and\\s+|\\s*,\\s*" ))
				if (!item.trim().isEmpty())
					l.add( convert( prop, Json.map( Json.at( schema, "items" )), item.trim(), s ));
			return l;
		}
		if (type.equals( "object" ))
			try {return Json.parse( value );}
			catch (IllegalArgumentException e) {
				throw new IllegalArgumentException( spoken( prop, null ) +" cannot be spoken" );
			}
		if (idLike( prop )) return s.resolve( value, prop );
		if (addressLike( prop, schema ) && !value.contains( "@" )) return s.address( value );
		return value;
	}
	/** "to ruth and body see you at six" => {to:[ruth's address], body:"see you at six"}.
	 *  Parameter names are the delimiters, at the start or after "and", "with" or a comma.
	 *  ("with" is the safer one to say: the engine may split an utterance at "and".)
	 */
	public static Map<String,Object> args( Object tool, String said, Mcp.Session s ) {
		Map<String,Object> props = Json.map( Json.at( tool, "inputSchema", "properties" ));
		List<Object> required = Json.list( Json.at( tool, "inputSchema", "required" ));
		String toolName = spoken( Json.text( tool, "name" ), s.server );
		Map<String,String> raw = new LinkedHashMap<>();
		String[] words = said.trim().isEmpty() ? new String[ 0 ] : said.trim().split( "\\s+" );
		String current = null;
		StringBuilder value = new StringBuilder();
		for (int i = 0; i < words.length; i++) {
			String found = null; int len = 0;
			if (i == 0 || words[ i-1 ].toLowerCase().matches( "and|with|," ))
				for (String p : props.keySet()) {
					String[] pw = spoken( p, null ).split( " " );
					if (pw.length > len && i + pw.length <= words.length && !raw.containsKey( p )) {
						boolean same = true;
						for (int k = 0; k < pw.length; k++) same &= pw[ k ].equalsIgnoreCase( words[ i+k ]);
						if (same) {found = p; len = pw.length;}
				}	}
			if (found != null) {
				if (current != null) raw.put( current, tidy( value.toString()));
				current = found;
				value.setLength( 0 );
				i += len - 1;
			} else {
				if (current == null) { // no name given: fine if there is only one thing it could be
					if (required.size() == 1) current = required.get( 0 ).toString();
					else if (props.size() == 1) current = props.keySet().iterator().next();
					else throw new IllegalArgumentException( toolName +" takes "+ names( props.keySet()));
				}
				value.append( value.length() > 0 ? " " : "" ).append( words[ i ]);
		}	}
		if (current != null) raw.put( current, tidy( value.toString()));

		List<String> missing = new ArrayList<>();
		for (Object r : required) if (!raw.containsKey( r.toString())) missing.add( spoken( r.toString(), null ));
		if (!missing.isEmpty())
			throw new IllegalArgumentException( toolName +" needs "+ join( missing ));

		Map<String,Object> out = new LinkedHashMap<>();
		for (Map.Entry<String,String> e : raw.entrySet())
			out.put( e.getKey(), convert( e.getKey(), props.get( e.getKey()), e.getValue(), s ));
		return out;
	}
	/** a value as collected: drop the joining words after it, and quotes put round it alone */
	private static String tidy( String v ) {
		v = v.replaceAll( "([\\s,]+|\\b(and|with)\\b)+$", "" ).trim();
		if (v.length() > 1 && v.startsWith( "\"" ) && v.endsWith( "\"" )) v = v.substring( 1, v.length() - 1 );
		return v;
	}
	private static String names( Iterable<String> props ) {
		List<String> l = new ArrayList<>();
		for (String p : props) l.add( spoken( p, null ));
		return join( l );
	}
	/** "send message with to ruth at example dot com and body see you at six" */
	public static String call( Object tool, Map<String,Object> args, String server ) {
		StringBuilder sb = new StringBuilder( spoken( Json.text( tool, "name" ), server ));
		boolean first = true;
		for (Map.Entry<String,Object> e : args.entrySet()) {
			sb.append( first ? " with " : " and " ).append( spoken( e.getKey(), null )).append( " " ).append( flat( e.getValue()));
			first = false;
		}
		return sb.toString();
	}
	/** a value to say: lists joined, and the fields of anything nested named */
	private static String flat( Object v ) {
		List<String> vs = new ArrayList<>();
		if (v instanceof List) for (Object o : (List<?>)v) vs.add( flat( o ));
		else if (v instanceof Map) for (Map.Entry<?,?> e : ((Map<?,?>)v).entrySet()) vs.add( spoken( e.getKey().toString(), null ) +" "+ flat( e.getValue()));
		else return say( String.valueOf( v ));
		return join( vs );
	}
	public static String describe( Object tool, String server ) {
		List<Object> required = Json.list( Json.at( tool, "inputSchema", "required" ));
		List<String> needs = new ArrayList<>(), takes = new ArrayList<>();
		for (String p : Json.map( Json.at( tool, "inputSchema", "properties" )).keySet())
			(required.contains( p ) ? needs : takes).add( spoken( p, null ));
		String d = firstSentence( Json.text( tool, "description" ));
		return spoken( Json.text( tool, "name" ), server )
				+ (d.isEmpty()     ? "" : ", "+ d)
				+ (needs.isEmpty() ? "" : ", it needs "+ join( needs ))
				+ (takes.isEmpty() ? "" : ", it can take "+ join( takes ));
	}
	/** Does the contract say this tool only reads? */
	public static boolean readOnly( Object tool, String server ) {
		Object hint = Json.at( tool, "annotations", "readOnlyHint" );
		if (hint instanceof Boolean) return (Boolean)hint;
		// ponytail: no hint given, so guess from the name; an override list is the upgrade path
		return spoken( Json.text( tool, "name" ), server )
				.matches( "(get|list|search|read|fetch|find|query|ask|describe|view|show|count|echo)( .*)?" );
	}

	// ---------------------------------------------------------------- results
	private static final List<String> LABELS = Arrays.asList(
			"title", "name", "subject", "summary", "content", "label", "displayName", "text", "snippet", "description" );

	private static String label( Object item ) {
		if (!(item instanceof Map)) return say( String.valueOf( item ));
		for (String k : LABELS)
			if (!Json.text( item, k ).isEmpty()) return say( Json.text( item, k ));
		for (Map.Entry<String,Object> e : Json.map( item ).entrySet())
			if (e.getValue() instanceof String && !idLike( e.getKey())) return say( e.getValue().toString());
		return "an item";
	}
	private static String id( Object item ) {
		if (!Json.text( item, "id" ).isEmpty()) return Json.text( item, "id" );
		for (Map.Entry<String,Object> e : Json.map( item ).entrySet())
			if (idLike( e.getKey()) && e.getValue() != null) return e.getValue().toString();
		return "";
	}
	private static String list( String noun, List<Object> items, Mcp.Session s ) {
		s.items.clear();
		s.fields.clear();
		List<String> labels = new ArrayList<>();
		for (Object i : items) {
			s.items.add( new String[]{ id( i ), label( i )});
			labels.add( label( i ));
		}
		s.focus = items.size() == 1 ? 0 : -1;
		if (labels.isEmpty()) return "no "+ noun;
		String count = labels.size() +" "+ (labels.size() == 1 ? noun.replaceAll( "s$", "" ) : noun) +", ";
		if (labels.size() <= LIST_CAP) return count + join( labels );
		int rest = labels.size() - LIST_CAP;
		s.more = join( labels.subList( LIST_CAP, labels.size()));
		return count + String.join( ", ", labels.subList( 0, LIST_CAP )) +", and "+ rest +" more";
	}
	private static String text( String t, Mcp.Session s ) {
		String[] w = say( t ).split( " " );
		if (w.length <= TEXT_CAP) return String.join( " ", w );
		s.more = String.join( " ", Arrays.copyOfRange( w, TEXT_CAP, w.length ));
		return String.join( " ", Arrays.copyOfRange( w, 0, TEXT_CAP )) +", say more to hear the rest";
	}
	/** Turn a tools/call result into something to say; remembers items so "it" can be resolved. */
	public static String result( Object res, Mcp.Session s ) throws java.io.IOException {
		s.more = "";
		StringBuilder sb = new StringBuilder();
		for (Object c : Json.list( Json.at( res, "content" )))
			if ("text".equals( Json.text( c, "type" ))) sb.append( sb.length() > 0 ? "\n" : "" ).append( Json.text( c, "text" ));
		String t = sb.toString().trim();
		if (Boolean.TRUE.equals( Json.at( res, "isError" )))
			throw new java.io.IOException( t.isEmpty() ? "it failed" : firstSentence( t ));
		Object data = Json.at( res, "structuredContent" );
		if (data == null && (t.startsWith( "{" ) || t.startsWith( "[" )))
			try {data = Json.parse( t );} catch (IllegalArgumentException notJson) {/* plain text */}
		if (data instanceof List) return list( "results", Json.list( data ), s );
		if (data instanceof Map) {
			Map<String,Object> m = Json.map( data );
			for (Map.Entry<String,Object> e : m.entrySet())
				if (e.getValue() instanceof List) return list( spoken( e.getKey(), null ), Json.list( e.getValue()), s );
			// a single thing: it becomes "it", and its plain fields are read out
			s.items.clear();
			s.items.add( new String[]{ id( m ), label( m )});
			s.focus = 0;
			s.fields.clear();
			for (Map.Entry<String,Object> e : m.entrySet())
				if (e.getValue() instanceof String || e.getValue() instanceof Number) s.fields.put( norm( e.getKey()), e.getValue().toString());
			List<String> fields = new ArrayList<>();
			for (Map.Entry<String,Object> e : m.entrySet())
				if (!idLike( e.getKey()) && e.getValue() != null && !(e.getValue() instanceof Map) && fields.size() < 4)
					fields.add( spoken( e.getKey(), null ) +" "+ say( e.getValue().toString()));
			return fields.isEmpty() ? "done" : text( String.join( ", ", fields ), s );
		}
		return t.isEmpty() ? "done" : text( t, s );
	}

	// ------------------------------------------------------------- repertoire
	/** The generated repertoire: three signs per tool, arguments parsed by Mcp, not by patterns. */
	public static String repertoire( String server, List<Object> tools, String hash, String pack ) {
		StringBuilder sb = new StringBuilder(
				"# generated from the "+ server +" contract "+ hash +" - do not edit\n\n" );
		for (Object t : tools) {
			String name = spoken( Json.text( t, "name" ), server ), id = ident( Json.text( t, "name" ));
			for (String var : new String[]{ " with QUOTED-ARGS", " with PHRASE-ARGS", "" })
				sb.append( "On \"use "+ server.replace( '_', ' ' ) +" "+ name + var +"\":\n" )
				  .append( "\tperform \"mcp call "+ server +" "+ id + (var.isEmpty() ? "" : " ARGS") +"\";\n" )
				  .append( "\tif not, reply \"sorry, ...\";\n" )
				  .append( "\treply \"ok, ...\".\n\n" );
		}
		return sb.append( pack ).toString();
	}
}
