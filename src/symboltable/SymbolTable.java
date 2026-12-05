/***********/
/* PACKAGE */
/***********/
package symboltable;

/*******************/
/* GENERAL IMPORTS */
/*******************/
import java.io.PrintWriter;
import java.util.HashMap;

/*******************/
/* PROJECT IMPORTS */
/*******************/
import types.*;

/****************/
/* SYMBOL TABLE */
/****************/
public class SymbolTable
{
	private int hashArraySize = 13;
	
	/**********************************************/
	/* The actual symbol table data structure ... */
	/**********************************************/
	private SymbolTableEntry[] table = new SymbolTableEntry[hashArraySize];
	private SymbolTableEntry top;
	private int topIndex = 0;

	/* members (fields and methods) of every class, kept after its scope is closed */
	private HashMap<TypeClass, HashMap<String, SymbolTableEntry>> classMembers =
		new HashMap<TypeClass, HashMap<String, SymbolTableEntry>>();

	/* true -> printMe() writes a Graphviz picture after every change ("make debug" only) */
	public static boolean DEBUG = false;	
	
	/**************************************************************/
	/* A very primitive hash function for exposition purposes ... */
	/**************************************************************/
	private int hash(String s)
	{
		if (s.charAt(0) == 'l') {return 1;}
		if (s.charAt(0) == 'm') {return 1;}
		if (s.charAt(0) == 'r') {return 3;}
		if (s.charAt(0) == 'i') {return 6;}
		if (s.charAt(0) == 'd') {return 6;}
		if (s.charAt(0) == 'k') {return 6;}
		if (s.charAt(0) == 'f') {return 6;}
		if (s.charAt(0) == 'S') {return 6;}
		return 12;
	}

	/****************************************************************************/
	/* Enter a variable, function, class type or array type to the symbol table */
	/****************************************************************************/
	private SymbolTableEntry push(String name, Type t, SymbolKind kind, ScopeKind scopeKind, Type owner)
	{
		/*************************************************/
		/* [1] Compute the hash value for this new entry */
		/*************************************************/
		int hashValue = hash(name);

		/******************************************************************************/
		/* [2] Extract what will eventually be the next entry in the hashed position  */
		/*     NOTE: this entry can very well be null, but the behaviour is identical */
		/******************************************************************************/
		SymbolTableEntry next = table[hashValue];
	
		/**************************************************************************/
		/* [3] Prepare a new symbol table entry with name, type, next and prevtop */
		/**************************************************************************/
		SymbolTableEntry e = new SymbolTableEntry(name,t,hashValue,next,top, topIndex++, kind, scopeKind, owner);

		/**********************************************/
		/* [4] Update the top of the symbol table ... */
		/**********************************************/
		top = e;
		
		/****************************************/
		/* [5] Enter the new entry to the table */
		/****************************************/
		table[hashValue] = e;
		
		/**************************/
		/* [6] Print Symbol Table */
		/**************************/
		printMe();
		return e;
	}

	/* the class we are inside (also inside its methods), or null outside classes */
	public TypeClass currentClass()
	{
		for (SymbolTableEntry e = top; e != null; e = e.prevtop)
		{
			if (e.name.equals("SCOPE-BOUNDARY") && e.scopeKind == ScopeKind.CLASS)
			{
				return (TypeClass) e.owner;
			}
		}
		return null;
	}

	/* the function or method we are inside (for "return" checks), or null outside functions */
	public TypeFunction currentFunction()
	{
		for (SymbolTableEntry e = top; e != null; e = e.prevtop)
		{
			if (e.name.equals("SCOPE-BOUNDARY") && e.scopeKind == ScopeKind.FUNCTION)
			{
				return (TypeFunction) e.owner;
			}
		}
		return null;
	}


	/* remember a field or method of the current class */
	private void rememberMember(SymbolTableEntry e)
	{
		TypeClass c = currentClass();
		HashMap<String, SymbolTableEntry> members = classMembers.get(c);
		if (members == null)                       // first member of this class
		{
			members = new HashMap<String, SymbolTableEntry>();
			classMembers.put(c, members);
		}
		members.put(e.name, e);
	}

	/* a member (field or method) of cls or of one of its superclasses - for "v.f" and "v.f(...)" */
	public SymbolTableEntry lookupMember(TypeClass cls, String name)
	{
		for (TypeClass c = cls; c != null; c = c.father)
		{
			HashMap<String, SymbolTableEntry> members = classMembers.get(c);
			if(members != null) {
				SymbolTableEntry from_members = members.get(name);
				if(from_members != null) {
					return from_members;
				}
			}
		}
		return null;
	}

	/* a member of a SUPERCLASS of cls (not of cls itself) - for overriding / shadowing checks */
	public SymbolTableEntry lookupInheritedMember(TypeClass cls, String name)
	{
		if(cls.father == null) {
			return null;
		} else {
			return lookupMember(cls.father, name);
		}
	}

