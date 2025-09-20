package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.Decl;
import org.syntax.stella.Absyn.DeclExceptionType;
import org.syntax.stella.Absyn.DeclExceptionVariant;
import org.syntax.stella.Absyn.DeclFun;
import org.syntax.stella.Absyn.DeclFunGeneric;
import org.syntax.stella.Absyn.DeclTypeAlias;
import org.syntax.stella.Absyn.ListType;
import org.syntax.stella.Absyn.ParamDecl;
import org.syntax.stella.Absyn.TypeFun;

public class DeclarationVisitor implements Decl.Visitor<Void, TypeCheckContext> {

  @Override
  public Void visit(DeclFun p, TypeCheckContext arg) {
    // System.out.println("DeclFun context filling");
    ListType listType = new ListType();
    for (ParamDecl paramDecl : p.listparamdecl_) {
      paramDecl.accept(new ListParamDeclarationVisitor(), listType);
    }

    // maybe here we should separate context into simple variables and functions
    TypeFun typeFun = new TypeFun(listType, p.returntype_.accept(new ReturnVisitor(), arg));

    arg.variables.put(p.stellaident_, typeFun);
    return null;
  }

  @Override
  public Void visit(DeclFunGeneric p, TypeCheckContext arg) {

    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }

  @Override
  public Void visit(DeclTypeAlias p, TypeCheckContext arg) {

    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }

  @Override
  public Void visit(DeclExceptionType p, TypeCheckContext arg) {
    arg.exceptionType = p.type_;
    return null;
  }

  @Override
  public Void visit(DeclExceptionVariant p, TypeCheckContext arg) {

    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }
}