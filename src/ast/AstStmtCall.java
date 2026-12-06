package ast;

import types.*;

public class AstStmtCall extends AstStmt
{
	/******************************/
	/* callExp ;  (used as stmt)  */
	/******************************/
	public AstExpCall call;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstStmtCall(AstExpCall call, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		System.out.print("====================== stmt -> callExp SEMICOLON\n");

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.call = call;
		this.lineNumber = lineNumber;
	}

	/*******************************************************/
	/* The printing message for a call statement AST node  */
	/*******************************************************/
	public void printMe()
	{
		System.out.print("AST NODE CALL STMT\n");

		if (call != null) call.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			"STMT\nCALL");

		if (call != null) AstGraphviz.getInstance().logEdge(serialNumber,call.serialNumber);
	}

	/* Validate the underlying function/method call; statements have no return type */
	public Type semantMe()
	{
		if (call == null)
		{
			throw new SemanticException(lineNumber);
		}

		call.semantMe();
		return null;
	}
}
