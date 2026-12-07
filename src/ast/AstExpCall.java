package ast;

import types.*;
import symboltable.*;

public class AstExpCall extends AstExp
{
	/*****************************************************/
	/* [object .] funcName ( args )                      */
	/* object is null for a plain call f(...)            */
	/* args is null when there are no arguments          */
	/*****************************************************/
	public AstVar object;
	public String funcName;
	public AstExpList args;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstExpCall(AstVar object, String funcName, AstExpList args, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		if (object == null) System.out.format("====================== callExp -> ID( %s ) ( exps )\n", funcName);
		if (object != null) System.out.format("====================== callExp -> var DOT ID( %s ) ( exps )\n", funcName);

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.object = object;
		this.funcName = funcName;
		this.args = args;
		this.lineNumber = lineNumber;
	}

	/*************************************************/
	/* The printing message for a call exp AST node  */
	/*************************************************/
	public void printMe()
	{
		System.out.format("AST NODE CALL( %s )\n", funcName);

		if (object != null) object.printMe();
		if (args   != null) args.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			object == null ?
				String.format("CALL\n%s(...)", funcName) :
				String.format("CALL\n...%s(...)", "." + funcName));

		if (object != null) AstGraphviz.getInstance().logEdge(serialNumber,object.serialNumber);
		if (args   != null) AstGraphviz.getInstance().logEdge(serialNumber,args.serialNumber);
	}

	/* Validate function/method call, check arguments, and return its returnType */
	public Type semantMe()
	{
		TypeFunction funcType = null;

		/* [1] Resolve function from symbol table (f(...)) or method from class hierarchy (obj.f(...)) */
		if (object == null)
		{
			Type t = SymbolTable.getInstance().find(funcName);
			if (!(t instanceof TypeFunction))
			{
				throw new SemanticException(lineNumber);
			}
			funcType = (TypeFunction) t;
		}
		else
		{
			Type objType = object.semantMe();
			if (objType == null || !objType.isClass())
			{
				throw new SemanticException(lineNumber);
			}

			Type memberType = findMemberInClass((TypeClass) objType, funcName);
			if (!(memberType instanceof TypeFunction))
			{
				throw new SemanticException(lineNumber);
			}
			funcType = (TypeFunction) memberType;
		}

		/* [2] Evaluate passed argument expressions into a TypeList */
		TypeList argTypes = null;
		if (args != null)
		{
			argTypes = (TypeList) args.semantMe();
		}

		/* [3] Compare formal parameters (paramIt) against argument types (argIt) and AST nodes (argNodeIt) in parallel.
		 *     argNodeIt is tracked to distinguish fresh array allocations (new T[e]) from existing array variables. */
		TypeList paramIt = funcType.params;
		TypeList argIt = argTypes;
		AstExpList argNodeIt = args;

		while (paramIt != null && argIt != null)
		{
			boolean isNewArray = (argNodeIt != null && argNodeIt.head instanceof AstExpNew);
			if (!isArgCompatible(paramIt.head, argIt.head, isNewArray))
			{
				throw new SemanticException(lineNumber);
			}
			paramIt = paramIt.tail;
			argIt = argIt.tail;
			if (argNodeIt != null) argNodeIt = argNodeIt.tail;
		}

		/* Reject mismatched argument counts */
		if (paramIt != null || argIt != null)
		{
			throw new SemanticException(lineNumber);
		}

		/* [4] Return the function's declared return type */
		return funcType.returnType;
	}

	/* Look up memberName in classType and climb up its father chain.
	 * Uses the symbol table's member records (lookupMember searches the superclasses too),
	 * because TypeClass.dataMembers is no longer filled by AstDecClass.
	 * Only a METHOD counts: calling a field name as v.f(...) is an error (null is returned). */
	private Type findMemberInClass(TypeClass classType, String memberName)
	{
		SymbolTableEntry e = SymbolTable.getInstance().lookupMember(classType, memberName);
		if (e == null || e.kind != SymbolKind.METHOD)
		{
			return null;
		}
		return e.type;
	}

	/* Check whether an argument of type argType can be passed into paramType */
	private boolean isArgCompatible(Type paramType, Type argType, boolean isNewArray)
	{
		if (paramType == null || argType == null || argType == TypeVoid.getInstance())
		{
			return false;
		}

		/* nil is allowed only for class or array parameters */
		if (argType == TypeNil.getInstance())
		{
			return paramType.isClass() || paramType.isArray();
		}

		/* Class parameters accept the same class or any derived subclass */
		if (paramType.isClass())
		{
			return argType.isClass() && isSubclass((TypeClass) argType, (TypeClass) paramType);
		}

		/* Array parameters accept fresh allocations (new T[e]) by element type, or existing arrays by exact type */
		if (paramType.isArray())
		{
			if (!argType.isArray())
			{
				return false;
			}
			if (isNewArray)
			{
				/* TypeArray's field is called elementType (".type" did not compile) */
				return ((TypeArray) paramType).elementType == ((TypeArray) argType).elementType;
			}
			return paramType == argType ||
				(paramType.name != null && paramType.name.equals(argType.name));
		}

		/* Primitive types (int, string) require exact type equality */
		return paramType == argType;
	}

	/* Return true if sub is identical to sup or inherits from it */
	private boolean isSubclass(TypeClass sub, TypeClass sup)
	{
		for (TypeClass curr = sub; curr != null; curr = curr.father)
		{
			if (curr == sup)
			{
				return true;
			}
		}
		return false;
	}
}
