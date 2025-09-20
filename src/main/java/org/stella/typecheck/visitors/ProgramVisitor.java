package org.stella.typecheck.visitors;

import java.util.HashMap;
import java.util.HashSet;

import org.syntax.stella.Absyn.AProgram;
import org.syntax.stella.Absyn.AnExtension;
import org.syntax.stella.Absyn.Decl;
import org.syntax.stella.Absyn.Extension;
import org.syntax.stella.Absyn.Program;

public class ProgramVisitor implements Program.Visitor<Void, Void> {
    private final String mainFn = "main";

    @Override
    public Void visit(AProgram p, Void arg) {
        System.out.println("AProgram");
        TypeCheckContext context = new TypeCheckContext(new HashMap<>(), null, new HashSet<>());

        for (Extension ext : p.listextension_) {
            AnExtension extension = (AnExtension) ext;
            for (var extensionName : extension.listextensionname_) {
                context.extensions.add(extensionName);
            }
        }

        for (Decl decl : p.listdecl_) {
            decl.accept(new DeclarationVisitor(), context);
        }

        if (!context.variables.containsKey(mainFn)) {
            throw new IllegalStateException("[ERROR_MISSING_MAIN]");
        }

        for (Decl decl : p.listdecl_) {
            decl.accept(new DeclVisitor(), context);
        }
        return null;
    }
}