	/* put a SCOPE-BOUNDARY marker that knows its scope kind and owner */
	private void openScope(ScopeKind scopeKind, Type owner)
	{
		push("SCOPE-BOUNDARY", new TypeForScopeBoundaries("NONE"), null, scopeKind, owner);
	}


	public void beginBlockScope()              
	{ 
		openScope(ScopeKind.BLOCK, null);
	}


	public void beginFunctionScope(TypeFunction f)  
	{ 
		openScope(ScopeKind.FUNCTION, f);
	}


	public void beginClassScope(TypeClass c)         
	{ 
		openScope(ScopeKind.CLASS, c);
	}

	public void enter(String name, Type t)
{
	if (t instanceof TypeFunction)
	{
		enterFunction(name, (TypeFunction) t);
	}
	else
	{
		enterVariable(name, t);
	}
}


	/* the kind of the innermost open scope (GLOBAL if no scope is open) */
	private ScopeKind currentScopeKind()
	{
		for (SymbolTableEntry e = top; e != null; e = e.prevtop)
		{
			if (e.name.equals("SCOPE-BOUNDARY"))
			{
				return e.scopeKind;
			}
		}
		return ScopeKind.GLOBAL;
	}


	public void enterType(String name, Type t)
	{
		push(name, t, SymbolKind.TYPE, null, null);
	}

	public void enterVariable(String name, Type t)
	{
		ScopeKind s = currentScopeKind();
		if (s == ScopeKind.GLOBAL)
			{
				push(name, t, SymbolKind.GLOBAL_VAR, null, null);
			}
		else if (s == ScopeKind.CLASS)
			{
				SymbolTableEntry e = push(name, t, SymbolKind.FIELD, null, null);
				rememberMember(e);
			}
		else
			{
				push(name, t, SymbolKind.LOCAL_VAR, null, null);
			}

	}

	public void enterParam(String name, Type t)
	{
		push(name, t, SymbolKind.PARAM, null, null);
	}

	public void enterFunction(String name, TypeFunction t)
	{
		if (currentScopeKind() == ScopeKind.CLASS) {
		SymbolTableEntry e = push(name, t, SymbolKind.METHOD, null, null);
		rememberMember(e);
	}
		else {
			push(name, t, SymbolKind.FUNCTION, null, null);
		}
	}



	/***********************************************/
	/* Find the inner-most scope element with name */
	/* (old API: returns only the type)            */
	/***********************************************/
	public Type find(String name)
	{
		SymbolTableEntry e = lookup(name);
		if (e == null)
		{
			return null;
		}
		return e.type;
	}

	/* the innermost visible entry with this name, or null if not declared */
	public SymbolTableEntry lookup(String name)
	{
		for (SymbolTableEntry e = top; e != null; e = e.prevtop)
		{
			if (name.equals(e.name))
			{
				return e;
			}

			/* passing a class boundary: search the superclasses before going further out */
			if (e.name.equals("SCOPE-BOUNDARY") && e.scopeKind == ScopeKind.CLASS)
			{
				SymbolTableEntry inherited = lookupInheritedMember((TypeClass) e.owner, name);
				if (inherited != null)
				{
					return inherited;
				}
			}
		}
		return null;
	}

	/* the type with this name, or null if the name is not declared or is not a type */
	public Type lookupType(String name)
	{
		SymbolTableEntry e = lookup(name);
		if(e != null && e.kind == SymbolKind.TYPE) {
			return e.type;
		} else {
			return null;
		}
	}


	/* the entry with this name in the current (innermost) scope only, or null */
	public SymbolTableEntry lookupInCurrentScope(String name)
	{
		SymbolTableEntry currentEntry = top;

		while (currentEntry != null && !currentEntry.name.equals("SCOPE-BOUNDARY"))
		{
			if (name.equals(currentEntry.name))
			{
				return currentEntry;          // the whole entry, not .type
			}
			currentEntry = currentEntry.prevtop;
		}
		return null;
	}

	/* for duplicate checks: is this name already declared in the current scope? */
	public boolean isDeclaredInCurrentScope(String name)
		{
			return lookupInCurrentScope(name) != null;
		}

	


	/********************************************************/
	/* Find element with name in the current scope only ... */
	/* (old API: returns only the type)                     */
	/********************************************************/
	public Type findInCurrentScope(String name)
	{
		SymbolTableEntry e = lookupInCurrentScope(name);
		if (e == null)
		{
			return null;
		}
		return e.type;
	}
	/*******************************************************/
	/* old API: a plain block scope (kept for old callers) */
	/*******************************************************/
	public void beginScope()
	{
		beginBlockScope();
	}

