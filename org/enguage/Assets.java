package org.enguage;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

import org.enguage.signs.sign.referent.Felicity;
import org.enguage.util.Strings;

public class Assets {
	private Assets() {}
	
	public  static final String NAME = "assets";
	public  static final int      ID = 20901783; //Strings.hash( NAME )
	
	public  static String type = "standalone";
	
	private static Object    context = null; // if null, not on Android
	public  static Object    context() {return context;}
	public  static void      context( Object   activity ) {context = activity;}
	
	public static InputStream getStream( String name ) {
		InputStream is = null;
		try {
			is = new FileInputStream( name );
		} catch (IOException ignore) {
			//audit.error( "Assets.getStream(): gone missing: "+ name )
		}
		return is;
	}
	public static String path() {return ".";}
	public static String[] list( String path ) {
		// if the path ends with("/.")) only needed in android -- to fix!
		String[] names = null;
		names = new File( path ).list();
		return names;
	}
	public static Strings perform( Strings args ) {
		return Felicity.notOkay( "nothing to see here" );
}	}
