package ast;

import types.*;
import symboltable.*;

public class AstDecFunc extends AstDec
{
	/*************************************************/
	/* returnType name ( params ) { body }           */
	/* params is null when there are no parameters   */
	/*************************************************/
	public AstType returnType;
	public String name;
	public AstParamList params;
	public AstStmtList body;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstDecFunc(AstType returnType, String name, AstParamList params, AstStmtList body, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		System.out.format("====================== funcDec -> type ID( %s ) ( params ) { stmtList }\n", name);

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.returnType = returnType;
		this.name = name;
		this.params = params;
		this.body = body;
		this.lineNumber = lineNumber;
	}

	/*******************************************************/
	/* The printing message for a function dec AST node    */
	/*******************************************************/
	public void printMe()
	{
		System.out.format("AST NODE FUNC DEC( %s )\n", name);

		if (returnType != null) returnType.printMe();
		if (params     != null) params.printMe();
		if (body       != null) body.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			String.format("FUNC\nDEC\n(%s)", name));

		if (returnType != null) AstGraphviz.getInstance().logEdge(serialNumber,returnType.serialNumber);
		if (params     != null) AstGraphviz.getInstance().logEdge(serialNumber,params.serialNumber);
		if (body       != null) AstGraphviz.getInstance().logEdge(serialNumber,body.serialNumber);
	}

	/*****************************************************************/
	/* Semantic check of: returnType name ( params ) { body }        */
	/*****************************************************************/
	public Type semantMe()
	{
		SymbolTable st = SymbolTable.getInstance();

		/*************************************************************/
		/* [1] Return type: any existing type. void is allowed here  */
		/*     (and only here). Classes and arrays are allowed too   */
		/*************************************************************/
		Type ret = returnType.semantMe();

		/*************************************************************/
		/* [2] Resolve the parameter types and build the TypeList in */
		/*     A parameter can never be void 			             */
		/*************************************************************/
		TypeList paramTypes = null;
		TypeList last = null;
		for (AstParamList it = params; it != null; it = it.tail)
		{
			Type pt = it.head.type.semantMe();
			if (pt == TypeVoid.getInstance())
			{
				throw new SemanticException(it.head.lineNumber, "void parameter");
			}
			TypeList node = new TypeList(pt, null);
			if (last == null) paramTypes = node; // If first node
			else              last.tail  = node;
			last = node;
		}
		// Define function type:
		TypeFunction f = new TypeFunction(ret, name, paramTypes); 

		// Check for overloading:
		if (st.isDeclaredInCurrentScope(name))
		{
			throw new SemanticException(lineNumber, "name already declared in scope");
		}

		// For methods, check for overriding:
		TypeClass cls = st.currentClass();
		if (cls != null)
		{
			SymbolTableEntry inherited = st.lookupInheritedMember(cls, name);
			if (inherited != null &&
				(inherited.kind != SymbolKind.METHOD || !((TypeFunction) inherited.type).equals(f)))
			{
				throw new SemanticException(lineNumber, "illegal override / shadowing");
			}
		}

		// Enter the function in the symbol table, so it can be called recursively:
		st.enterFunction(name, f);

		/*************************************************************/
		/* [3] Open a FUNCTION scope (so currentFunction() works for */
		/*     return checks). Parameters and the top of the body    */
		/*     share this one scope.			                     */
		/*************************************************************/
		st.beginFunctionScope(f);

		TypeList pt = paramTypes;
		for (AstParamList it = params; it != null; it = it.tail, pt = pt.tail)
		{
			if (st.isDeclaredInCurrentScope(it.head.name))
			{
				throw new SemanticException(it.head.lineNumber, "duplicate parameter name");
			}
			st.enterParam(it.head.name, pt.head);
		}

		/*************************************************************/
		/* [7] Semant the body. Return statements check themselves   */
		/*     they are part of an stmtList, which there semantMe    */
		/*	   checks if the return type is correct                  */
		/*************************************************************/
		if (body != null) body.semantMe();

		st.endScope();

		// Return value is irrelavant for functions declarations:
		return null;
	}
}
