package ast;

import types.*;

public class AstVarSubscript extends AstVar
{
	public AstVar var;
	public AstExp subscript;
	
	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstVarSubscript(AstVar var, AstExp subscript, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		System.out.print("====================== var -> var [ exp ]\n");

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.var = var;
		this.subscript = subscript;
		this.lineNumber = lineNumber;
	}

	/*****************************************************/
	/* The printing message for a subscript var AST node */
	/*****************************************************/
	public void printMe()
	{
		/*************************************/
		/* AST NODE TYPE = AST SUBSCRIPT VAR */
		/*************************************/
		System.out.print("AST NODE SUBSCRIPT VAR\n");

		/****************************************/
		/* RECURSIVELY PRINT VAR + SUBSCRIPT ... */
		/****************************************/
		if (var != null) var.printMe();
		if (subscript != null) subscript.printMe();
		
		/***************************************/
		/* PRINT Node to AST GRAPHVIZ DOT file */
		/***************************************/
		AstGraphviz.getInstance().logNode(
				serialNumber,
			"SUBSCRIPT\nVAR\n...[...]");
		
		/****************************************/
		/* PRINT Edges to AST GRAPHVIZ DOT file */
		/****************************************/
		if (var       != null) AstGraphviz.getInstance().logEdge(serialNumber,var.serialNumber);
		if (subscript != null) AstGraphviz.getInstance().logEdge(serialNumber,subscript.serialNumber);
	}

	public Type semantMe()
	{
		Type t1 = null;
		TypeArray ta = null;
		Type t2 = null;

		/* [1] Recursively semant var */
		if (var != null) t1 = var.semantMe();

		/* [2] Make sure var is an array */
		if (t1 == null || t1.isArray() == false)
		{
			throw new SemanticException(lineNumber);
		}
		else
		{
			ta = (TypeArray) t1;
		}

		/* [3] Make sure subscript is an int */
		if (subscript != null) t2 = subscript.semantMe();
		if (t2 == null || t2 != TypeInt.getInstance())
		{
			throw new SemanticException(lineNumber);
		}

		/* [4] Reject negative constant integer subscript */
		if (subscript instanceof AstExpInt)
		{
			if (((AstExpInt) subscript).value < 0)
			{
				throw new SemanticException(lineNumber);
			}
		}

		/* [5] Return the array element type */
		return ta.elementType;
	}
}
