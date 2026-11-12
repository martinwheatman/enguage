package org.enguage.signs.sign.interpretant.hooks;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import org.enguage.Assets;
import org.enguage.Config;
import org.enguage.signs.sign.interpretant.intentions.Reply;
import org.enguage.signs.sign.referent.Felicity;
import org.enguage.signs.sign.referent.Format;
import org.enguage.util.Strings;
import org.enguage.util.audit.Audit;

public class Run {
	public  static final int              ID = 12728; // "run"
	private static       Audit         audit = new Audit( "Run" );
	private static       boolean logCommands = false;
	
	private static String classpath = "";
	public  static String classpath() { return classpath; }
	public  static void   classpath(String cp) { classpath = cp; }
	
	private static String java = "";
	public  static String java() { return java; }
	public  static void   java(String cp) { java = cp; }
	
	private static String shell = "/bin/bash";
	public  static void   shell( String sh ) { shell = sh; }
	public  static String shell() { return shell; }
	
	private static String sep = ";";
	public  static void   sep( String s ) { sep = s; }
	public  static String sep() { return sep; }

	// ========================================================================
	
	private String command = "";
	private String command() {return command;}
	private Run    command( String c) {command = c; return this;}
	
	private Run( String c ) {command(c);}
	

	private Reply toReply( int rc, Strings results ) {
		audit.in( "toReply", "rc="+ rc +", result=["+ results +"]");
		
		/* A reply from a shell command has a felicity(rc) and an answer(output);
		 * We have no 'control' over what text is sent back (output or err)????;
	 	 * A zero result is success, non-zero is a failure.
	 	 * No other responses (e.g. errno)?
	 	 */
		Reply r = new Reply( rc == 0 ? Felicity.Type.OK : Felicity.Type.SOZ );
		for (String result : results.annunciateUnderscores())
			r.answersAdd( result );
	 	
		return (Reply)audit.out( r );
	}
	private Reply runProcess( Process p ) {
		Reply r = new Reply();
		Strings results = new Strings();
		
		try (
			BufferedReader reader =
					new BufferedReader(
						new InputStreamReader(
								p.getInputStream()
					)	);
			BufferedReader  error =
					new BufferedReader(
							new InputStreamReader(
									p.getErrorStream()
					)		);
		) {	String line;
			while ((line = reader.readLine()) != null)
				results.append( line );
			
			if (results.isEmpty())
				while ((line = error.readLine()) != null)
					results.append( line );
			
			r = toReply( p.waitFor(), results );
			
		} catch (Exception e) { // covers  multitude of sins!
			Strings errString = new Strings();
			errString.add( "Command failed: "+ command() );
			r = toReply( 1, errString );
		}
		return r;
	}
	
	private Reply run() {
		Reply r;
		
		// benign for non-Android...
		if (Assets.context() != null && command().startsWith( "sbin/" ))
			command( Assets.path() + command() );
		
		if (logCommands)
			Audit.log( "running: "+ command() );
		
		ProcessBuilder pb = new ProcessBuilder( shell, "-c", command() );
		
		try {	Process p = pb.start();
			r = runProcess( p );
		
		} catch (IOException iox) {
			Strings errString = new Strings();
			errString.add( "I can't run: "+ command() );
			r = toReply( 1, errString );
		}
		return r;
	}
	
	private Run injectRunParameter( String runningAns ) {
		command( command().replace( Strings.ELLIPSIS, runningAns ));
		command( command().replace( Config.placeholder().toString(), runningAns ));
		return this;
	}
	
	public static Reply run( Strings cmdFrags, String answer ) {
		audit.in( "run", "cmd=["+ cmdFrags.toString( Strings.DQCSV ) +"], answer="+ answer);
		String cmd = Format.replaceVariablesString( cmdFrags );
		Reply r = new Run( cmd )
				.injectRunParameter( answer )
				.run();
		audit.out( r );
		return r;
	}
	public static Strings perform( Strings cmds ) {
		audit.in( "perform", "cmds="+ cmds );
		String cmd = cmds.remove( 0 );
		
		if (cmd.equals( "resume" ))
			logCommands = true;
		
		else if (cmd.equals( "suspend" ))
			logCommands = false;
		
		return audit.out( Felicity.okay());
}	}
