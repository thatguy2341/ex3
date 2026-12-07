package types;

public class TypeClass extends Type
{
	/*********************************************************************/
	/* If this class does not extend a father class this should be null  */
	/*********************************************************************/
	public TypeClass father;

	/**************************************************/
	/* Gather up all data members in one place        */
	/* Note that data members coming from the AST are */
	/* packed together with the class methods         */
	/**************************************************/
	public TypeList dataMembers;
	
	/****************/
	/* CTROR(S) ... */
	/****************/
	public TypeClass(TypeClass father, String name, TypeList dataMembers)
	{
		this.name = name;
		this.father = father;
		this.dataMembers = dataMembers;
	}

	@Override
	public boolean isClass()
	{
		return true;
	}

	/*****************************************************************/
	/* true if this class is otherClass or is a child of it  */
	/*****************************************************************/
	public boolean isSubClassOf(TypeClass otherClass)
	{
		TypeClass currentClass = this;
		while (currentClass != null)
		{
			if (currentClass.equals(otherClass))
			{
				return true;
			}
			currentClass = currentClass.father;
		}
		return false;
	}
}
