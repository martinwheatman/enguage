package org.enguage.util.mcp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Minimal JSON: Map, List, String, Long, Double, Boolean and null.
 *  No dependencies, so it runs wherever the engine runs.
 */
public class Json {
	private final String s;
	private int i = 0;
	private Json( String s ) {this.s = s;}

	public static Object parse( String text ) {
		Json j = new Json( text );
		Object o = j.value();
		j.ws();
		if (j.i < j.s.length()) throw j.err( "trailing text" );
		return o;
	}
	private IllegalArgumentException err( String msg ) {
		return new IllegalArgumentException( "json: "+ msg +" at "+ i );
	}
	private void ws() {
		while (i < s.length() && Character.isWhitespace( s.charAt( i ))) i++;
	}
	private Object value() {
		ws();
		if (i >= s.length()) throw err( "unexpected end" );
		char c = s.charAt( i );
		if (c == '{') return object();
		if (c == '[') return array();
		if (c == '"') return string();
		if (s.startsWith( "true",  i )) {i += 4; return Boolean.TRUE;}
		if (s.startsWith( "false", i )) {i += 5; return Boolean.FALSE;}
		if (s.startsWith( "null",  i )) {i += 4; return null;}
		return number();
	}
	private Map<String,Object> object() {
		Map<String,Object> m = new LinkedHashMap<>();
		i++; ws();
		if (s.charAt( i ) == '}') {i++; return m;}
		while (true) {
			ws();
			String k = string();
			ws();
			if (s.charAt( i++ ) != ':') throw err( "expected ':'" );
			m.put( k, value());
			ws();
			char c = s.charAt( i++ );
			if (c == '}') return m;
			if (c != ',') throw err( "expected ',' or '}'" );
	}	}
	private List<Object> array() {
		List<Object> l = new ArrayList<>();
		i++; ws();
		if (s.charAt( i ) == ']') {i++; return l;}
		while (true) {
			l.add( value());
			ws();
			char c = s.charAt( i++ );
			if (c == ']') return l;
			if (c != ',') throw err( "expected ',' or ']'" );
	}	}
	private String string() {
		if (s.charAt( i ) != '"') throw err( "expected string" );
		StringBuilder sb = new StringBuilder();
		i++;
		while (true) {
			char c = s.charAt( i++ );
			if (c == '"') return sb.toString();
			if (c != '\\') {sb.append( c ); continue;}
			c = s.charAt( i++ );
			switch (c) {
				case 'n': sb.append( '\n' ); break;
				case 't': sb.append( '\t' ); break;
				case 'r': sb.append( '\r' ); break;
				case 'b': sb.append( '\b' ); break;
				case 'f': sb.append( '\f' ); break;
				case 'u': sb.append( (char)Integer.parseInt( s.substring( i, i+4 ), 16 )); i += 4; break;
				default : sb.append( c ); // \" \\ \/
	}	}	}
	private Object number() {
		int start = i;
		while (i < s.length() && "+-0123456789.eE".indexOf( s.charAt( i )) >= 0) i++;
		String n = s.substring( start, i );
		if (n.isEmpty()) throw err( "unexpected character" );
		try {
			if (n.matches( "-?\\d+" )) return Long.valueOf( n );
			return Double.valueOf( n );
		} catch (NumberFormatException e) {throw err( "bad number" );}
	}

	/** Serialise. Keys are sorted so that equal values give equal text. */
	public static String str( Object o ) {
		StringBuilder sb = new StringBuilder();
		write( sb, o );
		return sb.toString();
	}
	private static void write( StringBuilder sb, Object o ) {
		if (o == null) sb.append( "null" );
		else if (o instanceof Map) {
			sb.append( '{' );
			boolean first = true;
			for (Map.Entry<?,?> e : new TreeMap<Object,Object>( (Map<?,?>)o ).entrySet()) {
				if (!first) sb.append( ',' );
				first = false;
				write( sb, e.getKey().toString());
				sb.append( ':' );
				write( sb, e.getValue());
			}
			sb.append( '}' );
		} else if (o instanceof List) {
			sb.append( '[' );
			boolean first = true;
			for (Object v : (List<?>)o) {
				if (!first) sb.append( ',' );
				first = false;
				write( sb, v );
			}
			sb.append( ']' );
		} else if (o instanceof String) {
			sb.append( '"' );
			for (char c : ((String)o).toCharArray())
				switch (c) {
					case '"' : sb.append( "\\\"" ); break;
					case '\\': sb.append( "\\\\" ); break;
					case '\n': sb.append( "\\n"  ); break;
					case '\r': sb.append( "\\r"  ); break;
					case '\t': sb.append( "\\t"  ); break;
					default  :
						if (c < 0x20) sb.append( String.format( "\\u%04x", (int)c ));
						else sb.append( c );
				}
			sb.append( '"' );
		} else sb.append( o );
	}

	// -- null-safe navigation helpers
	@SuppressWarnings("unchecked")
	public static Map<String,Object> map( Object o ) {
		return o instanceof Map ? (Map<String,Object>)o : new LinkedHashMap<String,Object>();
	}
	@SuppressWarnings("unchecked")
	public static List<Object> list( Object o ) {
		return o instanceof List ? (List<Object>)o : new ArrayList<Object>();
	}
	/** at( o, "result", "tools", 0, "name" ) */
	public static Object at( Object o, Object... path ) {
		for (Object p : path) {
			if (p instanceof Integer) {
				List<Object> l = list( o );
				int n = (Integer)p;
				o = n < l.size() ? l.get( n ) : null;
			} else
				o = map( o ).get( p );
			if (o == null) return null;
		}
		return o;
	}
	public static String text( Object o, Object... path ) {
		Object v = at( o, path );
		return v == null ? "" : v.toString();
	}
	public static Map<String,Object> obj( Object... kv ) {
		Map<String,Object> m = new LinkedHashMap<>();
		for (int n = 0; n + 1 < kv.length; n += 2) m.put( kv[ n ].toString(), kv[ n+1 ]);
		return m;
	}

	public static void main( String[] args ) {
		String in = "{\"b\":[1,2.5,true,null,\"x\\n\\u0041\"],\"a\":{\"k\":\"v\"}}";
		Object o = parse( in );
		String out = str( o );
		if (!out.equals( "{\"a\":{\"k\":\"v\"},\"b\":[1,2.5,true,null,\"x\\nA\"]}" ))
			throw new AssertionError( out );
		if (!"v".equals( at( o, "a", "k" ))) throw new AssertionError( "at" );
		if (!Long.valueOf( 1 ).equals( at( o, "b", 0 ))) throw new AssertionError( "at index" );
		if (!str( parse( out )).equals( out )) throw new AssertionError( "round trip" );
		System.out.println( "Json: ok" );
	}
}
