package org.enguage.util.mcp;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;

import org.enguage.util.sys.Fs;

/** OAuth 2.1 sign-in for remote MCP servers: discovery, client registration,
 *  PKCE, a loopback redirect and token refresh.  Plain java.net throughout.
 */
public class Auth {
	private Auth() {}

	public  static final int PORT = 8976; // loopback redirect; fixed so a registration can be reused
	private static final String REDIRECT = "http://localhost:"+ PORT +"/callback";

	/** How a sign-in page is shown.  Desktop default below; an Android app sets its own. */
	public interface Opener {void open( String url ) throws IOException;}
	public static Opener opener = new Opener() {
		public void open( String url ) throws IOException {
			String custom = System.getenv( "ENGUAGE_MCP_BROWSER" );
			String os = System.getProperty( "os.name", "" ).toLowerCase();
			String cmd = custom != null ? custom
					: os.contains( "mac" ) ? "open"
					: os.contains( "win" ) ? "explorer" : "xdg-open";
			new ProcessBuilder( cmd, url ).start(); // argument list, never a shell
	}	};

	// server -> "waiting" | "ok" | "sorry ..."
	private static final Map<String,String> progress = new ConcurrentHashMap<>();
	public  static String progress( String server ) {
		String p = progress.get( server );
		return p == null ? "" : p;
	}

	// -- token store: a file in the user's own data folder
	// ponytail: plain file, readable by its owner only; move to the OS keychain if shared machines matter
	private static File tokenFile( String server ) {
		return new File( Mcp.dir( server ), "token.json" );
	}
	private static Object load( String server ) {
		File f = tokenFile( server );
		return f.exists() ? Json.parse( Fs.stringFromFile( f.getPath())) : null;
	}
	private static void save( String server, Object t ) {
		File f = tokenFile( server );
		f.getParentFile().mkdirs();
		Fs.stringToFile( f.getPath(), Json.str( t ));
		f.setReadable( false, false ); f.setReadable( true, true );
		f.setWritable( false, false ); f.setWritable( true, true );
	}
	public static String token( String server ) {
		return Json.text( load( server ), "access_token" );
	}
	public static void forget( String server ) {
		tokenFile( server ).delete();
		progress.remove( server );
	}

