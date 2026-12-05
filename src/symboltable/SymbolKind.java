package symboltable;


public enum SymbolKind
{
    TYPE,  //int, string, void, name of the class, name of the array
    GLOBAL_VAR,
    LOCAL_VAR,
    PARAM, //of a function
    FIELD,  //a field of a class
    FUNCTION,
    METHOD;

    public boolean isType() {
        return this == TYPE;
    }

    public boolean isVariable() {
       return this == LOCAL_VAR || this == GLOBAL_VAR || this == PARAM || this == FIELD;
    }

    public boolean isFunction() {
        return this == FUNCTION || this == METHOD;
    }
}
