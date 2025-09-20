package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.Decl;
import org.syntax.stella.Absyn.DeclExceptionType;
import org.syntax.stella.Absyn.DeclExceptionVariant;
import org.syntax.stella.Absyn.DeclFun;
import org.syntax.stella.Absyn.DeclFunGeneric;
import org.syntax.stella.Absyn.DeclTypeAlias;
import org.syntax.stella.Absyn.ParamDecl;
import org.syntax.stella.Absyn.Type;

public class DeclVisitor implements Decl.Visitor<Void, TypeCheckContext> {

    @Override
    public Void visit(DeclFun p, TypeCheckContext arg) {
        TypeCheckContext context = arg.clone();

        for (ParamDecl paramDecl : p.listparamdecl_) {
            paramDecl.accept(new ParamDeclarationVisitor(), context);
        }

        Type exprType = p.expr_.accept(new ExpressionVisitor(), context);
        Type returnType = p.returntype_.accept(new ReturnVisitor(), context);

        Utils.inferType(returnType, exprType, context);

        return null;
    }

    @Override
    public Void visit(DeclFunGeneric p, TypeCheckContext arg) {
        return null;
    }

    @Override
    public Void visit(DeclTypeAlias p, TypeCheckContext arg) {
        return null;
    }

    @Override
    public Void visit(DeclExceptionType p, TypeCheckContext arg) {
        arg.exceptionType = p.type_;
        return null;
    }

    @Override
    public Void visit(DeclExceptionVariant p, TypeCheckContext arg) {
        return null;
    }
}