	// -- http helpers
	private static String enc( String s ) {
		try {return URLEncoder.encode( s, "UTF-8" );} catch (Exception e) {return s;}
	}
	private static Object getJson( String url ) throws IOException {
		HttpURLConnection c = (HttpURLConnection)new URL( url ).openConnection();
		c.setConnectTimeout( 15000 ); c.setReadTimeout( 15000 );
		c.setRequestProperty( "Accept", "application/json" );
		if (c.getResponseCode() != 200) throw new IOException( "http "+ c.getResponseCode() +" from "+ url );
		return Json.parse( Wire.slurp( c.getInputStream()));
	}
	private static Object post( String url, String body, String type ) throws IOException {
		HttpURLConnection c = (HttpURLConnection)new URL( url ).openConnection();
		c.setRequestMethod( "POST" );
		c.setConnectTimeout( 15000 ); c.setReadTimeout( 15000 );
		c.setDoOutput( true );
		c.setRequestProperty( "Content-Type", type );
		c.setRequestProperty( "Accept", "application/json" );
		try (OutputStream os = c.getOutputStream()) {os.write( body.getBytes( StandardCharsets.UTF_8 ));}
		int code = c.getResponseCode();
		String text = Wire.slurp( code < 400 ? c.getInputStream() : c.getErrorStream());
		if (code >= 400) throw new IOException( "http "+ code +" "+ text );
		return Json.parse( text );
	}
	private static String form( Map<String,Object> m ) {
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<String,Object> e : m.entrySet())
			if (e.getValue() != null && !e.getValue().toString().isEmpty())
				sb.append( sb.length() > 0 ? "&" : "" ).append( enc( e.getKey())).append( '=' ).append( enc( e.getValue().toString()));
		return sb.toString();
	}
	private static String origin( String url ) throws IOException {
		URL u = new URL( url );
		return u.getProtocol() +"://"+ u.getAuthority();
	}
	private static Object firstJson( List<String> urls ) throws IOException {
		IOException last = new IOException( "nothing to try" );
		for (String u : urls)
			try {return getJson( u );} catch (IOException|IllegalArgumentException e) {last = new IOException( e.getMessage());}
		throw last;
	}

	// -- discovery
	private static Object serverMetadata( String url, String challenge ) throws IOException {
		// where does this MCP server say its authorization server is?
		List<String> tries = new ArrayList<>();
		java.util.regex.Matcher m = java.util.regex.Pattern.compile( "resource_metadata=\"([^\"]+)\"" ).matcher( challenge );
		if (m.find()) tries.add( m.group( 1 ));
		String path = new URL( url ).getPath();
		tries.add( origin( url ) +"/.well-known/oauth-protected-resource"+ path );
		tries.add( origin( url ) +"/.well-known/oauth-protected-resource" );
		String issuer = origin( url );
		String scopes = "";
		try {
			Object prm = firstJson( tries );
			if (Json.at( prm, "authorization_servers", 0 ) != null)
				issuer = Json.text( prm, "authorization_servers", 0 );
			StringBuilder sb = new StringBuilder();
			for (Object s : Json.list( Json.at( prm, "scopes_supported" ))) sb.append( sb.length() > 0 ? " " : "" ).append( s );
			scopes = sb.toString();
		} catch (IOException noResourceMetadata) {/* older servers: the server is its own issuer */}

		String base = origin( issuer ), ipath = new URL( issuer ).getPath();
		if (ipath.equals( "/" )) ipath = "";
		List<String> as = new ArrayList<>();
		as.add( base +"/.well-known/oauth-authorization-server"+ ipath );
		as.add( base +"/.well-known/openid-configuration"+ ipath );
		as.add( issuer.replaceAll( "/$", "" ) +"/.well-known/openid-configuration" );
		Map<String,Object> meta = Json.map( firstJson( as ));
		meta.put( "x_scopes", scopes );
		return meta;
	}

	/** Start a sign-in.  Returns at once; the redirect is caught on a background thread. */
	public static void begin( final String server, final String url, String challenge ) throws IOException {
		final Object meta = serverMetadata( url, challenge );
		final String tokenEndpoint = Json.text( meta, "token_endpoint" );

		// who are we?  a client given in the server's settings, else register ourselves
		Object settings = Mcp.settings( server );
		String id = Json.text( settings, "client_id" ), secret = Json.text( settings, "client_secret" );
		if (id.isEmpty()) {
			String reg = Json.text( meta, "registration_endpoint" );
			if (reg.isEmpty()) throw new IOException( server +" needs a client id" );
			List<Object> uris = new ArrayList<>(); uris.add( REDIRECT );
			List<Object> grants = new ArrayList<>(); grants.add( "authorization_code" ); grants.add( "refresh_token" );
			List<Object> types = new ArrayList<>(); types.add( "code" );
			Object client = post( reg, Json.str( Json.obj(
					"client_name", "Enguage",
					"redirect_uris", uris,
					"grant_types", grants,
					"response_types", types,
					"token_endpoint_auth_method", "none" )), "application/json" );
			id     = Json.text( client, "client_id" );
			secret = Json.text( client, "client_secret" );
		}
		final String clientId = id, clientSecret = secret;

		byte[] rnd = new byte[ 32 ];
		new SecureRandom().nextBytes( rnd );
		final String verifier = Base64.getUrlEncoder().withoutPadding().encodeToString( rnd );
		String challengeS256;
		try {
			challengeS256 = Base64.getUrlEncoder().withoutPadding().encodeToString(
					MessageDigest.getInstance( "SHA-256" ).digest( verifier.getBytes( StandardCharsets.US_ASCII )));
		} catch (Exception e) {throw new IOException( e );}
		new SecureRandom().nextBytes( rnd );
		final String state = Base64.getUrlEncoder().withoutPadding().encodeToString( rnd ).substring( 0, 16 );

		final ServerSocket listener = new ServerSocket( PORT, 1, InetAddress.getByName( "127.0.0.1" ));
		listener.setSoTimeout( 300000 ); // five minutes to sign in
		progress.put( server, "waiting" );
		Thread t = new Thread( new Runnable() { public void run() {
			try (ServerSocket l = listener; 
				 Socket s = l.accept();
				 Scanner scanner = new Scanner( s.getInputStream(), "UTF-8" ))
			{
				String line = scanner.nextLine(); // GET /callback?code=..&state=.. HTTP/1.1
				String query = line.contains( "?" ) ? line.substring( line.indexOf( '?' ) + 1 ).split( " " )[ 0 ] : "";
				String code = "", got = "", error = "";
				for (String kv : query.split( "&" )) {
					String[] p = kv.split( "=", 2 );
					String v = p.length > 1 ? URLDecoder.decode( p[ 1 ], "UTF-8" ) : "";
					if (p[ 0 ].equals( "code"  )) code  = v;
					if (p[ 0 ].equals( "state" )) got   = v;
					if (p[ 0 ].equals( "error" )) error = v;
				}
				String page = "<html><body><h3>Enguage</h3><p>You can close this window and say \"done\".</p></body></html>";
				s.getOutputStream().write( ("HTTP/1.1 200 OK\r\nContent-Type: text/html\r\nContent-Length: "+ page.length() +"\r\nConnection: close\r\n\r\n"+ page).getBytes( StandardCharsets.UTF_8 ));
				s.getOutputStream().flush();
				if (!error.isEmpty()) throw new IOException( "sign in was refused" );
				if (code.isEmpty() || !got.equals( state )) throw new IOException( "sign in did not complete" );
				Map<String,Object> tok = Json.map( post( tokenEndpoint, form( Json.obj(
						"grant_type", "authorization_code",
						"code", code,
						"redirect_uri", REDIRECT,
						"client_id", clientId,
						"client_secret", clientSecret,
						"code_verifier", verifier,
						"resource", url )), "application/x-www-form-urlencoded" ));
				tok.put( "client_id", clientId );
				tok.put( "client_secret", clientSecret );
				tok.put( "token_endpoint", tokenEndpoint );
				tok.put( "resource", url );
				save( server, tok );
				progress.put( server, "ok" );
			} catch (Exception e) {
				progress.put( server, "sorry, "+ (e.getMessage() == null ? "sign in failed" : e.getMessage()));
		}	}});
		t.setDaemon( true );
		t.start();

		opener.open( Json.text( meta, "authorization_endpoint" ) +"?"+ form( Json.obj(
				"response_type", "code",
				"client_id", clientId,
				"redirect_uri", REDIRECT,
				"code_challenge", challengeS256,
				"code_challenge_method", "S256",
				"state", state,
				"scope", Json.text( meta, "x_scopes" ),
				"resource", url )));
	}

	/** @return true if a fresh access token was obtained */
	public static boolean refresh( String server ) {
		Object old = load( server );
		String rt = Json.text( old, "refresh_token" );
		if (rt.isEmpty()) return false;
		try {
			Map<String,Object> tok = Json.map( post( Json.text( old, "token_endpoint" ), form( Json.obj(
					"grant_type", "refresh_token",
					"refresh_token", rt,
					"client_id", Json.text( old, "client_id" ),
					"client_secret", Json.text( old, "client_secret" ),
					"resource", Json.text( old, "resource" ))), "application/x-www-form-urlencoded" ));
			for (String keep : new String[]{ "client_id", "client_secret", "token_endpoint", "resource", "refresh_token" })
				if (!tok.containsKey( keep )) tok.put( keep, Json.at( old, keep ));
			save( server, tok );
			return true;
		} catch (IOException e) {
			return false;
	}	}
}
