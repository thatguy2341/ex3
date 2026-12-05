package ast;

import types.*;
import symboltable.*;

public class AstExpBinop extends AstExp
{
	/*************************************************/
	/* Operator codes -- use these in the CUP file,  */
	/* e.g. new AstExpBinop(e1, e2, AstExpBinop.PLUS, line) */
	/*************************************************/
	public static final int PLUS   = 0;
	public static final int MINUS  = 1;
	public static final int TIMES  = 2;
	public static final int DIVIDE = 3;
	public static final int LT     = 4;
	public static final int GT     = 5;
	public static final int EQ     = 6;
	public static final int AND    = 7;
	public static final int OR     = 8;

	public int op;
	public AstExp left;
	public AstExp right;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstExpBinop(AstExp left, AstExp right, int op, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		System.out.print("====================== exp -> exp BINOP exp\n");

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.left = left;
		this.right = right;
		this.op = op;
		this.lineNumber = lineNumber;
	}

	/*********************************/
	/* CONVERT op to a printable sop */
	/*********************************/
	public static String opToString(int op)
	{
		switch (op)
		{
			case PLUS:   return "+";
			case MINUS:  return "-";
			case TIMES:  return "*";
			case DIVIDE: return "/";
			case LT:     return "<";
			case GT:     return ">";
			case EQ:     return "=";
			case AND:    return "and";
			case OR:     return "or";
			default:     return "?";
		}
	}

	/*************************************************/
	/* The printing message for a binop exp AST node */
	/*************************************************/
	public void printMe()
	{
		String sop = opToString(op);

		/*************************************/
		/* AST NODE TYPE = AST BINOP EXP */
		/*************************************/
		System.out.print("AST NODE BINOP EXP\n");

		/**************************************/
		/* RECURSIVELY PRINT left + right ... */
		/**************************************/
		if (left != null) left.printMe();
		if (right != null) right.printMe();

		/***************************************/
		/* PRINT Node to AST GRAPHVIZ DOT file */
		/***************************************/
		AstGraphviz.getInstance().logNode(
				serialNumber,
			String.format("BINOP(%s)",sop));

		/****************************************/
		/* PRINT Edges to AST GRAPHVIZ DOT file */
		/****************************************/
		if (left  != null) AstGraphviz.getInstance().logEdge(serialNumber,left.serialNumber);
		if (right != null) AstGraphviz.getInstance().logEdge(serialNumber,right.serialNumber);
	}

	private boolean isSubclass(TypeClass sub, TypeClass sup)
	{
		/* Check whether sub inherits directly or indirectly from sup */
		for (TypeClass curr = sub; curr != null; curr = curr.father)
		{
			if (curr == sup || (curr.name != null && curr.name.equals(sup.name)))
			{
				return true;
			}
		}
		return false;
	}

	public Type semantMe()
	{
		/* Validate operand types and return the resulting binary expression type */
		Type t1 = null;
		Type t2 = null;
		
		if (left  != null) t1 = left.semantMe();
		if (right != null) t2 = right.semantMe();

		if (t1 == null || t2 == null)
		{
			throw new SemanticException(lineNumber);
		}
		
		/* [1] Addition or string concatenation */
		if (op == PLUS)
		{
			if ((t1 == TypeInt.getInstance()) && (t2 == TypeInt.getInstance()))
			{
				return TypeInt.getInstance();
			}
			if ((t1 == TypeString.getInstance()) && (t2 == TypeString.getInstance()))
			{
				return TypeString.getInstance();
			}
			throw new SemanticException(lineNumber);
		}

		/* [2] Integer arithmetic and relational operators */
		if (op == MINUS || op == TIMES || op == DIVIDE || op == LT || op == GT || op == AND || op == OR)
		{
			if ((t1 != TypeInt.getInstance()) || (t2 != TypeInt.getInstance()))
			{
				throw new SemanticException(lineNumber);
			}
			if (op == DIVIDE && right instanceof AstExpInt)
			{
				/* Reject division by constant zero */
				if (((AstExpInt) right).value == 0)
				{
					throw new SemanticException(lineNumber);
				}
			}
			return TypeInt.getInstance();
		}

		/* [3] Equality comparison */
		if (op == EQ)
		{
			if (t1 == TypeInt.getInstance() && t2 == TypeInt.getInstance())
			{
				return TypeInt.getInstance();
			}
			if (t1 == TypeString.getInstance() && t2 == TypeString.getInstance())
			{
				return TypeInt.getInstance();
			}
			/* Allow nil comparison only with classes, arrays, or nil */
			if (t1 == TypeNil.getInstance())
			{
				if (t2 == TypeNil.getInstance() || t2.isClass() || t2.isArray())
				{
					return TypeInt.getInstance();
				}
				throw new SemanticException(lineNumber);
			}
			if (t2 == TypeNil.getInstance())
			{
				if (t1.isClass() || t1.isArray())
				{
					return TypeInt.getInstance();
				}
				throw new SemanticException(lineNumber);
			}
			/* Allow class comparison when one class derives from the other */
			if (t1.isClass() && t2.isClass())
			{
				TypeClass c1 = (TypeClass) t1;
				TypeClass c2 = (TypeClass) t2;
				if (isSubclass(c1, c2) || isSubclass(c2, c1))
				{
					return TypeInt.getInstance();
				}
				throw new SemanticException(lineNumber);
			}
			/* Allow array comparison only for the exact same array type */
			if (t1.isArray() && t2.isArray())
			{
				if (t1 == t2)
				{
					return TypeInt.getInstance();
				}
				throw new SemanticException(lineNumber);
			}
			throw new SemanticException(lineNumber);
		}
		
		throw new SemanticException(lineNumber);
	}
}
