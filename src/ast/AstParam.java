package ast;

import types.*;
import symboltable.*;

public class AstParam extends AstNode
{
	/*****************************/
	/* a single function param:  */
	/* type name                 */
	/*****************************/
	public AstType type;
	public String name;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstParam(AstType type, String name, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		System.out.format("====================== param -> type ID( %s )\n", name);

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.type = type;
		this.name = name;
		this.lineNumber = lineNumber;
	}

	/************************************************/
	/* The printing message for a param AST node    */
	/************************************************/
	public void printMe()
	{
		System.out.format("AST NODE PARAM( %s )\n", name);

		if (type != null) type.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			String.format("PARAM\n(%s)", name));

		if (type != null) AstGraphviz.getInstance().logEdge(serialNumber,type.serialNumber);
	}

	public Type semantMe()
	{
		Type t = SymbolTable.getInstance().find(type.name);
		if (t == null)
		{
			/**************************/
			/* ERROR: undeclared type */
			/**************************/
			throw new SemanticException(lineNumber, "undeclared type");
		}
		else
		{
			/*******************************************************/
			/* Enter var with name=name and type=t to symbol table */
			/*******************************************************/
			SymbolTable.getInstance().enter(name,t);
		}

		/****************************/
		/* return (existing) type t */
		/****************************/
		return t;
	}	
}
