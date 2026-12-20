package opt.api;

import java.io.IOException;
import java.net.ServerSocket;

import org.enguage.Enguage;
import org.enguage.util.audit.Audit;

import opt.api.utils.RequestHandler;

public class Server {
	
	private static int port = 8080;
	public  static  int port() { return port; }	
	
	public  static void server( int port ) {
		try (ServerSocket server = new ServerSocket( port, 5 )) {	
			Audit.log( String.format("Server listening on port: %s", port) );

			while (true)
				new RequestHandler( server.accept() ).run();

		} catch (IOException e) {
			e.printStackTrace();
	}	}
	
	public static void main( String[] arg) {
		server( port() );
}	}
