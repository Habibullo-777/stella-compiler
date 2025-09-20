package org.stella.typecheck.visitors;

import java.util.HashMap;
import java.util.Map;

import org.syntax.stella.Absyn.APatternBinding;
import org.syntax.stella.Absyn.ARecordFieldType;
import org.syntax.stella.Absyn.AVariantFieldType;
import org.syntax.stella.Absyn.Abstraction;
import org.syntax.stella.Absyn.Add;
import org.syntax.stella.Absyn.Application;
import org.syntax.stella.Absyn.Assign;
import org.syntax.stella.Absyn.Binding;
import org.syntax.stella.Absyn.ConsList;
import org.syntax.stella.Absyn.ConstFalse;
import org.syntax.stella.Absyn.ConstInt;
import org.syntax.stella.Absyn.ConstMemory;
import org.syntax.stella.Absyn.ConstTrue;
import org.syntax.stella.Absyn.ConstUnit;
import org.syntax.stella.Absyn.Deref;
import org.syntax.stella.Absyn.Divide;
import org.syntax.stella.Absyn.DotRecord;
import org.syntax.stella.Absyn.DotTuple;
import org.syntax.stella.Absyn.Equal;
import org.syntax.stella.Absyn.Expr;
import org.syntax.stella.Absyn.Fix;
import org.syntax.stella.Absyn.Fold;
import org.syntax.stella.Absyn.GreaterThan;
import org.syntax.stella.Absyn.GreaterThanOrEqual;
import org.syntax.stella.Absyn.Head;
import org.syntax.stella.Absyn.If;
import org.syntax.stella.Absyn.Inl;
import org.syntax.stella.Absyn.Inr;
import org.syntax.stella.Absyn.IsEmpty;
import org.syntax.stella.Absyn.IsZero;
import org.syntax.stella.Absyn.LessThan;
import org.syntax.stella.Absyn.LessThanOrEqual;
import org.syntax.stella.Absyn.Let;
import org.syntax.stella.Absyn.LetRec;
import org.syntax.stella.Absyn.List;
import org.syntax.stella.Absyn.ListExpr;
import org.syntax.stella.Absyn.ListRecordFieldType;
import org.syntax.stella.Absyn.ListType;
import org.syntax.stella.Absyn.ListVariantFieldType;
import org.syntax.stella.Absyn.LogicAnd;
import org.syntax.stella.Absyn.LogicNot;
import org.syntax.stella.Absyn.LogicOr;
import org.syntax.stella.Absyn.Match;
import org.syntax.stella.Absyn.Multiply;
import org.syntax.stella.Absyn.NatRec;
import org.syntax.stella.Absyn.NotEqual;
import org.syntax.stella.Absyn.OptionalTyping;
import org.syntax.stella.Absyn.Panic;
import org.syntax.stella.Absyn.Pattern;
import org.syntax.stella.Absyn.PatternBinding;
import org.syntax.stella.Absyn.PatternInl;
import org.syntax.stella.Absyn.PatternInr;
import org.syntax.stella.Absyn.PatternVar;
import org.syntax.stella.Absyn.Pred;
import org.syntax.stella.Absyn.Record;
import org.syntax.stella.Absyn.Ref;
import org.syntax.stella.Absyn.Sequence;
import org.syntax.stella.Absyn.SomeTyping;
import org.syntax.stella.Absyn.Subtract;
import org.syntax.stella.Absyn.Succ;
import org.syntax.stella.Absyn.Tail;
import org.syntax.stella.Absyn.Throw;
import org.syntax.stella.Absyn.TryCastAs;
import org.syntax.stella.Absyn.TryCatch;
import org.syntax.stella.Absyn.TryWith;
import org.syntax.stella.Absyn.Tuple;
import org.syntax.stella.Absyn.Type;
import org.syntax.stella.Absyn.TypeAbstraction;
import org.syntax.stella.Absyn.TypeApplication;
import org.syntax.stella.Absyn.TypeAsc;
import org.syntax.stella.Absyn.TypeBool;
import org.syntax.stella.Absyn.TypeBottom;
import org.syntax.stella.Absyn.TypeCast;
import org.syntax.stella.Absyn.TypeFun;
import org.syntax.stella.Absyn.TypeList;
import org.syntax.stella.Absyn.TypeNat;
import org.syntax.stella.Absyn.TypeRecord;
import org.syntax.stella.Absyn.TypeRef;
import org.syntax.stella.Absyn.TypeSum;
import org.syntax.stella.Absyn.TypeTuple;
import org.syntax.stella.Absyn.TypeUnit;
import org.syntax.stella.Absyn.TypeVar;
import org.syntax.stella.Absyn.TypeVariant;
import org.syntax.stella.Absyn.Unfold;
import org.syntax.stella.Absyn.Var;
import org.syntax.stella.Absyn.Variant;

