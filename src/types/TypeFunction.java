package types;

public class TypeFunction extends Type
{
	/***********************************/
	/* The return type of the function */
	/***********************************/
	public Type returnType;

	/*************************/
	/* types of input params */
	/*************************/
	public TypeList params;
	
	/****************/
	/* CTROR(S) ... */
	/****************/
	public TypeFunction(Type returnType, String name, TypeList params)
	{
		this.name = name;
		this.returnType = returnType;
		this.params = params;
	}

	/*************/
	/* isFunction() */
	/*************/
	public boolean isFunction(){ return true;}


	public boolean equals(Type otherType)
	{
		if (!otherType.isFunction()) return false;
		TypeFunction otherFunc = (TypeFunction)otherType;
		if (!this.returnType.equals(otherFunc.returnType)) return false;
		if (this.params == null && otherFunc.params == null) return true;
		if (this.params == null || otherFunc.params == null) return false;
		if (!this.params.equals(otherFunc.params)) return false;
		return true;
	}
	
}
