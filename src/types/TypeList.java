package types;

public class TypeList extends Type
{
	/****************/
	/* DATA MEMBERS */
	/****************/
	public Type head;
	public TypeList tail;

	/******************/
	/* CONSTRUCTOR(S) */
	/******************/
	public TypeList(Type head, TypeList tail)
	{
		this.head = head;
		this.tail = tail;
	}

	/*************/
	/* equals() */
	/*************/
	public boolean equals(Type otherType)
	{
		TypeList otherList = (TypeList)otherType;
		if (!this.head.equals(otherList.head)) return false;
		if (this.tail == null && otherList.tail == null) return true;
		if (this.tail == null || otherList.tail == null) return false;
		return this.tail.equals(otherList.tail);
	}

	/*************/
	/* contains() */
	/*************/
	public boolean contains(Type type)
	{
		if (this.head.equals(type)) return true;
		if (this.tail == null) return false;
		return this.tail.contains(type);
	}
}