public class ExpressionVisitor implements Expr.Visitor<Type, TypeCheckContext> {

  @Override
  public Type visit(Let p, TypeCheckContext arg) {
    TypeCheckContext context = arg.clone();

    for (PatternBinding pattern : p.listpatternbinding_) {
      var binding = (APatternBinding) pattern;

      PatternVar patternVar = (PatternVar) binding.pattern_;

      Type exprType = binding.expr_.accept(this, context);

      if (exprType instanceof TypeRef exprRef && exprRef.type_ instanceof TypeBottom) {
        throw new IllegalArgumentException("[ERROR_AMBIGUOUS_REFERENCE_TYPE]");
      }

      context.variables.put(patternVar.stellaident_, exprType);
    }

    return p.expr_.accept(this, context);
  }

  @Override
  public Type visit(Abstraction p, TypeCheckContext arg) {
    TypeCheckContext context = arg.clone();

    ListType listType = new ListType();
    for (var paramDecl : p.listparamdecl_) {
      paramDecl.accept(new ParamDeclarationVisitor(), context);
      paramDecl.accept(new ListParamDeclarationVisitor(), listType);
    }

    Type returnType = p.expr_.accept(this, context);
    if (!arg.extensions.contains(Constants.kAmbigiousTypeAsBottom)) {
      Utils.checkAmbiguousSumType(returnType);
    }
    return new TypeFun(listType, returnType);
  }

  @Override
  public Type visit(Application p, TypeCheckContext arg) {
    // System.out.println("Application");
    Type exprType = p.expr_.accept(this, arg.clone());
    if (!(exprType instanceof TypeFun)) {
      if (exprType instanceof Exceptions.TypePanic) {
        throw new IllegalArgumentException("[ERROR_AMBIGUOUS_PANIC_TYPE]");
      }
      if (exprType instanceof Exceptions.TypeThrow) {
        throw new IllegalArgumentException("[ERROR_AMBIGUOUS_THROW_TYPE]");
      }
      throw new IllegalArgumentException("[ERROR_NOT_A_FUNCTION]");
    }

    TypeFun typeFun = (TypeFun) exprType;

    ListType listtype = typeFun.listtype_;
    ListExpr listexpr = p.listexpr_;

    if (listtype.size() != listexpr.size()) {
      throw new IllegalArgumentException("[ERROR_INCORRECT_NUMBER_OF_ARGUMENTS]");
    }

    for (int i = 0; i < listtype.size(); i++) {
      Type type = listtype.get(i);
      Type expr = listexpr.get(i).accept(this, arg.clone());

      Utils.inferType(type, expr, arg);
    }

    return typeFun.type_;
  }

  @Override
  public Type visit(ConstInt p, TypeCheckContext arg) {
    // System.out.println("ConstInt");
    if (p.integer_ < 0) {
      throw new IllegalArgumentException("[ERROR_ILLEGAL_NEGATIVE_LITERAL]");
    }
    return new TypeNat();
  }

  @Override
  public Type visit(Succ p, TypeCheckContext arg) {
    Utils.inferType(new TypeNat(), p.expr_.accept(this, arg.clone()), arg);
    return new TypeNat();
  }

