package org.enguage.util.json;

import java.util.ArrayList;

import org.enguage.util.audit.Audit;

public class Json {
	
	private static final String NAME = "Json";
	private static final Audit audit = new Audit( NAME );
	
	private enum Type {STRING,NUMBER,OBJECT,ARRAY,TRUE,FALSE,NULL}
	
	class Value {
		public Value( String s ) {
			values.add( s );
			char t = s.charAt( 0 );
			switch (t) {
			case '"' : type = Type.STRING; break; 
			case '[' : type = Type.ARRAY ; break; 
			case '{' : type = Type.OBJECT; break; 
			case 't' : type = Type.TRUE  ; break; 
			case 'f' : type = Type.FALSE ; break; 
			case '-' : type = Type.NUMBER; break; 
			default : 
				type = Character.isDigit( t ) 
						? Type.NUMBER : Type.NULL;
		}	}
		
		private final Type   type;
		public  final Type   type() {return type;}
		ArrayList<String> values = new ArrayList<>();
		Json object;
		
		public String toString() {
			switch (type) {
			case STRING : return ""+values.get( 0 );
			case ARRAY  : return ""+values;
			case OBJECT : return object.toString();
			case TRUE   : return "true";
			case FALSE  : return "false";
			default : return "null";
	}	}	}

	class NameValue {
		public NameValue( String n, Value v) {
			name = n; value = v;
		}
		private final String name;
		public  final String name() {return name;}
		
		private final Value value;
		public  final Value value() {return value;}
		
		public String toString() {return name +":"+ value;}
		public String toString(int n) {
			return (n==0?"":", ") + toString();
	}	}
	
	class Values extends ArrayList<NameValue> {
		static final long serialVersionUID = 0;
		public  boolean append( NameValue v ) {
			if (v == null) return false;
			audit.debug( "Adding: "+ v );
			values.add( v );
			return true;
		}
		@Override
		public String toString() {
			StringBuilder sb = new StringBuilder();
			int n = 0;
			for (NameValue v : values)
				sb.append( v.toString( n++ ));
			return sb.toString();
	}	}
	
	// ---
	private Values  values = new Values();
	
	// --- Location
	private int  row = 1;
	public  int  row() {return row;}
	
	private int  col = 1;
	public  int  col() {return col;}
	
	public String toString() {
		StringBuilder sb = new StringBuilder();
		sb.append( "{" );
		sb.append( values.toString() );
		sb.append( "}" );
		return sb.toString();
}	}
