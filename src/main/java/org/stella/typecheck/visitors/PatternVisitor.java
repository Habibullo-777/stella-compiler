package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.Pattern;
import org.syntax.stella.Absyn.PatternAsc;
import org.syntax.stella.Absyn.PatternCastAs;
import org.syntax.stella.Absyn.PatternCons;
import org.syntax.stella.Absyn.PatternFalse;
import org.syntax.stella.Absyn.PatternInl;
import org.syntax.stella.Absyn.PatternInr;
import org.syntax.stella.Absyn.PatternInt;
import org.syntax.stella.Absyn.PatternList;
import org.syntax.stella.Absyn.PatternRecord;
import org.syntax.stella.Absyn.PatternSucc;
import org.syntax.stella.Absyn.PatternTrue;
import org.syntax.stella.Absyn.PatternTuple;
import org.syntax.stella.Absyn.PatternUnit;
import org.syntax.stella.Absyn.PatternVar;
import org.syntax.stella.Absyn.PatternVariant;

public class PatternVisitor implements Pattern.Visitor<Pattern, Void> {

    @Override
    public Pattern visit(PatternCastAs p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternAsc p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternVariant p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternInl p, Void arg) {
        return p.pattern_.accept(this, arg);
    }

    @Override
    public Pattern visit(PatternInr p, Void arg) {
        return p.pattern_.accept(this, arg);
    }

    @Override
    public Pattern visit(PatternTuple p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternRecord p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternList p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternCons p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternFalse p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternTrue p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternUnit p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternInt p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternSucc p, Void arg) {
        throw new UnsupportedOperationException("Unimplemented method 'visit'");
    }

    @Override
    public Pattern visit(PatternVar p, Void arg) {
        return p;
    }

}