  @Override
  public Type visit(Pred p, TypeCheckContext arg) {
    Utils.inferType(new TypeNat(), p.expr_.accept(this, arg.clone()), arg);
    return new TypeNat();
  }

  @Override
  public Type visit(NatRec p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg.clone());
    Utils.inferType(new TypeNat(), expr1, arg);

    Type expr2 = p.expr_2.accept(this, arg.clone());
    Type expr3 = p.expr_3.accept(this, arg.clone());

    Utils.inferType(Utils.constructNatRecSType(expr2), expr3, arg);
    return expr2;
  }

  @Override
  public Type visit(IsZero p, TypeCheckContext arg) {
    Utils.inferType(new TypeNat(), p.expr_.accept(this, arg.clone()), arg);
    return new TypeBool();
  }

  @Override
  public Type visit(ConstTrue p, TypeCheckContext arg) {
    return new TypeBool();
  }

  @Override
  public Type visit(ConstFalse p, TypeCheckContext arg) {
    return new TypeBool();
  }

  @Override
  public Type visit(If p, TypeCheckContext arg) {
    // System.out.println("If");
    Type expr1Type = p.expr_1.accept(this, arg.clone());
    Utils.inferType(new TypeBool(), expr1Type, arg);

    Type expr2Type = p.expr_2.accept(this, arg.clone());
    if (expr2Type instanceof Exceptions.TypeThrow) {
      throw new IllegalArgumentException("[ERROR_AMBIGUOUS_THROW_TYPE]");
    }

    Type expr3Type = p.expr_3.accept(this, arg.clone());
    if (expr2Type instanceof TypeVariant expr2TypeVariant && expr3Type instanceof TypeVariant expr3TypeVariant) {
      Map<String, OptionalTyping> joined = new HashMap<>();
      for (var field : expr2TypeVariant.listvariantfieldtype_) {
        var fieldType = (AVariantFieldType) field;
        joined.put(fieldType.stellaident_, fieldType.optionaltyping_);
      }
      for (var field : expr3TypeVariant.listvariantfieldtype_) {
        var fieldType = (AVariantFieldType) field;
        joined.put(fieldType.stellaident_, fieldType.optionaltyping_);
      }
      ListVariantFieldType listVariantFieldType = new ListVariantFieldType();
      for (var item : joined.entrySet()) {
        var field = new AVariantFieldType(item.getKey(), item.getValue());
        listVariantFieldType.add(field);
      }
      return new TypeVariant(listVariantFieldType);
    }

    return Utils.inferType(expr2Type, expr3Type, arg);
  }

  @Override
  public Type visit(Var p, TypeCheckContext arg) {
    if (arg.variables.containsKey(p.stellaident_)) {
      return arg.variables.get(p.stellaident_);
    }

    throw new IllegalArgumentException("[ERROR_UNDEFINED_VARIABLE] " + p.stellaident_);
  }

  @Override
  public Type visit(DotTuple p, TypeCheckContext arg) {
    Type exprType = p.expr_.accept(this, arg.clone());
    if (!(exprType instanceof TypeTuple)) {
      throw new IllegalArgumentException("[ERROR_NOT_A_TUPLE]");
    }
    var tuple = (TypeTuple) exprType;
    if (p.integer_ > tuple.listtype_.size()) {
      throw new IndexOutOfBoundsException("[ERROR_TUPLE_INDEX_OUT_OF_BOUNDS]");
    }
    return tuple.listtype_.get(p.integer_ - 1);
  }

  @Override
  public Type visit(Tuple p, TypeCheckContext arg) {
    TypeTuple types = new TypeTuple(new ListType());
    for (Expr item : p.listexpr_) {
      Type itemType = item.accept(this, arg.clone());
      types.listtype_.add(itemType);
    }
    return types;
  }

  @Override
  public Type visit(Variant p, TypeCheckContext arg) {
    Type type = p.exprdata_.accept(new ExprDataVisitor(), arg.clone());
    var list = new ListVariantFieldType();
    list.add(new AVariantFieldType(p.stellaident_, new SomeTyping(type)));
    return new TypeVariant(list);
  }

  @Override
  public Type visit(Match p, TypeCheckContext arg) {
    if (p.listmatchcase_.isEmpty()) {
      throw new IllegalArgumentException("[ERROR_ILLEGAL_EMPTY_MATCHING]");
    }
    Type exprType = p.expr_.accept(this, arg.clone());

    if (exprType instanceof TypeSum exprTypeSum) {
      return Utils.MatchUtils.TypeSumMatch(exprTypeSum, p.listmatchcase_, arg.clone());
    }

    if (exprType instanceof TypeVariant exTypeVariant) {
      return Utils.MatchUtils.TypeVariantMatch(exTypeVariant, p.listmatchcase_, arg.clone());
    }

    return Utils.MatchUtils.VarMatch(exprType, p.listmatchcase_, arg.clone());
  }

  @Override
  public Type visit(List p, TypeCheckContext arg) {
    // System.out.println("List of size: " + p.listexpr_.size());
    if (p.listexpr_.isEmpty()) {
      return new TypeList(new TypeBottom());
    }

    Type elemType = p.listexpr_.get(0).accept(this, arg.clone());
    for (int i = 1; i < p.listexpr_.size(); i++) {
      Utils.inferType(elemType, p.listexpr_.get(i).accept(this, arg.clone()), arg);
    }
    return new TypeList(elemType);
  }

  @Override
  public Type visit(Add p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeNat(), expr1, arg);

    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeNat(), expr2, arg);

    return new TypeNat();
  }

  @Override
  public Type visit(Subtract p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeNat(), expr1, arg);

    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeNat(), expr2, arg);

    return new TypeNat();
  }

  @Override
  public Type visit(LogicOr p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeBool(), expr1, arg);

    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeBool(), expr2, arg);

    return new TypeBool();
  }

  @Override
  public Type visit(Multiply p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeNat(), expr1, arg);

    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeNat(), expr2, arg);

    return new TypeNat();
  }

  @Override
  public Type visit(Divide p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeNat(), expr1, arg);

    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeNat(), expr2, arg);

    return new TypeNat();
  }

  @Override
  public Type visit(LogicAnd p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeBool(), expr1, arg);

    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeBool(), expr2, arg);

    return new TypeBool();
  }

  @Override
  public Type visit(Ref p, TypeCheckContext arg) {
    return new TypeRef(p.expr_.accept(this, arg.clone()));
  }

  @Override
  public Type visit(Deref p, TypeCheckContext arg) {
    Type exprType = p.expr_.accept(this, arg);
    Utils.verifyType(exprType, TypeRef.class, "[ERROR_NOT_A_REFERENCE]");
    var refType = (TypeRef) exprType;
    return refType.type_;
  }

  @Override // 
  public Type visit(TypeApplication p, TypeCheckContext arg) {

    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }

  @Override
  public Type visit(DotRecord p, TypeCheckContext arg) {
    Type exprType = p.expr_.accept(this, arg.clone());
    Utils.verifyType(exprType, TypeRecord.class, "[ERROR_NOT_A_RECORD]");
    var recordType = (TypeRecord) exprType;

    for (var fieldType : recordType.listrecordfieldtype_) {
      var recordFieldType = (ARecordFieldType) fieldType;
      if (recordFieldType.stellaident_.equals(p.stellaident_)) {
        return recordFieldType.type_;
      }
    }

    throw new IllegalArgumentException("[ERROR_UNEXPECTED_FIELD_ACCESS]");
  }

  @Override
  public Type visit(Record p, TypeCheckContext arg) {
    ListRecordFieldType list = new ListRecordFieldType();

    for (Binding binding : p.listbinding_) {
      list.add(binding.accept(new RecordBindingVisitor(), arg.clone()));
    }

    return new TypeRecord(list);
  }

  @Override
  public Type visit(ConsList p, TypeCheckContext arg) {
    // System.out.println("ConsList");
    Type head = p.expr_1.accept(this, arg.clone());
    Type tail = p.expr_2.accept(this, arg.clone());

    Utils.verifyType(tail, TypeList.class, "[ERROR_NOT_A_LIST]");
    TypeList tailList = (TypeList) tail;

    if (tailList.type_ instanceof TypeBottom) {
      throw new IllegalArgumentException("[ERROR_AMBIGUOUS_LIST_TYPE]");
    }

    Utils.inferType(head, tailList.type_, arg);

    return new TypeList(head);
  }

  @Override
  public Type visit(Head p, TypeCheckContext arg) {
    Type exprType = p.expr_.accept(this, arg.clone());
    Utils.verifyType(exprType, TypeList.class, "[ERROR_NOT_A_LIST]");
    TypeList list = (TypeList) exprType;
    return list.type_;
  }

  @Override
  public Type visit(IsEmpty p, TypeCheckContext arg) {
    Type exprType = p.expr_.accept(this, arg.clone());
    Utils.verifyType(exprType, TypeList.class, "[ERROR_NOT_A_LIST]");
    var typeList = (TypeList) exprType;
    if (typeList.type_ instanceof TypeBottom) {
      throw new IllegalArgumentException("[ERROR_AMBIGUOUS_LIST_TYPE]");
    }
    return new TypeBool();
  }

  @Override
  public Type visit(Tail p, TypeCheckContext arg) {
    // System.out.println("Tail");
    Type exprType = p.expr_.accept(this, arg);
    Utils.verifyType(exprType, TypeList.class, "[ERROR_NOT_A_LIST]");
    return exprType;
  }

  @Override
  public Type visit(Panic p, TypeCheckContext arg) {
    return new Exceptions.TypePanic();
  }

  @Override
  public Type visit(Throw p, TypeCheckContext arg) {
    if (arg.exceptionType == null) {
      throw new IllegalArgumentException("[ERROR_EXCEPTION_TYPE_NOT_DECLARED]");
    }

    Utils.inferType(arg.exceptionType, p.expr_.accept(this, arg.clone()), arg);
    return new Exceptions.TypeThrow();
  }

  @Override
  public Type visit(TryCatch p, TypeCheckContext arg) {
    if (arg.exceptionType == null) {
      throw new IllegalArgumentException("[ERROR_EXCEPTION_TYPE_NOT_DECLARED]");
    }

    Type tryType = p.expr_1.accept(this, arg.clone());
    Type catchType = new TypeBottom();

    if (p.pattern_ instanceof PatternInl inl && arg.exceptionType instanceof TypeSum exprTypeSum) {
      Pattern pattern = inl.accept(new PatternVisitor(), null);
      if (!(pattern instanceof PatternVar patternVar)) {
        throw new IllegalArgumentException("Nested Patterns Not Implemented Yet");
      }
      arg.variables.put(patternVar.stellaident_, exprTypeSum.type_1);
    } else if (p.pattern_ instanceof PatternInr inr && arg.exceptionType instanceof TypeSum exprTypeSum) {
      Pattern pattern = inr.accept(new PatternVisitor(), null);
      if (!(pattern instanceof PatternVar patternVar)) {
        throw new IllegalArgumentException("Nested Patterns Not Implemented Yet");
      }
      arg.variables.put(patternVar.stellaident_, exprTypeSum.type_2);
    } else if (p.pattern_ instanceof PatternVar patternVar) {
      arg.variables.put(patternVar.stellaident_, arg.exceptionType);
    } else {
      throw new IllegalArgumentException("[ERROR_UNEXPECTED_PATTERN_FOR_TYPE]");
    }

    catchType = Utils.inferType(catchType, p.expr_2.accept(this, arg.clone()), arg);
    return Utils.inferType(tryType, catchType, arg);
  }

  @Override
  public Type visit(TryWith p, TypeCheckContext arg) {
    return Utils.inferType(p.expr_1.accept(this, arg.clone()), p.expr_2.accept(this, arg.clone()), arg);
  }

  @Override
  public Type visit(TryCastAs p, TypeCheckContext arg) {

    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }

  @Override
  public Type visit(Inl p, TypeCheckContext arg) {
    return new TypeSum(p.expr_.accept(this, arg.clone()), new TypeBottom());
  }

  @Override
  public Type visit(Inr p, TypeCheckContext arg) {
    return new TypeSum(new TypeBottom(), p.expr_.accept(this, arg.clone()));
  }

  @Override
  public Type visit(LogicNot p, TypeCheckContext arg) {
    Type expr1 = p.expr_.accept(this, arg);
    Utils.inferType(new TypeBool(), expr1, arg);

    return new TypeBool();
  }

  @Override
  public Type visit(Fix p, TypeCheckContext arg) {
    Type exprType = p.expr_.accept(this, arg.clone());
    Utils.verifyType(exprType, TypeFun.class, "[ERROR_NOT_A_FUNCTION]");
    var funcType = (TypeFun) exprType;

    Type argType = funcType.listtype_.get(0);
    Type returnType = funcType.type_;

    return Utils.inferType(argType, returnType, arg);
  }

  @Override
  public Type visit(Fold p, TypeCheckContext arg) {

    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }

  @Override
  public Type visit(Unfold p, TypeCheckContext arg) {

    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }

  @Override
  public Type visit(ConstUnit p, TypeCheckContext arg) {
    return new TypeUnit();
  }

  @Override
  public Type visit(ConstMemory p, TypeCheckContext arg) {
    return new TypeRef(new TypeBottom());
  }

  @Override
  public Type visit(Sequence p, TypeCheckContext arg) {
    Type expr1Type = p.expr_1.accept(this, arg.clone());
    Utils.inferType(new TypeUnit(), expr1Type, arg);

    return p.expr_2.accept(this, arg.clone());
  }

  @Override
  public Type visit(Assign p, TypeCheckContext arg) {
    Type left = p.expr_1.accept(this, arg.clone());
    Utils.verifyType(left, TypeRef.class, "[ERROR_NOT_A_REFERENCE]");

    Utils.inferType(((TypeRef) left).type_, p.expr_2.accept(this, arg.clone()), arg);
    return new TypeUnit();
  }

  @Override
  public Type visit(LetRec p, TypeCheckContext arg) {

    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }

  @Override // 
  public Type visit(TypeAbstraction p, TypeCheckContext arg) {

    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }

  @Override
  public Type visit(LessThan p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeNat(), expr1, arg);
    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeNat(), expr2, arg);

    return new TypeNat();
  }

  @Override
  public Type visit(LessThanOrEqual p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeNat(), expr1, arg);
    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeNat(), expr2, arg);

    return new TypeNat();
  }

  @Override
  public Type visit(GreaterThan p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeNat(), expr1, arg);
    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeNat(), expr2, arg);

    return new TypeNat();
  }

  @Override
  public Type visit(GreaterThanOrEqual p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeNat(), expr1, arg);
    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeNat(), expr2, arg);

    return new TypeNat();
  }

  @Override
  public Type visit(Equal p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeNat(), expr1, arg);
    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeNat(), expr2, arg);

    return new TypeNat();
  }

  @Override
  public Type visit(NotEqual p, TypeCheckContext arg) {
    Type expr1 = p.expr_1.accept(this, arg);
    Utils.inferType(new TypeNat(), expr1, arg);
    Type expr2 = p.expr_2.accept(this, arg);
    Utils.inferType(new TypeNat(), expr2, arg);

    return new TypeNat();
  }

  @Override
  public Type visit(TypeAsc p, TypeCheckContext arg) {
    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }

  @Override
  public Type visit(TypeCast p, TypeCheckContext arg) {
    throw new UnsupportedOperationException("Unimplemented method 'visit'");
  }
}
