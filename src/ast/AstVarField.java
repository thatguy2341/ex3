package ast;

import types.*;
import symboltable.*;

public class AstVarField extends AstVar
{
	public AstVar var;
	public String fieldName;
	
	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstVarField(AstVar var, String fieldName, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		System.out.format("====================== var -> var DOT ID( %s )\n",fieldName);

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.var = var;
		this.fieldName = fieldName;
		this.lineNumber = lineNumber;
	}

	/*************************************************/
	/* The printing message for a field var AST node */
	/*************************************************/
	public void printMe()
	{
		/*********************************/
		/* AST NODE TYPE = AST FIELD VAR */
		/*********************************/
		System.out.print("AST NODE FIELD VAR\n");

		/**********************************************/
		/* RECURSIVELY PRINT VAR, then FIELD NAME ... */
		/**********************************************/
		if (var != null) var.printMe();
		System.out.format("FIELD NAME( %s )\n",fieldName);

		/***************************************/
		/* PRINT Node to AST GRAPHVIZ DOT file */
		/***************************************/
		AstGraphviz.getInstance().logNode(
				serialNumber,
			String.format("FIELD\nVAR\n...->%s",fieldName));
		
		/****************************************/
		/* PRINT Edges to AST GRAPHVIZ DOT file */
		/****************************************/
		if (var != null) AstGraphviz.getInstance().logEdge(serialNumber,var.serialNumber);
	}

	/*****************************************************************/
	/* Semantic check of: var.fieldName                              */
	/*****************************************************************/
	public Type semantMe()
	{
		/*************************************************************/
		/* [1] var must have a class type                            */
		/*************************************************************/
		Type t = null;
		if (var != null) t = var.semantMe();
		if (t == null || !t.isClass())
		{
			throw new SemanticException(lineNumber);
		}

		/*************************************************************/
		/* [2] fieldName must be a FIELD of that class or one of its */
		/*     superclasses. lookupMember searches the members the   */
		/*     symbol table recorded, a method name here is an error. */
		/*************************************************************/
		SymbolTableEntry e = SymbolTable.getInstance().lookupMember((TypeClass) t, fieldName);
		if (e == null || e.kind != SymbolKind.FIELD)
		{
			throw new SemanticException(lineNumber);
		}

		/*************************************************************/
		/* [3] The result is the field's type                        */
		/*************************************************************/
		return e.type;
	}
}
