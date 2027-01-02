package opt.test;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ListIterator;
import java.util.Scanner;

import org.enguage.Enguage;
import org.enguage.signs.semiosis.concepts.Autoload;
import org.enguage.signs.semiosis.concepts.Concept;
import org.enguage.util.Strings;
import org.enguage.util.audit.Audit;
import org.enguage.util.audit.Test;
import org.enguage.util.objectspace.sofa.Overlay;
import org.enguage.util.sys.Fs;

/**
 * The UnitTest class runs all/selected tests from etc/test/*.txt
 */
public class UnitTest {
	private UnitTest() {}
	
	private static final Audit          audit = new Audit( "UnitTest" );

	public  static final String   UT_LOCATION = "./selftest";
	
	private static final String COMMENT_START = "#";
	private static final String    TEST_START = "#]";
	private static final String     LINE_TERM = ".";
	private static final String     IN_UR_SEP = ":";
	private static final String  IN_REPLY_SEP = "\\|"; // doesn't like '|'
	
	private static final String      LOCATION = "etc";
	private static final String      DICT_DIR = LOCATION+File.separator+ Concept.DICT +File.separator;
	private static final String      TEST_DIR = LOCATION+File.separator+ "test"       +File.separator;
	private static final String       REP_DIR = LOCATION+File.separator+ Concept.RPTS +File.separator;
	private static final String      TEST_EXT = Concept.TEXT_EXT;
	private static final String      DICT_EXT = Concept.ENTRY_EXT;
	private static final String       REP_EXT = Concept.REPT_EXT;
	private static final String      WIKI_EXT = ".wiki";
	
	private static final String   TEST_PROMPT = "\nuser>  ";
	private static final String  REPLY_PROMPT = "reply> ";
	private static final String IGNORE_PROMPT = "ignoring: ";
	private static final String IGNORE_VALUE  = "-";
	
	private static class UnitTestException extends Exception {
		static final long serialVersionUID = 1L;
	}
	
	public  static void utest( String  cmd ) throws UnitTestException {utest( cmd, null );}
	public  static void utest( String  cmd, String expected ) throws UnitTestException {
		utest( cmd, expected, null );
	}
	private static void utest( String  cmd, String expected, String alt ) throws UnitTestException {
		// decapitalise the first letter in command...
		char capital = cmd.charAt( 0 );
		if (Character.isUpperCase( capital ))
			cmd = Character.toLowerCase( capital ) + cmd.substring( 1 );


		// expected == null => don't check reply, expected == '-' => silent!
		if (expected == null || !expected.equals( IGNORE_VALUE ))
			Audit.log( TEST_PROMPT+ cmd +".");
		
		if (cmd.equals( "exit" )) throw new UnitTestException();
		
		String reply = Enguage.get().enguage( new Strings( cmd ));

		if (expected == null || !expected.equals( IGNORE_VALUE )) {
		
			if (expected == null)
				Test.ignore( "("+ IGNORE_PROMPT+ reply +".)" );
			
			else if (new Strings(reply).equals( new Strings( expected )))
				Test.pass( REPLY_PROMPT+ reply +"." ); // count it
				
			else if (alt == null)                 // no second chance
				audit.FATAL(
					"reply: '"+    reply    +"',\n              "+
					"expected: '"+ expected +"'"
				);
		
			else if (new Strings(reply).equals( new Strings( alt )))
				Test.passAlts( REPLY_PROMPT+ reply +".\n" ); // count 2nd opt
			
            // second chance failed too!
			else if (alt.equals( IGNORE_VALUE )) // skip alternate
				Test.ignore( "("+ IGNORE_PROMPT+ reply +".)" );

			else
				//Repertoire.signs.show()
				audit.FATAL(            "reply: '"+ reply      +"'\n"+
				       "              expected: '"+ expected   +"'\n"+
				       "           alternately: '"+ alt +"'"
				);
	}	}
	
	private static void runTestLine( String line )  throws UnitTestException {
		line = line.substring( 0, line.length() - 1 ); // remove "."
		String[] values = line.split( IN_UR_SEP );
		if (1 == values.length)
			utest( values[ 0 ].trim());
		else {	
			String[] replies = values[ 1 ].split( IN_REPLY_SEP );
			if (replies.length == 1)
				utest( values[0].trim(), replies[ 0 ].trim());
			
			else if (replies.length == 2)
				utest( values[0].trim(), replies[ 0 ].trim(), replies[ 1 ].trim());
			
			else  if (replies.length == 0)
				audit.FATAL( "Too few replies provided" );
			
			else
				audit.FATAL( "Too many replies ("+ replies.length +") provided" );
	}	}

