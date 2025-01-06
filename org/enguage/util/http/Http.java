package org.enguage.util.http;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;

import org.enguage.sign.interpretant.Response;
import org.enguage.util.audit.Audit;
import org.enguage.util.strings.Strings;
import org.enguage.util.sys.Fs;

public class Http implements AutoCloseable {

	public  static final int      ID = 154664;
	private static final Audit audit = new Audit("Http");
	
	private HttpURLConnection connection;
	private HttpURLConnection connection() {return connection;}

	public Http( String url ) {
		try {
			// Create a URL object with the target endpoint
			URL u = new URL( url );
	
			// Open a connection to the URL
			connection = (HttpURLConnection) u.openConnection();
			connection.setRequestMethod("GET");
			
		} catch (IOException e) {
			e.printStackTrace();
	}	}
	
	public void close() {
		connection().disconnect();
	}
	// ************************************************************************
	
	public int responseCode() throws IOException {
		return connection().getResponseCode();
	}
	public String response() {
		StringBuilder response = new StringBuilder();
		// Read the response
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader( connection.getInputStream() )))
		{
			String line;
			while (null != (line = reader.readLine()))
				response.append( line+"\n" );
			
		} catch (IOException e) {
			e.printStackTrace();
		}
		return response.toString();
	}
	
	private static final String PROTOCOL = "https://";

	// =====================================
	private static HashMap<String,String> sourceLoc = new HashMap<>();
	
	private static String url = PROTOCOL+"en.wikipedia.org/w/index.php?title=";
	public  static void   url( String u ) {
		for (String s : u.split( ";" ))
			if (!s.equals( "" )) {
				String[] config = s.split( ":" );
				if (config.length == 2 ) {
					url=PROTOCOL+config[1];
					sourceLoc.put( config[ 0 ], url );
			}	}
	}
	// =====================================
	
	public static Strings perform( Strings cmds ) {
		audit.in( "perform", "cmds="+ cmds.toString(Strings.DQCSV) );
		Strings rc = Response.notOkay();
		String cmd = cmds.remove(0);
		
		// Tell HTML where it came from...
		String location = cmds.remove( cmds.size()-1 );
		url = sourceLoc.get( location );
		if (null == url)
			Response.notOkay( "you're using an incorrect location "+ location );
		else {
			String locator = cmds.remove(cmds.size()-1);
			if (!locator.equals("from"))
				Audit.log("wrong locator: "+ locator );
			
			if (cmd.equals( "get" )) {
				// "nelson mandela" => "Nelson_Mandela"
				String title = cmds.normalise()      // => ["nelson", "mandela"]
						.capitalise()                // => ["Nelson", "Mandela"]
						.toString( Strings.UNDERSC );// => "Nelson_Mandela"
				String cacheName = Fs.root()+ location +File.separator+ title +".html";
				
				if (new File( cacheName ).exists()) {
					rc = new Strings( "\""+ cacheName +"\"" );
					audit.debug( "Found: "+ rc );
	
				} else {
					try (Http http = new Http( url+title )) {
						
						audit.debug( "Downloading: "+ cacheName );
						if (http.responseCode() == 200) {
							Fs.stringToFile(
									cacheName,
									http.response()
							);
							rc = new Strings( "\""+ cacheName +"\"" );
						}
						
					} catch (IOException e) {
						e.printStackTrace();
					}
		}	}	}
		audit.out( rc.toString() );
		return rc;
//	}
//	// ************************************************************************
//	// Test code...
//	//
//	public static void main(String[] args) {
//		// default url -- SAP graph
//		String defaultUrl = "http://localhost:3004/sap.graph/";
//		String defaultQuery = "SalesQuote?$top=2";
//		
//		String query = defaultQuery;
//		if (args.length > 0)
//			query = args[ 0 ];
//		
//		String url = defaultUrl + query;
//		System.out.println( "Trying: "+ url );
//		
//		try (Http http = new Http( url )) {
//			// Get the response code
//			int responseCode = http.responseCode();
//			System.out.println("Response Code: " + responseCode);
//
//			System.out.println("Response: " + http.response() );
//			
//		} catch (IOException e) {
//			e.printStackTrace();
//		}
}	}
