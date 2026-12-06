package ast;

import types.*;

public class AstExpList extends AstNode
{
	/****************/
	/* DATA MEMBERS */
	/****************/
	public AstExp head;
	public AstExpList tail;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstExpList(AstExp head, AstExpList tail)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		if (tail != null) System.out.print("====================== exps -> exp COMMA exps\n");
		if (tail == null) System.out.print("====================== exps -> exp           \n");

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.head = head;
		this.tail = tail;
		if (head != null) this.lineNumber = head.lineNumber;
	}

	/*******************************************************/
	/* The printing message for an expression list node    */
	/*******************************************************/
	public void printMe()
	{
		System.out.print("AST NODE EXP LIST\n");

		if (head != null) head.printMe();
		if (tail != null) tail.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			"EXP\nLIST\n");

		if (head != null) AstGraphviz.getInstance().logEdge(serialNumber,head.serialNumber);
		if (tail != null) AstGraphviz.getInstance().logEdge(serialNumber,tail.serialNumber);
	}

	public Type semantMe()
	{
		/* Semantically evaluate function/method call arguments into a TypeList */

		/* [0] Resolve the type of the current argument expression */
		Type t = null;
		if (head != null)
		{
			t = head.semantMe();
		}

		/* [1] Reject missing expressions or void arguments */
		if (t == null || t == TypeVoid.getInstance())
		{
			throw new SemanticException(lineNumber);
		}

		/* [2] Recursively resolve remaining arguments in the list */
		TypeList tailTypes = null;
		if (tail != null)
		{
			tailTypes = (TypeList) tail.semantMe();
		}

		/* [3] Return a linked TypeList node representing this argument and the rest */
		return new TypeList(t, tailTypes);
	}
}