	private static boolean runTestFile( String dir, String fname ) {
		boolean embTest = !dir.equals( TEST_DIR );
		String marker = embTest ? TEST_START : COMMENT_START;
		try (Scanner file = new Scanner( new File( dir + fname ) )) {
			StringBuilder utterance = new StringBuilder();
			while (file.hasNextLine()) {
				String line = file.nextLine();
				String[] pieces = line.split( marker );
				if ((!embTest && pieces.length > 0) ||
					( embTest && pieces.length > 1)   ) {
					line = " " + pieces[embTest?1:0].trim();
					utterance.append( line );
					
					// found a full line?
					if (line.endsWith( LINE_TERM )) {
						runTestLine( utterance.toString() );
						utterance = new StringBuilder();
						
			}	}	}
			return true;
		} catch (FileNotFoundException ignore) {/*ignore*/}
		catch ( UnitTestException     ignoreme) {
			Audit.log("\n'Exit' called: goodbye!");
		}
		return false;
	}

	/* Web pages are read from the copies kept in etc/test/wikipedia, so
	 * the tests need no network and do not change when Wikipedia does.
	 * Http finds them in its cache, and so does not go to fetch them.
	 */
	private static void pinWebPages( String fsys, String location ) {
		File[] pages = new File( TEST_DIR + location ).listFiles();
		if (pages != null) {
			File cache = new File( fsys, location );
			cache.mkdirs();
			for (File page : pages)
				if (page.getName().endsWith( ".html" )) try {
					Files.copy(
						page.toPath(),
						new File( cache, page.getName() ).toPath(),
						StandardCopyOption.REPLACE_EXISTING
					);
				} catch (IOException e) {
					audit.FATAL( "failed to copy "+ page );
	}	}		}
	
	/*
	 * Full self-test...
	 */	
	private static void doTheseUnitTests( Strings tests ) {

		// remove old test data
		String fsys = UT_LOCATION;
		Fs.root( fsys );
		pinWebPages( fsys, "wikipedia" );

		//run test groups
		Audit.interval(); // reset timer
		int testGrp = 0;

		for (String test : tests) {
			if (!Fs.destroy( fsys + "/uid" )) // preserve wiki
				audit.FATAL( "failed to remove old database - "+ fsys );
			
			// each group starts afresh: nothing connected, and
			// nothing left loaded by the group before it
			Fs.destroy( fsys + "/mcp" );
			Fs.destroy( fsys + "/rpts/mcp" );
			Autoload.unloadAll();
			
			Audit.title( "TEST: "+ test );
			
			// Here we are using dictionary entries as the source for tests.
			// The dictionary is organised with concepts in alphabetic order, e.g. c/concept,
			if (runTestFile( DICT_DIR, Concept.dictName( test ) +DICT_EXT ) || // find dictionary over old tests
			    runTestFile( TEST_DIR,                   test   +TEST_EXT )    )
				testGrp++;
		}
		Audit.log( "\n"+ testGrp +" test group(s) found" );
		Test.passed();
	}

	public static Strings listUnitTests( String dirname, String ext ) {
		Strings dirlist = new Strings( new File( dirname ).list() );
		Strings unitTests = new Strings();
		ListIterator<String> li = dirlist.listIterator();
		if (dirname.equals( DICT_DIR ))
			while (li.hasNext())
				unitTests.addAll(
						listUnitTests( 
								dirname +File.separator+ li.next() +File.separator, 
								ext
				)		);
		else
			while (li.hasNext()) {
				String test = li.next();
				if (test.endsWith( ext ))
					unitTests.add( test.substring( 0, test.length()-ext.length() ));
			}
		return unitTests;
	}

	private static void doAllUnitTests() {
		Strings unitTests = new Strings();
		unitTests.addAll( listUnitTests( TEST_DIR, TEST_EXT ));
		unitTests.addAll( listUnitTests( DICT_DIR, DICT_EXT ));
	    unitTests.addAll( listUnitTests(  REP_DIR,  REP_EXT ));
		doTheseUnitTests( unitTests );
	}
		
	public static void doAllWikiTests() {
		Strings unitTests = new Strings();
		unitTests.addAll( listUnitTests( TEST_DIR, WIKI_EXT ));
		doTheseUnitTests( unitTests );
	}
		
	public static void main( String[] args ) throws UnitTestException {
		
		Strings    cmds = new Strings( args );

		// The overlay test shows that predefined signs are 
		// loaded on startup: a sign is written into a blank
		// overlay space, and is read in the normal way :-/
					
		Enguage.get().location( Enguage.doArgsGetDir( cmds, UT_LOCATION ));
				
		String cmd = cmds.isEmpty() ? "":cmds.remove( 0 );
		
		if (     cmd.equals(  "-t"    ) ||
		         cmd.equals( "--test" )   )
			doAllUnitTests();
		
		else if (cmd.equals(  "-w"    ) ||
		         cmd.equals( "--wiki" )   )
			doAllWikiTests();
		
		else if (cmd.equals(  "-T"    ))
			doTheseUnitTests( cmds );

		else if (cmd.equals( "" )) {
			Overlay.attach( "uid" );
			Enguage.shell().aloudIs( true ).run();
		
		} else {
			// Command line parameters exists...
			// replace command...
			cmds = cmds.prepend( cmd ).normalise();
			
			// - remove full stop, if one given -
			if (cmds.get( cmds.size()-1 ).equals( "." ))
				cmds.remove( cmds.size()-1 );

			utest( cmds.toString() );
	}	}
}
