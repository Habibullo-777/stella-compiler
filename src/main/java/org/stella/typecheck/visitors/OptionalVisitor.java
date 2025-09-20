package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.NoTyping;
import org.syntax.stella.Absyn.OptionalTyping;
import org.syntax.stella.Absyn.SomeTyping;
import org.syntax.stella.Absyn.Type;
import org.syntax.stella.Absyn.TypeBottom;

public class OptionalVisitor implements OptionalTyping.Visitor<Type, Void> {

    @Override
    public Type visit(NoTyping p, Void arg) {
        return new TypeBottom();
    }

    @Override
    public Type visit(SomeTyping p, Void arg) {
        return p.type_;
    }

}
