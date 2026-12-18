package org.enguage.util.mcp;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.enguage.util.sys.Fs;

/** A Wire carries one JSON-RPC request to an MCP server and returns its result.
 *  Http is the normal case; Stdio starts a local server; Replay answers from a
 *  fixture file so tests need no network and cause no side effects.
 */
public abstract class Wire {

	public  static final String PROTOCOL = "2025-06-18";

	/** thrown when the server wants (new) credentials */
	public static class Unauthorized extends IOException {
		static final long serialVersionUID = 1L;
		public final String challenge; // WWW-Authenticate header, may be ""
		public Unauthorized( String c ) {super( "unauthorized" ); challenge = c == null ? "" : c;}
	}

	protected int nextId = 1;

	/** @return the "result" member; throws IOException carrying the server's message on error */
	public abstract Object rpc( String method, Object params ) throws IOException;
	public void close() {}

	protected void handshake() throws IOException {
		rpc( "initialize", Json.obj(
				"protocolVersion", PROTOCOL,
				"capabilities",    Json.obj(),
				"clientInfo",      Json.obj( "name", "enguage", "version", "1" )));
		rpc( "notifications/initialized", null );
	}
	protected String request( String method, Object params, boolean notification ) {
		Map<String,Object> m = Json.obj( "jsonrpc", "2.0", "method", method );
		if (!notification) m.put( "id", Long.valueOf( nextId++ ));
		if (params != null) m.put( "params", params );
		return Json.str( m );
	}
	protected static Object result( Object reply ) throws IOException {
		Object err = Json.at( reply, "error" );
		if (err != null) throw new IOException( Json.text( err, "message" ));
		return Json.at( reply, "result" );
	}
	protected static String slurp( InputStream is ) throws IOException {
		if (is == null) return "";
		StringBuilder sb = new StringBuilder();
		try (BufferedReader r = new BufferedReader( new InputStreamReader( is, StandardCharsets.UTF_8 ))) {
			char[] buf = new char[ 4096 ];
			for (int n; (n = r.read( buf )) > 0; ) sb.append( buf, 0, n );
		}
		return sb.toString();
	}

	// ========================================================================
	/** Streamable HTTP: one POST per request; the answer is JSON or an event stream. */
	public static class Http extends Wire {
		private final String url;
		private final String server;
		private String session  = null;
		private String protocol = null;
		private boolean ready   = false;

		public Http( String server, String url ) {this.server = server; this.url = url;}

		@Override
		public Object rpc( String method, Object params ) throws IOException {
			boolean init = method.equals( "initialize" ) || method.startsWith( "notifications/" );
			if (!ready && !init) {handshake(); ready = true;}
			try {
				return post( method, params );
			} catch (Unauthorized u) {
				if (!Auth.refresh( server )) throw u;
				return post( method, params );
		}	}
		private Object post( String method, Object params ) throws IOException {
			boolean note = method.startsWith( "notifications/" );
			long id = nextId;
			HttpURLConnection c = (HttpURLConnection)new URL( url ).openConnection();
			c.setRequestMethod( "POST" );
			c.setConnectTimeout( 15000 );
			c.setReadTimeout(    60000 );
			c.setDoOutput( true );
			c.setRequestProperty( "Content-Type", "application/json" );
			c.setRequestProperty( "Accept", "application/json, text/event-stream" );
			String token = Auth.token( server );
			if (!token.isEmpty()) c.setRequestProperty( "Authorization", "Bearer "+ token );
			if (session  != null) c.setRequestProperty( "Mcp-Session-Id", session );
			if (protocol != null) c.setRequestProperty( "MCP-Protocol-Version", protocol );
			for (Map.Entry<String,Object> h : Json.map( Json.at( Mcp.settings( server ), "headers" )).entrySet())
				c.setRequestProperty( h.getKey(), String.valueOf( h.getValue())); // e.g. a key the provider issued
			try (OutputStream os = c.getOutputStream()) {
				os.write( request( method, params, note ).getBytes( StandardCharsets.UTF_8 ));
			}
			int code = c.getResponseCode();
			if (code == 401) throw new Unauthorized( c.getHeaderField( "WWW-Authenticate" ));
			if (code >= 400) throw new IOException( "http "+ code +" "+ firstLine( slurp( c.getErrorStream())));
			if (c.getHeaderField( "Mcp-Session-Id" ) != null) session = c.getHeaderField( "Mcp-Session-Id" );
			String type = c.getContentType() == null ? "" : c.getContentType();
			String body = slurp( c.getInputStream());
			if (note || code == 202) return null;
			Object reply = type.startsWith( "text/event-stream" ) ? fromEvents( body, id ) : Json.parse( body );
			Object res = result( reply );
			if (method.equals( "initialize" )) protocol = Json.text( res, "protocolVersion" );
			return res;
		}
		/** pick the response to our request out of a server-sent event stream */
		static Object fromEvents( String body, long id ) throws IOException {
			StringBuilder data = new StringBuilder();
			for (String line : (body +"\n\n").split( "\r?\n", -1 )) {
				if (line.startsWith( "data:" ))
					data.append( line.substring( 5 ).trim());
				else if (line.isEmpty() && data.length() > 0) {
					Object msg = Json.parse( data.toString());
					data.setLength( 0 );
					Object mid = Json.at( msg, "id" );
					boolean isReply = Json.at( msg, "method" ) == null;
					if (isReply && mid != null && mid.toString().equals( Long.toString( id )))
						return msg;
			}	}
			throw new IOException( "no reply in event stream" );
		}
		private static String firstLine( String s ) {
			String l = s.trim().split( "\n" )[ 0 ];
			return l.length() > 120 ? l.substring( 0, 120 ) : l;
	}	}

