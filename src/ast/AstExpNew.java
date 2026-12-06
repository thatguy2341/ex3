package ast;

import types.*;

public class AstExpNew extends AstExp
{
	/**********************************************/
	/* new type          (size == null)           */
	/* new type [ size ] (array allocation)       */
	/**********************************************/
	public AstType type;
	public AstExp size;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstExpNew(AstType type, AstExp size, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		if (size == null) System.out.print("====================== newExp -> NEW type\n");
		if (size != null) System.out.print("====================== newExp -> NEW type [ exp ]\n");

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.type = type;
		this.size = size;
		this.lineNumber = lineNumber;
	}

	/************************************************/
	/* The printing message for a new exp AST node  */
	/************************************************/
	public void printMe()
	{
		System.out.print("AST NODE NEW EXP\n");

		if (type != null) type.printMe();
		if (size != null) size.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			size == null ? "NEW" : "NEW\n...[...]");

		if (type != null) AstGraphviz.getInstance().logEdge(serialNumber,type.serialNumber);
		if (size != null) AstGraphviz.getInstance().logEdge(serialNumber,size.serialNumber);
	}

	public Type semantMe()
	{
		/* Validate type allocation (new T or new T[size]) and return the allocated type */
		
		/* [1] Resolve base type and ensure it is valid and non-void */
		Type t = null;
		if (this.type != null)
		{
			t = this.type.semantMe();
		}
		if (t == null || t == TypeVoid.getInstance())
		{
			throw new SemanticException(lineNumber);
		}

		/* [2] Class instantiation: new T (must be a class type) */
		if (this.size == null)
		{
			if (!t.isClass())
			{
				throw new SemanticException(lineNumber);
			}
			return t;
		}

		/* [3] Array allocation: new T[size] (size must be int and > 0 if constant) */
		Type sizeType = this.size.semantMe();
		if (sizeType != TypeInt.getInstance())
		{
			throw new SemanticException(lineNumber);
		}
		if (this.size instanceof AstExpInt && ((AstExpInt) this.size).value <= 0)
		{
			throw new SemanticException(lineNumber);
		}

		return new TypeArray(null, t);
	}
}
