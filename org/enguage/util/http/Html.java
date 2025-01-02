package org.enguage.util.http;

import org.enguage.util.attr.Attribute;
import org.enguage.util.attr.Attributes;

public class Html {
	public  static final int      ID = 154478; // "html"
	
	public  enum Type {BEGIN,      // <...>
	                   STANDALONE, // <../>
	                   END}        // </..>
	
	private Type type = Type.BEGIN;
	public  Type type() {return type;}
	public  Html type( Type b ) {type = b; return this;}
	
	private String name = "";
	public  String name() {return name;}
	public  Html   name( String nm ) {name = nm; return this;}
	
	private Attributes attributes = new Attributes();
	public  Attributes attributes() {return attributes;}
	public  Html add( Attribute a ) {attributes.add( a ); return this;}
	
	public  boolean isEmpty() {return name.equals("");}
	
	public String toString() {
		return "<"
				+ (type==Type.END?"/":"")
				+ name
				+ attributes
				+ (type() == Type.STANDALONE?"/":"")
				+ ">";
}	}
