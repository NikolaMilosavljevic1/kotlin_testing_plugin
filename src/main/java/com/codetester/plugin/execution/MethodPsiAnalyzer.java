package com.codetester.plugin.execution;

import com.intellij.openapi.project.Project;
import com.intellij.psi.*;

import java.util.*;

public class MethodPsiAnalyzer {

    public static AnalysisResult analyze(PsiMethod method) {
        AnalysisResult result = new AnalysisResult();

        result.methodName = method.getName();
        result.returnType = safeTypeName(method.getReturnType());

        // Parameters
        for (PsiParameter parameter : method.getParameterList().getParameters()) {
            System.out.println("-----Parameters-----");
            System.out.println(parameter.getText());
            result.parameters.put(parameter.getName(), safeTypeName(parameter.getType()));
            addUsedClass(parameter.getType(), result.usedClasses);
        }

        System.out.println("Metoda se zove: " + result.methodName);
        PsiCodeBlock body = method.getBody();
        if (body == null) return result;

        body.accept(new PsiRecursiveElementVisitor() {
            @Override
            public void visitElement(PsiElement element) {
                super.visitElement(element);

                if (element instanceof PsiMethodCallExpression expr) {
                    PsiMethod resolved = expr.resolveMethod();
                    if (resolved != null) {
                        // Only include methods defined in the same file
                        if (resolved.getContainingFile() == method.getContainingFile()) {

                            // Collect function name
                            String funcName = resolved.getName();

                            // Collect parameter types
                            List<String> paramTypes = new ArrayList<>();
                            for (PsiExpression arg : expr.getArgumentList().getExpressions()) {
                                paramTypes.add(safeTypeName(arg.getType()));
                            }

                            result.calledFunctions.put(funcName, paramTypes);

                            // Store method call info
                            String callText = expr.getText();
                            String returnType = safeTypeName(resolved.getReturnType());
                            result.functionReturnTypes.put(funcName, returnType);
                            PsiClass owner = resolved.getContainingClass();
                            String ownerClass = owner != null ? owner.getQualifiedName() : "unknown";
                            result.methodCalls.put(callText, returnType);
                            result.usedClasses.add(ownerClass);

                            System.out.println(result.calledFunctions);
                        }
                    }
                } else if (element instanceof PsiLocalVariable variable) {
                    addUsedClass(variable.getType(), result.usedClasses);
                } else if (element instanceof PsiTypeElement typeElement) {
                    addUsedClass(typeElement.getType(), result.usedClasses);
                } else if (element instanceof PsiReferenceExpression ref) {
                    PsiElement resolved = ref.resolve();
                    if (resolved instanceof PsiClass cls && cls.getQualifiedName() != null) {
                        result.usedClasses.add(cls.getQualifiedName());
                    }
                }
            }
        });

        return result;
    }

    public static PsiMethod getSelectedMethod(Project project) {
        var editor = com.intellij.openapi.fileEditor.FileEditorManager.getInstance(project).getSelectedTextEditor();
        if (editor == null) return null;

        var psiFile = com.intellij.psi.PsiDocumentManager.getInstance(project).getPsiFile(editor.getDocument());
        if (psiFile == null) return null;

        int offset = editor.getCaretModel().getOffset();
        return com.intellij.psi.util.PsiTreeUtil.getParentOfType(psiFile.findElementAt(offset), PsiMethod.class);
    }

    private static void addUsedClass(PsiType type, Set<String> usedClasses) {
        if (type instanceof PsiClassType) {
            PsiClass resolved = ((PsiClassType) type).resolve();
            if (resolved != null && resolved.getQualifiedName() != null) {
                usedClasses.add(resolved.getQualifiedName());
            }
        }
    }

    private static String safeTypeName(PsiType type) {
        return type == null ? "void" : type.getPresentableText();
    }

    public static class AnalysisResult {
        public String methodName;
        public String returnType;
        public Map<String, String> parameters = new LinkedHashMap<>();
        public Map<String, String> methodCalls = new LinkedHashMap<>();
        public Set<String> usedClasses = new LinkedHashSet<>();
        public Map<String, List<String>> calledFunctions = new LinkedHashMap<>();
        public Map<String, String> functionReturnTypes = new HashMap<>();
    }
}