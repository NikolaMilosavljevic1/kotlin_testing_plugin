package com.codetester.plugin.ui;

import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiMethod;

import java.util.ArrayList;
import java.util.List;

public class MockDefinition {

    private final String methodName;
    private final List<String> parameterTypes;
    private List<String> parameterValues = new ArrayList<>();
    private String returnValue;
    private boolean enabled;
    private final String returnType;
    private final PsiMethod psiMethod;
    private final Project project;

    public MockDefinition(
            String methodName,
            String returnType,
            List<String> parameterTypes,
            PsiMethod psiMethod,
            Project project
    ) {
        this.methodName = methodName;
        this.returnType = returnType;
        this.parameterTypes = parameterTypes;
        this.parameterValues = new ArrayList<>();
        this.enabled = false;
        this.psiMethod = psiMethod;
        this.project = project;
    }

    public PsiMethod getPsiMethod() { return psiMethod; }
    public Project getProject() { return project; }

    public String getMethodName() {
        return methodName;
    }

    public List<String> getParameterTypes() {
        return parameterTypes;
    }

    public String getReturnType() {
        return returnType;
    }

    public List<String> getParameterValues() {
        return parameterValues;
    }

    public void setParameterValues(List<String> parameterValues) {
        this.parameterValues = parameterValues;
    }

    public String getReturnValue() {
        return returnValue;
    }

    public void setReturnValue(String returnValue) {
        this.returnValue = returnValue;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    private String parameterSignature() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parameterTypes.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(parameterTypes.get(i))
                    .append(" p")
                    .append(i);
        }
        return sb.toString();
    }

    public String generateStubMethod() {
        return String.format(
                "public static %s %s(%s) { return %s; }",
                returnType,
                methodName,
                parameterSignature(),
                returnValue
        );
    }
}
