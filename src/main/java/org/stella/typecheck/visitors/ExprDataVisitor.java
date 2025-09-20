package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.ExprData;
import org.syntax.stella.Absyn.NoExprData;
import org.syntax.stella.Absyn.SomeExprData;
import org.syntax.stella.Absyn.Type;
import org.syntax.stella.Absyn.TypeBottom;

public class ExprDataVisitor implements ExprData.Visitor<Type, TypeCheckContext> {

    @Override
    public Type visit(NoExprData p, TypeCheckContext arg) {
        return new TypeBottom();
    }

    @Override
    public Type visit(SomeExprData p, TypeCheckContext arg) {
        return p.expr_.accept(new ExpressionVisitor(), arg);
    }

}
