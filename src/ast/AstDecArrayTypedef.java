package ast;

import types.*;
import symboltable.*;

public class AstDecArrayTypedef extends AstDec
{
	/***********************************/
	/* array name = elementType[] ;    */
	/***********************************/
	public String name;
	public AstType elementType;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstDecArrayTypedef(String name, AstType elementType, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		System.out.format("====================== arrayTypedef -> ARRAY ID( %s ) EQ type [ ] SEMICOLON\n", name);

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.name = name;
		this.elementType = elementType;
		this.lineNumber = lineNumber;
	}

	/*********************************************************/
	/* The printing message for an array typedef AST node    */
	/*********************************************************/
	public void printMe()
	{
		System.out.format("AST NODE ARRAY TYPEDEF( %s )\n", name);

		if (elementType != null) elementType.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			String.format("ARRAY\nTYPEDEF\n(%s)", name));

		if (elementType != null) AstGraphviz.getInstance().logEdge(serialNumber,elementType.serialNumber);
	}

	/*****************************************************************/
	/* Semantic check of: array name = elementType[] ;               */
	/*****************************************************************/
	public Type semantMe()
	{
		SymbolTable st = SymbolTable.getInstance();

		/*************************************************************/
		/* [1] The element type must be a previously declared TYPE   */
		/*      and it cannot be void. 							     */
		/*************************************************************/
		Type elem = elementType.semantMe();
		if (elem == TypeVoid.getInstance())
		{
			throw new SemanticException(lineNumber, "array of void");
		}

		/*************************************************************/
		/* [2] The array name must be new in the (global) scope.     */
		/*************************************************************/
		if (st.isDeclaredInCurrentScope(name))
		{
			throw new SemanticException(lineNumber, "name already declared");
		}

		/*************************************************************/
		/* [3] Enter it as a TYPE (not as a variable)	             */
		/*************************************************************/
		st.enterType(name, new TypeArray(name, elem));

		return null;
	}
}
