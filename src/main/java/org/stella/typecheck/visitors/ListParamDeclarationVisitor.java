package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.AParamDecl;
import org.syntax.stella.Absyn.ListType;
import org.syntax.stella.Absyn.ParamDecl;

public class ListParamDeclarationVisitor implements ParamDecl.Visitor<Void, ListType> {

    @Override
    public Void visit(AParamDecl p, ListType arg) {
        arg.add(p.type_);
        return null;
    }

}
