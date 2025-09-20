package org.stella.typecheck.visitors;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;

import org.stella.typecheck.visitors.Exceptions.TypePanic;
import org.stella.typecheck.visitors.Exceptions.TypeThrow;
import org.syntax.stella.PrettyPrinter;
import org.syntax.stella.Absyn.AMatchCase;
import org.syntax.stella.Absyn.ARecordFieldType;
import org.syntax.stella.Absyn.AVariantFieldType;
import org.syntax.stella.Absyn.ListMatchCase;
import org.syntax.stella.Absyn.ListType;
import org.syntax.stella.Absyn.MatchCase;
import org.syntax.stella.Absyn.NoTyping;
import org.syntax.stella.Absyn.Pattern;
import org.syntax.stella.Absyn.PatternInl;
import org.syntax.stella.Absyn.PatternInr;
import org.syntax.stella.Absyn.PatternVar;
import org.syntax.stella.Absyn.PatternVariant;
import org.syntax.stella.Absyn.RecordFieldType;
import org.syntax.stella.Absyn.SomePatternData;
import org.syntax.stella.Absyn.SomeTyping;
import org.syntax.stella.Absyn.Type;
import org.syntax.stella.Absyn.TypeBottom;
import org.syntax.stella.Absyn.TypeFun;
import org.syntax.stella.Absyn.TypeList;
import org.syntax.stella.Absyn.TypeNat;
import org.syntax.stella.Absyn.TypeRecord;
import org.syntax.stella.Absyn.TypeRef;
import org.syntax.stella.Absyn.TypeSum;
import org.syntax.stella.Absyn.TypeTop;
import org.syntax.stella.Absyn.TypeTuple;
import org.syntax.stella.Absyn.TypeVariant;

public class Utils {
    public static void verifyType(Type type, Class<?> class_, String err) {
        if (class_.isInstance(type)) {
            return;
        }
        if (type instanceof TypeThrow) {
            throw new IllegalArgumentException("[ERROR_AMBIGUOUS_THROW_TYPE]");
        }
        if (type instanceof TypePanic) {
            throw new IllegalArgumentException("[ERROR_AMBIGUOUS_PANIC_TYPE]");
        }
        if (type instanceof TypeSum) {
            throw new IllegalArgumentException("[ERROR_UNEXPECTED_INJECTION]");
        }
        if (type instanceof TypeRef typeRef && typeRef.type_ instanceof TypeBottom) {
            throw new IllegalArgumentException("[ERROR_AMBIGUOUS_REFERENCE_TYPE]");
        }
        if (type instanceof TypeVariant) {
            throw new IllegalArgumentException("[ERROR_AMBIGUOUS_VARIANT_TYPE]");
        }
        if (type instanceof TypeList) {
            throw new IllegalArgumentException("[ERROR_UNEXPECTED_LIST]");
        }
        throw new IllegalArgumentException(err);
    }

    public static void verifyList(Type type) {
        if (!(type instanceof TypeList typeList)) {
            if (type instanceof Exceptions.TypePanic) {
                throw new IllegalArgumentException("[ERROR_AMBIGUOUS_PANIC_TYPE]");
            }
            if (type instanceof Exceptions.TypeThrow) {
                throw new IllegalArgumentException("[ERROR_AMBIGUOUS_THROW_TYPE]");
            }
            throw new IllegalArgumentException("[ERROR_NOT_A_LIST]");
        }
        if (typeList.type_ instanceof TypeBottom) {
            throw new IllegalArgumentException("[ERROR_AMBIGUOUS_LIST_TYPE]");
        }
    }

    public static Type constructNatRecSType(Type type) {
        ListType natParam = new ListType();
        natParam.add(new TypeNat());

        ListType listType = new ListType();
        listType.add(type);

        return new TypeFun(natParam, new TypeFun(listType, type));
    }

    public static Map<String, Type> getVariantAsMap(TypeVariant var) {
        Map<String, Type> res = new HashMap<>();

        for (var field : var.listvariantfieldtype_) {
            var fieldType = (AVariantFieldType) field;
            if (fieldType.optionaltyping_ instanceof NoTyping) {
                res.put(fieldType.stellaident_, new TypeBottom());
                continue;
            }

            var someType = (SomeTyping) fieldType.optionaltyping_;
            res.put(fieldType.stellaident_, someType.type_);
        }

        return res;
    }

