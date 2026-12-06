package ast;

import types.*;
import symboltable.*;

public class AstStmtWhile extends AstStmt
{
	public AstExp cond;
	public AstStmtList body;

	/*******************/
	/*  CONSTRUCTOR(S) */
	/*******************/
	public AstStmtWhile(AstExp cond, AstStmtList body, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		System.out.print("====================== stmt -> WHILE ( exp ) { stmtList }\n");

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.cond = cond;
		this.body = body;
		this.lineNumber = lineNumber;
	}

	/******************************************************/
	/* The printing message for a while statement AST node */
	/******************************************************/
	public void printMe()
	{
		System.out.print("AST NODE WHILE STMT\n");

		if (cond != null) cond.printMe();
		if (body != null) body.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			"WHILE (left)\nDO right");

		if (cond != null) AstGraphviz.getInstance().logEdge(serialNumber,cond.serialNumber);
		if (body != null) AstGraphviz.getInstance().logEdge(serialNumber,body.serialNumber);
	}

	public Type semantMe()
	{
		/* [0] Semant the Condition */
		if (cond == null || cond.semantMe() != TypeInt.getInstance())
		{
			throw new SemanticException(lineNumber);
		}

		/* [1] Begin While Scope */
		SymbolTable.getInstance().beginScope();
		/* [2] Semant While Body */
		if (body != null)
		{
			body.semantMe();
		}
		/* [3] End While Scope */
		SymbolTable.getInstance().endScope();

		/* [4] Return value is irrelevant for 'while' statement */
		return null;	
	}
}