	// ========================================================================
	/** A local server started as a process: one JSON message per line. */
	public static class Stdio extends Wire {
		private final Process        p;
		private final BufferedWriter out;
		private final BufferedReader in;

		public Stdio( String command ) throws IOException {
			// argument list, never a shell
			p   = new ProcessBuilder( Arrays.asList( command.trim().split( "\\s+" )))
						.redirectError( new File( System.getProperty( "os.name", "" ).startsWith( "Windows" ) ? "NUL" : "/dev/null" ))
						.start();
			out = new BufferedWriter( new OutputStreamWriter( p.getOutputStream(), StandardCharsets.UTF_8 ));
			in  = new BufferedReader( new InputStreamReader(  p.getInputStream(),  StandardCharsets.UTF_8 ));
			handshake();
		}
		@Override
		public Object rpc( String method, Object params ) throws IOException {
			boolean note = method.startsWith( "notifications/" );
			long id = nextId;
			out.write( request( method, params, note ));
			out.newLine();
			out.flush();
			if (note) return null;
			for (String line; (line = in.readLine()) != null; ) {
				if (!line.startsWith( "{" )) continue;
				Object msg = Json.parse( line );
				Object mid = Json.at( msg, "id" );
				if (Json.at( msg, "method" ) == null && mid != null && mid.toString().equals( Long.toString( id )))
					return result( msg );
			}
			throw new IOException( "server stopped" );
		}
		@Override
		public void close() {p.destroy();}
	}

	// ========================================================================
	/** Answers from a fixture: a JSON list of {method, params, result}. */
	public static class Replay extends Wire {
		private final List<Object> calls;
		private final String       server;

		public Replay( String server, String variant ) throws IOException {
			this.server = server;
			File f = fixture( server + variant );
			if (!f.exists()) throw new IOException( "no recording for "+ server );
			calls = Json.list( Json.parse( Fs.stringFromFile( f.getPath())));
		}
		@Override
		public Object rpc( String method, Object params ) throws IOException {
			String want = key( method, params );
			for (Object c : calls)
				if (key( Json.text( c, "method" ), Json.at( c, "params" )).equals( want )) {
					if (Json.at( c, "error" ) != null) throw new IOException( Json.text( c, "error" ));
					return Json.at( c, "result" );
				}
			if (method.endsWith( "/list" )) return Json.obj(); // nothing recorded = nothing offered
			throw new IOException( "no recording for "+ server +" "+
					(method.equals( "tools/call" ) ? Speak.spoken( Json.text( params, "name" ), null ) : method));
	}	}

	// -- fixtures
	public static File fixture( String name ) {
		return new File( "etc"+ File.separator +"test"+ File.separator +"mcp", name +".json" );
	}
	private static String key( String method, Object params ) {
		return method +" "+ Json.str( params == null ? Json.obj() : params );
	}
	/** Record mode: remember a live exchange so it can be replayed. */
	public static void record( String server, String method, Object params, Object result ) {
		File f = fixture( server );
		List<Object> calls = f.exists()
				? Json.list( Json.parse( Fs.stringFromFile( f.getPath())))
				: new ArrayList<Object>();
		String want = key( method, params );
		for (int n = calls.size() - 1; n >= 0; n--)
			if (key( Json.text( calls.get( n ), "method" ), Json.at( calls.get( n ), "params" )).equals( want ))
				calls.remove( n );
		calls.add( Json.obj( "method", method, "params", params == null ? Json.obj() : params, "result", result ));
		f.getParentFile().mkdirs();
		StringBuilder sb = new StringBuilder( "[\n" );
		for (int n = 0; n < calls.size(); n++)
			sb.append( Json.str( calls.get( n ))).append( n + 1 < calls.size() ? ",\n" : "\n" );
		Fs.stringToFile( f.getPath(), sb.append( "]\n" ).toString());
	}
}