    public static Type inferType(Type first, Type second, TypeCheckContext context) {
        if (first instanceof TypeTop) {
            return first;
        }
        if (context.extensions.contains(Constants.kAmbigiousTypeAsBottom)) {
            if (first instanceof TypeBottom) {
                return second;
            }
            if (second instanceof TypeBottom) {
                return first;
            }
        }

        if (first instanceof TypeSum firstSum && second instanceof TypeSum secondSum) {
            return new TypeSum(
                    inferType(firstSum.type_1, secondSum.type_1, context),
                    inferType(firstSum.type_2, secondSum.type_2, context));
        }
        if (first instanceof TypeList firstList && second instanceof TypeList secondList) {
            return new TypeList(inferType(firstList.type_, secondList.type_, context));
        }
        if (first instanceof TypeRef firstRef && second instanceof TypeRef secondRef) {
            return new TypeRef(inferType(firstRef.type_, secondRef.type_, context));
        }
        if (first instanceof TypeVariant firstVar && second instanceof TypeVariant secondVar) {
            Map<String, Type> firstMap = getVariantAsMap(firstVar);
            Map<String, Type> secondMap = getVariantAsMap(secondVar);

            for (var item : secondMap.entrySet()) {
                if (!firstMap.containsKey(item.getKey())) {
                    throw new IllegalArgumentException("[ERROR_UNEXPECTED_VARIANT_LABEL]");
                }

                inferType(firstMap.get(item.getKey()), item.getValue(), context);
            }
            return first;
        }

        if (second instanceof TypeRef secondRef && secondRef.type_ instanceof TypeBottom) {
            if (!(first instanceof TypeRef)) {
                throw new IllegalArgumentException("[ERROR_UNEXPECTED_MEMORY_ADDRESS]" + " | expected type: \n"
                        + PrettyPrinter.print(first) + "\nbut got:\n"
                        + PrettyPrinter.print(second));
            }
        }

        if (second instanceof TypeTuple secondTuple) {
            if (!(first instanceof TypeTuple firstTuple)) {
                throw new IllegalArgumentException("[ERROR_UNEXPECTED_TUPLE]" + " | expected type: \n"
                        + PrettyPrinter.print(first) + "\nbut got:\n"
                        + PrettyPrinter.print(second));
            }
            if (firstTuple.listtype_.size() != secondTuple.listtype_.size()) {
                throw new IllegalArgumentException("[ERROR_UNEXPECTED_TUPLE_LENGTH]");
            }
        }

        if (second instanceof TypeList list && !(first instanceof TypeList) && list.type_ instanceof TypeBottom) {
            throw new IllegalArgumentException("[ERROR_UNEXPECTED_LIST]" + " | expected type: \n"
                    + PrettyPrinter.print(first) + "\nbut got:\n"
                    + PrettyPrinter.print(second));
        }

        if (second instanceof TypeSum && !(first instanceof TypeSum)) {
            throw new IllegalArgumentException("[ERROR_UNEXPECTED_INJECTION]" + " | expected type: \n"
                    + PrettyPrinter.print(first) + "\nbut got:\n"
                    + PrettyPrinter.print(second));
        }

        // if (second instanceof TypeRecord && !(first instanceof TypeRecord)) {
        // throw new IllegalArgumentException("[ERROR_UNEXPECTED_RECORD]" + " | expected
        // type: \n"
        // + PrettyPrinter.print(first) + "\nbut got:\n"
        // + PrettyPrinter.print(second));
        // }

        if (!context.extensions.contains(Constants.kStructrualSubTyping)) {
            if (!first.equals(second)) {
                throw new IllegalArgumentException("[ERROR_UNEXPECTED_TYPE_FOR_EXPRESSION]" + " | expected type: \n"
                        + PrettyPrinter.print(first) + "\nbut got:\n"
                        + PrettyPrinter.print(second));
            }
        }

        return first;
    }

    public static void checkAmbiguousSumType(Type type) {
        if (type instanceof TypeSum typeSum) {
            if (typeSum.type_1 instanceof TypeBottom || typeSum.type_2 instanceof TypeBottom) {
                throw new IllegalArgumentException("[ERROR_AMBIGUOUS_SUM_TYPE]");
            }
        }
        if (type instanceof Exceptions.TypePanic) {
            throw new IllegalArgumentException("[ERROR_AMBIGUOUS_PANIC_TYPE]");
        }
        if (type instanceof Exceptions.TypeThrow) {
            throw new IllegalArgumentException("[ERROR_AMBIGUOUS_THROW_TYPE]");
        }
    }

    public static class MatchUtils {

