package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.NoReturnType;
import org.syntax.stella.Absyn.ReturnType;
import org.syntax.stella.Absyn.SomeReturnType;
import org.syntax.stella.Absyn.Type;

public class ReturnVisitor implements ReturnType.Visitor<Type, TypeCheckContext> {

    @Override
    public Type visit(NoReturnType p, TypeCheckContext arg) {
        return null;
    }

    @Override
    public Type visit(SomeReturnType p, TypeCheckContext arg) {
        return p.type_;
    }
}
