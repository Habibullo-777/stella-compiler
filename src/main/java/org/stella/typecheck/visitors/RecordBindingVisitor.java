package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.ABinding;
import org.syntax.stella.Absyn.ARecordFieldType;
import org.syntax.stella.Absyn.Binding;
import org.syntax.stella.Absyn.Type;

public class RecordBindingVisitor implements Binding.Visitor<ARecordFieldType, TypeCheckContext> {

    @Override
    public ARecordFieldType visit(ABinding p, TypeCheckContext arg) {
        Type exprType = p.expr_.accept(new ExpressionVisitor(), arg);
        return new ARecordFieldType(p.stellaident_, exprType);
    }

}
