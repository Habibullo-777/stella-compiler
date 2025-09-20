package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.Type;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class TypeCheckContext {

    public final Map<String, Type> variables;
    public Type exceptionType;
    public final Set<String> extensions;

    public TypeCheckContext(Map<String, Type> variables, Type exceptionType, Set<String> extensions) {
        this.variables = variables;
        this.exceptionType = exceptionType;
        this.extensions = extensions;
    }

    public TypeCheckContext clone() {
        return new TypeCheckContext(new HashMap<>(variables), this.exceptionType, extensions);
    }
}