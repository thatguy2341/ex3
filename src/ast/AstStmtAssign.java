package ast;

import types.*;
import symboltable.*;

public class AstStmtAssign extends AstStmt
{
	/***************/
	/*  var := exp */
	/***************/
	public AstVar var;
	public AstExp exp;

	/*******************/
	/*  CONSTRUCTOR(S) */
	/*******************/
	public AstStmtAssign(AstVar var, AstExp exp, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		System.out.print("====================== stmt -> var ASSIGN exp SEMICOLON\n");

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.var = var;
		this.exp = exp;
		this.lineNumber = lineNumber;
	}

	/*********************************************************/
	/* The printing message for an assign statement AST node */
	/*********************************************************/
	public void printMe()
	{
		/********************************************/
		/* AST NODE TYPE = AST ASSIGNMENT STATEMENT */
		/********************************************/
		System.out.print("AST NODE ASSIGN STMT\n");

		/***********************************/
		/* RECURSIVELY PRINT VAR + EXP ... */
		/***********************************/
		if (var != null) var.printMe();
		if (exp != null) exp.printMe();

		/***************************************/
		/* PRINT Node to AST GRAPHVIZ DOT file */
		/***************************************/
		AstGraphviz.getInstance().logNode(
				serialNumber,
			"ASSIGN\nleft := right\n");
		
		/****************************************/
		/* PRINT Edges to AST GRAPHVIZ DOT file */
		/****************************************/
		AstGraphviz.getInstance().logEdge(serialNumber,var.serialNumber);
		AstGraphviz.getInstance().logEdge(serialNumber,exp.serialNumber);
	}

	private boolean isSubclass(TypeClass sub, TypeClass sup)
	{
		/* Check whether sub is the same class as sup or inherits from it */
		TypeClass curr = sub;
		while (curr != null)
		{
			if (curr == sup)
			{
				return true;
			}
			curr = curr.father;
		}
		return false;
	}

	public Type semantMe()
	{
		/* Validate assignment compatibility between target variable and assigned expression */

		/* [1] Resolve both sides and reject null or void types */
		Type t1 = null;
		Type t2 = null;

		if (var != null) t1 = var.semantMe();
		if (exp != null) t2 = exp.semantMe();

		if (t1 == null || t2 == null)
		{
			throw new SemanticException(lineNumber);
		}
		if (t1 == TypeVoid.getInstance() || t2 == TypeVoid.getInstance())
		{
			throw new SemanticException(lineNumber);
		}

		/* [2] Nil assignment: allowed only when target is a class or an array */
		if (t2 == TypeNil.getInstance())
		{
			if (!t1.isClass() && !t1.isArray())
			{
				throw new SemanticException(lineNumber);
			}
			return null;
		}

		/* [3] Primitive assignment: exact type match required */
		if (t1 == TypeInt.getInstance() || t1 == TypeString.getInstance())
		{
			if (t1 != t2)
			{
				throw new SemanticException(lineNumber);
			}
			return null;
		}

		/* [4] Class assignment: source must be same class or subclass of target */
		if (t1.isClass() && t2.isClass())
		{
			if (!isSubclass((TypeClass) t2, (TypeClass) t1))
			{
				throw new SemanticException(lineNumber);
			}
			return null;
		}

		/* [5] Array assignment: distinguish between 'new T[e]' and an existing array variable */
		if (t1.isArray() && t2.isArray())
		{
			TypeArray a1 = (TypeArray) t1;
			TypeArray a2 = (TypeArray) t2;

			/* New array allocation (name == null): element types must match exactly */
			if (a2.name == null)
			{
				if (a1.elementType != a2.elementType)
				{
					throw new SemanticException(lineNumber);
				}
			}
			/* Existing array variable (name != null): both sides must share the exact same array type */
			else if (t1 != t2)
			{
				throw new SemanticException(lineNumber);
			}
			return null;
		}

		/* Any other type combination is invalid */
		throw new SemanticException(lineNumber);
	}
}
