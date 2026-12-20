package opt.web;

import java.io.File;
import java.io.IOException;
import java.net.ServerSocket;

import org.enguage.util.Strings;
import org.enguage.util.audit.Audit;

public class WebServer {
	
	private static int     port = 8080;
	public  static int     port() {return port;}
	public  static boolean port( String p ) {
		try{ port = Integer.valueOf( p );
			 return true;
		} catch (NumberFormatException ignore) {
			 return false;
	}	}
	
	private static String root = "";
	public  static String root() {return root;}
	public  static void   root( String r ) {
		if (!r.contains( ".." )) {
			root = r; 
			new File( r ).mkdirs();
	}	}
	
	public  static  void server( int port ) {

		try (ServerSocket server = new ServerSocket( port, 5 )) {	
			Audit.log(
				"Server listening on port: "
				+ port
				+(root.equals("") ?	"" : " (root="+root()+")")
			);
			while (true)
				new WebRequest( server.accept() ).run();
		} catch (IOException e) {
			e.printStackTrace();
	}	}
	
	public static void main( String[] arg) {
		Strings args = new Strings( arg );

		for (String argc : args)
			if (!port( argc )) root( argc );

		server( port() );
}	}
