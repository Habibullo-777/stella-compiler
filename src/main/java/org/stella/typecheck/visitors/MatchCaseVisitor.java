package org.stella.typecheck.visitors;

import org.syntax.stella.Absyn.AMatchCase;
import org.syntax.stella.Absyn.MatchCase;

public class MatchCaseVisitor implements MatchCase.Visitor<AMatchCase, Void> {

    @Override
    public AMatchCase visit(AMatchCase p, Void arg) {
        return p;
    }

}
