package org.stella.typecheck;

import org.stella.typecheck.visitors.ProgramVisitor;
import org.syntax.stella.Absyn.*;

public class TypeCheck {
    public static void typecheckProgram(Program program) throws Exception {
        program.accept(new ProgramVisitor(), null);
    }
}
