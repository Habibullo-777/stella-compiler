package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.AParamDecl;
import org.syntax.stella.Absyn.ParamDecl;

public class ParamDeclarationVisitor implements ParamDecl.Visitor<Void, TypeCheckContext> {

    @Override
    public Void visit(AParamDecl p, TypeCheckContext arg) {
        arg.variables.put(p.stellaident_, p.type_);
        return null;
    }

}
