package ast;

import types.*;
import symboltable.*;

public class AstStmtReturn extends AstStmt
{
	/*************************************/
	/* return [exp] ;  (exp may be null) */
	/*************************************/
	public AstExp exp;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstStmtReturn(AstExp exp, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		if (exp == null) System.out.print("====================== stmt -> RETURN SEMICOLON\n");
		if (exp != null) System.out.print("====================== stmt -> RETURN exp SEMICOLON\n");

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.exp = exp;
		this.lineNumber = lineNumber;
	}

	/*********************************************************/
	/* The printing message for a return statement AST node  */
	/*********************************************************/
	public void printMe()
	{
		System.out.print("AST NODE RETURN STMT\n");

		if (exp != null) exp.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			"RETURN");

		if (exp != null) AstGraphviz.getInstance().logEdge(serialNumber,exp.serialNumber);
	}

	/*****************************************************************/
	/* Semantic check of: return [exp] ;                             */
	/* Each return checks itself against the function it is in, so  */
	/* returns nested inside if / while are checked too, and errors  */
	/* report the return's own line.		                        */
	/*****************************************************************/
	public Type semantMe()
	{
		/*************************************************************/
		/* [1] The enclosing function (set by beginFunctionScope in  */
		/*     AstDecFunc). The grammar only allows return inside a  */
		/*     function, so null should never happen.                */
		/*************************************************************/
		TypeFunction f = SymbolTable.getInstance().currentFunction();
		if (f == null)
		{
			throw new SemanticException(lineNumber, "return outside of a function");
		}
		boolean isVoid = (f.returnType == TypeVoid.getInstance());

		/*************************************************************/
		/* [2] "return;" is legal only in a void function.           */
		/*************************************************************/
		if (exp == null)
		{
			if (!isVoid)
			{
				throw new SemanticException(lineNumber, "missing return value");
			}
			return null;
		}

		/*************************************************************/
		/* [3] "return exp;" is illegal in a void function, and in   */
		/*     any other function exp must align with f.returnType   */
		/*************************************************************/
		if (isVoid)
		{
			throw new SemanticException(lineNumber, "void function returns a value");
		}
		Type t = exp.semantMe();
		if (t == null || !t.isTypeOf(f.returnType))
		{
			throw new SemanticException(lineNumber, "return type mismatch");
		}
		return null;
	}
}
