package ast;

import types.*;
import symboltable.*;

public class AstDecClass extends AstDec
{
	/******************************************************/
	/* class name [extends parentName] { fields }         */
	/* parentName is null when there is no EXTENDS        */
	/* fields contains AstDecVar / AstDecFunc nodes       */
	/******************************************************/
	public String name;
	public String parentName;
	public AstDecList fields;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public AstDecClass(String name, String parentName, AstDecList fields, int lineNumber)
	{
		/******************************/
		/* SET A UNIQUE SERIAL NUMBER */
		/******************************/
		serialNumber = AstNodeSerialNumber.getFresh();

		/***************************************/
		/* PRINT CORRESPONDING DERIVATION RULE */
		/***************************************/
		if (parentName == null) System.out.format("====================== classDec -> CLASS ID( %s ) { cFields }\n", name);
		if (parentName != null) System.out.format("====================== classDec -> CLASS ID( %s ) EXTENDS ID( %s ) { cFields }\n", name, parentName);

		/*******************************/
		/* COPY INPUT DATA MEMBERS ... */
		/*******************************/
		this.name = name;
		this.parentName = parentName;
		this.fields = fields;
		this.lineNumber = lineNumber;
	}

	/****************************************************/
	/* The printing message for a class dec AST node    */
	/****************************************************/
	public void printMe()
	{
		System.out.format("AST NODE CLASS DEC( %s )\n", name);

		if (this.fields != null) this.fields.printMe();

		AstGraphviz.getInstance().logNode(
				serialNumber,
			parentName == null ?
				String.format("CLASS\nDEC\n(%s)", name) :
				String.format("CLASS\nDEC\n(%s extends %s)", name, parentName));

		if (this.fields != null) AstGraphviz.getInstance().logEdge(serialNumber,this.fields.serialNumber);
	}

	/*****************************************************************/
	/* Semantic check of: class name [extends parentName] { fields } */
	/* Spec 2.1, 2.2, 2.7 + Symbol_Table_Guide section 4             */
	/*****************************************************************/
	public Type semantMe()
	{
		SymbolTable st = SymbolTable.getInstance();

		/**************************************************************/
		/* [1] Resolve the father BEFORE entering our own name, so    */
		/*     "class A extends A" is an error. (A isn't defined yet) */
		/**************************************************************/
		TypeClass father = null;
		if (parentName != null)
		{
			Type p = st.lookupType(parentName);
			if (p == null || !p.isClass())
			{
				throw new SemanticException(lineNumber, "non existing parent class");
			}
			father = (TypeClass) p;
		}

		/*************************************************************/
		/* [2] All identifiers share one namespace, so the class     */
		/*     name must not already be declared as something else   */
		/*************************************************************/
		if (st.isDeclaredInCurrentScope(name))
		{
			throw new SemanticException(lineNumber, "name already declared");
		}

		/***************************************************************/
		/* [3] Enter the class as a TYPE in the global scope BEFORE    */
		/*     its body, so members can use it. dataMembers stays null */
		/*     on purpose: the symbol table records members itself     */
		/*     (lookupMember).                                         */
		/***************************************************************/
		TypeClass c = new TypeClass(father, name, null);
		st.enterType(name, c);

		/*************************************************************/
		/* [4] Semant the body inside a CLASS scope (not a plain     */
		/*     block scope). This is what makes currentClass() work  */
		/*     and makes the table remember each field/method as a   */
		/*     member of c. Every member checks itself (duplicates,  */
		/*     shadowing, overriding) in AstDecVar / AstDecFunc, in  */
		/*     declaration order, so an error reports the member's   */
		/*     own line.										     */
		/*************************************************************/
		st.beginClassScope(c);
		if (fields != null) fields.semantMe();
		st.endScope();

		// Return value is irrelevant for class declarations:
		return null;
	}
}