        public static Type VarMatch(Type type, ListMatchCase listMatchCase, TypeCheckContext arg) {
            if (listMatchCase.isEmpty()) {
                throw new IllegalArgumentException("[ERROR_ILLEGAL_EMPTY_MATCHING]");
            }
            Type resultType = null;

            for (MatchCase matchCase : listMatchCase) {
                var aMatchCase = matchCase.accept(new MatchCaseVisitor(), null);

                if (!(aMatchCase.pattern_ instanceof PatternVar patternVar)) {
                    throw new IllegalArgumentException("[ERROR_UNEXPECTED_PATTERN_FOR_TYPE]");
                }

                arg.variables.put(patternVar.stellaident_, type);

                Type caseType = aMatchCase.expr_.accept(new ExpressionVisitor(), arg.clone());
                if (resultType == null) {
                    resultType = caseType;
                } else {
                    resultType = inferType(resultType, caseType, arg);
                }
            }

            return resultType;
        }

        public static Type TypeSumMatch(TypeSum exprTypeSum, ListMatchCase listMatchCase,
                TypeCheckContext arg) {
            boolean foundInl = false;
            boolean foundInr = false;
            Type resulType = null;

            for (MatchCase matchCase : listMatchCase) {
                var aMatchCase = matchCase.accept(new MatchCaseVisitor(), null);
                if (aMatchCase.pattern_ instanceof PatternInl inl) {
                    foundInl = true;
                    Pattern pattern = inl.accept(new PatternVisitor(), null);
                    if (!(pattern instanceof PatternVar patternVar)) {
                        throw new IllegalArgumentException("Nested Patterns Not Implemented Yet");
                    }
                    arg.variables.put(patternVar.stellaident_, exprTypeSum.type_1);
                } else if (aMatchCase.pattern_ instanceof PatternInr inr) {
                    foundInr = true;
                    Pattern pattern = inr.accept(new PatternVisitor(), null);
                    if (!(pattern instanceof PatternVar patternVar)) {
                        throw new IllegalArgumentException("Nested Patterns Not Implemented Yet");
                    }
                    arg.variables.put(patternVar.stellaident_, exprTypeSum.type_2);
                } else if (aMatchCase.pattern_ instanceof PatternVar patternVar) {
                    foundInl = true;
                    foundInr = true;
                    arg.variables.put(patternVar.stellaident_, exprTypeSum);
                } else {
                    throw new IllegalArgumentException("[ERROR_UNEXPECTED_PATTERN_FOR_TYPE]");
                }

                Type caseType = aMatchCase.expr_.accept(new ExpressionVisitor(), arg.clone());
                if (resulType == null) {
                    resulType = caseType;
                } else {
                    resulType = inferType(resulType, caseType, arg);
                }
            }

            if (foundInl && foundInr) {
                return resulType;
            }

            throw new IllegalArgumentException("[ERROR_NONEXHAUSTIVE_MATCH_PATTERNS]");
        }

        public static Type TypeVariantMatch(TypeVariant exprTypeVariant, ListMatchCase listMatchCase,
                TypeCheckContext arg) {
            Type resulType = null;
            Map<String, Type> variantFieldTypes = new HashMap<>();
            Set<String> notFoundFields = new HashSet<>();

            for (var field : exprTypeVariant.listvariantfieldtype_) {
                var fieldType = (AVariantFieldType) field;
                if (fieldType.optionaltyping_ instanceof SomeTyping someTyping) {
                    variantFieldTypes.put(fieldType.stellaident_, someTyping.type_);
                    notFoundFields.add(fieldType.stellaident_);
                }
            }

            for (MatchCase matchCase : listMatchCase) {
                var aMatchCase = matchCase.accept(new MatchCaseVisitor(), null);

                if (!(aMatchCase.pattern_ instanceof PatternVariant patternVariant)) {
                    throw new IllegalArgumentException("[ERROR_UNEXPECTED_PATTERN_FOR_TYPE]");
                }

                if (!(variantFieldTypes.containsKey(patternVariant.stellaident_))) {
                    throw new IllegalArgumentException("[ERROR_UNEXPECTED_PATTERN_FOR_TYPE]");
                }

                var patternData = (SomePatternData) patternVariant.patterndata_;
                var patternVar = (PatternVar) patternData.pattern_;

                notFoundFields.remove(patternVariant.stellaident_);
                arg.variables.put(patternVar.stellaident_, variantFieldTypes.get(patternVariant.stellaident_));
                Type caseType = aMatchCase.expr_.accept(new ExpressionVisitor(), arg.clone());
                if (resulType == null) {
                    resulType = caseType;
                } else {
                    resulType = inferType(resulType, caseType, arg);
                }
            }

            if (!notFoundFields.isEmpty()) {
                throw new IllegalArgumentException("[ERROR_NONEXHAUSTIVE_MATCH_PATTERNS]");
            }

            return resulType;
        }
    }
    
}
