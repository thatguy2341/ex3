/***********/
/* PACKAGE */
/***********/
package symboltable;

/*******************/
/* PROJECT IMPORTS */
/*******************/
import types.*;

/**********************/
/* SYMBOL TABLE ENTRY */
/**********************/
public class SymbolTableEntry
{
	/*********/
	/* index */
	/*********/
	int index;
	
	/********/
	/* name */
	/********/
	public String name;

	/******************/
	/* TYPE value ... */
	/******************/
	public Type type;

	/*********************************************/
	/* prevtop and next symbol table entries ... */
	/*********************************************/
	public SymbolTableEntry prevtop;
	public SymbolTableEntry next;

	/****************************************************/
	/* The prevtopIndex is just for debug purposes ... */
	/****************************************************/
	public int prevtopIndex;

	/*******************************************************************/
	/* What the name is: TYPE, GLOBAL_VAR, ... (null for SCOPE-BOUNDARY) */
	/*******************************************************************/
	public SymbolKind kind;

	/*******************************************************************/
	/* SCOPE-BOUNDARY markers only: which scope this marker opens,     */
	/* and its owner (TypeFunction for FUNCTION, TypeClass for CLASS)  */
	/*******************************************************************/
	public ScopeKind scopeKind;
	public Type owner;

	
	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public SymbolTableEntry(
		String name,
		Type type,
		int index,
		SymbolTableEntry next,
		SymbolTableEntry prevtop,
		int prevtopIndex,
		SymbolKind kind,
		ScopeKind scopeKind,
		Type owner)
	{
		this.index = index;
		this.name = name;
		this.type = type;
		this.next = next;
		this.prevtop = prevtop;
		this.prevtopIndex = prevtopIndex;
		this.kind = kind;
		this.scopeKind = scopeKind;
		this.owner = owner;
	}


}
