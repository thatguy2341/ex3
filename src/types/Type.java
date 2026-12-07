package types;

public abstract class Type
{
	/******************************/
	/*  Every type has a name ... */
	/******************************/
	public String name;

	/*************/
	/* isClass() */
	/*************/
	public boolean isClass(){ return false;}

	/*************/
	/* isArray() */
	/*************/
	public boolean isArray(){ return false;}


	/*************/
	/* isFunction() */
	/*************/
	public boolean isFunction(){ return false;}

	/*****************************************************************/
	/* equals(): same type, compared by name (every class, array and */
	/* primitive has a unique global name).                          */
	/* A type with no name (the result of "new T[n]", see TypeArray) */
	/* is only equal to itself               						 */
	/*****************************************************************/
	public boolean equals(Type otherType)
	{
		if (otherType == null) return false;
		if (this.name == null || otherType.name == null) return this == otherType;
		return this.name.equals(otherType.name);
	}

	/*************/
	/* isPrimitive() */
	/*************/
	public boolean isPrimitive()
	{
		return this.name.equals("int") || this.name.equals("string") || this.name.equals("void");
	}

	/*****************************************************************/
	/* isTypeOf(): can a value of type "this" be stored where a      */
	/* value of type otherType is expected? 	                     */
	/*****************************************************************/
	public boolean isTypeOf(Type otherType)
	{
		if (otherType == null) return false;

		/*************************************************************/
		/* [1] nil fits only class and array types, not string!    */
		/*************************************************************/
		if (this == TypeNil.getInstance())
		{
			return otherType.isClass() || otherType.isArray();
		}

		/*************************************************************/
		/* [2] "new T[n]" (an array type with no name, made by       */
		/*     AstExpNew) fits any array type defined over exactly   */
		/*     T. Subclass element types are not allowed.			 */
		/*************************************************************/
		if (this.isArray() && this.name == null)
		{
			return otherType.isArray() &&
				((TypeArray) this).elementType.equals(((TypeArray) otherType).elementType);
		}

		/*************************************************************/
		/* [3] Exactly the same type: 							   */
		/*************************************************************/
		if (this.equals(otherType)) return true;

		/*************************************************************/
		/* [4] Casting with classes types:     */
		/*************************************************************/
		if (this.isClass() && otherType.isClass())
		{
			return ((TypeClass) this).isSubClassOf((TypeClass) otherType);
		}
		return false;
	}
}