	/********************************************************************************/
	/* end scope = Keep popping elements out of the data structure,                 */
	/* from most recent element entered, until a <NEW-SCOPE> element is encountered */
	/********************************************************************************/
	public void endScope()
	{
		/**************************************************************************/
		/* Pop elements from the symbol table stack until a SCOPE-BOUNDARY is hit */		
		/**************************************************************************/
		while (!top.name.equals("SCOPE-BOUNDARY"))
		{
			table[top.index] = top.next;
			topIndex = topIndex -1;
			top = top.prevtop;
		}
		/**************************************/
		/* Pop the SCOPE-BOUNDARY sign itself */		
		/**************************************/
		table[top.index] = top.next;
		topIndex = topIndex -1;
		top = top.prevtop;

		/*********************************************/
		/* Print the symbol table after every change */		
		/*********************************************/
		printMe();
	}
	
	public static int n=0;
	
	public void printMe()
	{

		if (!DEBUG) { return; }
		int i=0;
		int j=0;
		String dirname="./output/";
		String filename=String.format("SYMBOL_TABLE_%d_IN_GRAPHVIZ_DOT_FORMAT.txt",n++);

		try
		{
			/*******************************************/
			/* [1] Open Graphviz text file for writing */
			/*******************************************/
			PrintWriter fileWriter = new PrintWriter(dirname+filename);

			/*********************************/
			/* [2] Write Graphviz dot prolog */
			/*********************************/
			fileWriter.print("digraph structs {\n");
			fileWriter.print("rankdir = LR\n");
			fileWriter.print("node [shape=record];\n");

			/*******************************/
			/* [3] Write Hash Table Itself */
			/*******************************/
			fileWriter.print("hashTable [label=\"");
			for (i=0;i<hashArraySize-1;i++) { fileWriter.format("<f%d>\n%d\n|",i,i); }
			fileWriter.format("<f%d>\n%d\n\"];\n",hashArraySize-1,hashArraySize-1);
		
			/****************************************************************************/
			/* [4] Loop over hash table array and print all linked lists per array cell */
			/****************************************************************************/
			for (i=0;i<hashArraySize;i++)
			{
				if (table[i] != null)
				{
					/*****************************************************/
					/* [4a] Print hash table array[i] -> entry(i,0) edge */
					/*****************************************************/
					fileWriter.format("hashTable:f%d -> node_%d_0:f0;\n",i,i);
				}
				j=0;
				for (SymbolTableEntry it = table[i]; it!=null; it=it.next)
				{
					/*******************************/
					/* [4b] Print entry(i,it) node */
					/*******************************/
					fileWriter.format("node_%d_%d ",i,j);
					fileWriter.format("[label=\"<f0>%s|<f1>%s|<f2>prevtop=%d|<f3>next\"];\n",
						it.name,
						it.type.name,
						it.prevtopIndex);

					if (it.next != null)
					{
						/***************************************************/
						/* [4c] Print entry(i,it) -> entry(i,it.next) edge */
						/***************************************************/
						fileWriter.format(
							"node_%d_%d -> node_%d_%d [style=invis,weight=10];\n",
							i,j,i,j+1);
						fileWriter.format(
							"node_%d_%d:f3 -> node_%d_%d:f0;\n",
							i,j,i,j+1);
					}
					j++;
				}
			}
			fileWriter.print("}\n");
			fileWriter.close();
		}
		catch (Exception e)
		{
			e.printStackTrace();
		}		
	}
	
	/**************************************/
	/* USUAL SINGLETON IMPLEMENTATION ... */
	/**************************************/
	private static SymbolTable instance = null;

	/*****************************/
	/* PREVENT INSTANTIATION ... */
	/*****************************/
	protected SymbolTable() {}

	/******************************/
	/* GET SINGLETON INSTANCE ... */
	/******************************/
	public static SymbolTable getInstance()
	{
		if (instance == null)
		{
			/*******************************/
			/* [0] The instance itself ... */
			/*******************************/
			instance = new SymbolTable();

			/*****************************************/
			/* [1] Enter primitive types int, string */
			/*****************************************/
			instance.enterType("int",    TypeInt.getInstance());
			instance.enterType("string", TypeString.getInstance());
			instance.enterType("void",   TypeVoid.getInstance());

			/*************************************/
			/* [2] How should we handle void ??? */
			/*************************************/

			/***************************************/
			/* [3] Enter library function PrintInt */
			/***************************************/
			instance.enterFunction(
				"PrintInt",
				new TypeFunction(
					TypeVoid.getInstance(),
					"PrintInt",
					new TypeList(TypeInt.getInstance(), null)));

			instance.enterFunction(
				"PrintString",
				new TypeFunction(
					TypeVoid.getInstance(),
					"PrintString",
					new TypeList(TypeString.getInstance(), null)));
			
		}
		return instance;
	}
}
