package ast;

import types.*;
import symboltable.*;

public class AstDecVar extends AstDec
{
	/*****************************************/
	/* type name [:= initValue] ;            */
	/* initValue may be null, an exp, or an  */
	/* AstExpNew (for "new T" / "new T[e]")  */
	/*****************************************/
	public AstType type;
	public String name;
	public AstExp initValue;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstDecVar(AstType type, String name, AstExp initValue, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		if (initValue == null) System.out.format("====================== varDec -> type ID( %s ) SEMICOLON\n", name);
		if (initValue != null) System.out.format("====================== varDec -> type ID( %s ) ASSIGN exp SEMICOLON\n", name);

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.type = type;
		this.name = name;
		this.initValue = initValue;
		this.lineNumber = lineNumber;
	}

	/***************************************************/
	/* The printing message for a var dec AST node     */
	/***************************************************/
	public void printMe()
	{
		System.out.format("AST NODE VAR DEC( %s )\n", name);

		if (type      != null) type.printMe();
		if (initValue != null) initValue.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			String.format("VAR\nDEC\n(%s)", name));

		if (type      != null) AstGraphviz.getInstance().logEdge(serialNumber,type.serialNumber);
		if (initValue != null) AstGraphviz.getInstance().logEdge(serialNumber,initValue.serialNumber);
	}

	/*****************************************************************/
	/* Semantic check of: type name; || type name = initValue;       */
	/*****************************************************************/
	public Type semantMe()
	{
		SymbolTable st = SymbolTable.getInstance();

		/*************************************************************/
		/* [1] Type for variable cannot be void 				    */
		/*************************************************************/
		Type t = type.semantMe();
		if (t == TypeVoid.getInstance())
		{
			throw new SemanticException(lineNumber, "variable of type void");
		}

		/*************************************************************/
		/* [2] The name must be new in the CURRENT scope only.    */
		/*************************************************************/
		if (st.isDeclaredInCurrentScope(name))
		{
			throw new SemanticException(lineNumber, "variable already exists in scope");
		}

		/*************************************************************/
		/* [3] A FIELD (directly in a class body, not inside one of  */
		/*     its methods) may not reuse the name of an inherited   */
		/*     field or method. 									 */
		/*************************************************************/
		TypeClass cls = st.currentClass();
		if (cls != null && st.currentFunction() == null && /*  == If we are in a class body, not inside a method: */
			st.lookupInheritedMember(cls, name) != null)
		{
			throw new SemanticException(lineNumber, "field shadows an inherited member");
		}

		/***************************************************************/
		/* [4] The initial value must be assignable to the type. It is */
		/*      checked BEFORE the name is declared into symbol table  */
		/***************************************************************/
		if (initValue != null)
		{
			Type initType = initValue.semantMe();
			if (initType == null || !initType.isTypeOf(t))
			{
				throw new SemanticException(lineNumber, "variable initialization type mismatch");
			}
		}

		/*************************************************************/
		/* [5] Enter the name. enterVariable picks the right kind by */
		/*     itself: GLOBAL_VAR / FIELD / LOCAL_VAR.               */
		/*************************************************************/
		st.enterVariable(name, t);

		/************************************************************/
		/* [6] Return value is irrelevant for variable declarations */
		/************************************************************/
		return null;
	}
}
