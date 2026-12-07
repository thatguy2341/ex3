package ast;

import types.*;
import symboltable.*;


public class AstType extends AstNode
{
	/*****************************************************/
	/* "int", "string", "void", or a class / array name */
	/*****************************************************/
	public String name;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstType(String name, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		System.out.format("====================== type -> %s\n", name);

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.name = name;
		this.lineNumber = lineNumber;
	}

	/*******************************************/
	/* The printing message for a type AST node */
	/*******************************************/
	public void printMe()
	{
		System.out.format("AST NODE TYPE( %s )\n", name);

		AstGraphviz.getInstance().logNode(
				serialNumber,
			String.format("TYPE\n(%s)", name));
	}

	/*****************************************************************/
	/* Resolve a type name (int, string, void, a class, an array).   */
	/* lookupType returns null when the name is undeclared OR is not */
	/* a type (e.g. a variable name), and both are errors.           */
	/* int, string and void are already in the global scope, so no  */
	/* special cases are needed. void is returned like any type:     */
	/* each caller decides whether void is allowed there.            */
	/*****************************************************************/
	public Type semantMe()
	{
		Type t = SymbolTable.getInstance().lookupType(name);
		if (t == null)
		{
			throw new SemanticException(lineNumber, "non existing type");
		}
		return t;
	}
}
