package com.codetester.plugin.ui;

import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiMethod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

public class TestCase {

    private String name;

    // NOVO: Reference na metodu pod testom i projekat
    private final PsiMethod psiMethod;
    private final Project project;

    // Cuva definiciju parametara metode pod testom (Ime -> Tip)
    private Map<String, String> mainMethodParameters = new LinkedHashMap<>();

    // Cuva unete vrednosti parametara za ovaj test slucaj (Vrednost)
    private List<String> parameterValues = new ArrayList<>();

    // Cuva rezultat izvrsavanja (output)
    private String executionOutput = "";

    private final Map<String, MockDefinition> mocks = new HashMap<>();

    // Konstruktor prima definiciju parametara
    public TestCase(String name, Map<String, String> parameters, PsiMethod psiMethod, Project project) {
        this.name = name;
        this.mainMethodParameters = parameters;
        this.psiMethod = psiMethod;
        this.project = project;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public PsiMethod getPsiMethod() {
        return psiMethod;
    }

    public Project getProject() {
        return project;
    }

    public Map<String, String> getMainMethodParameters() {
        return mainMethodParameters;
    }

    public List<String> getParameterValues() {
        return parameterValues;
    }

    public void setParameterValues(List<String> parameterValues) {
        this.parameterValues = parameterValues;
    }

    public String getExecutionOutput() {
        return executionOutput;
    }

    public void setExecutionOutput(String executionOutput) {
        this.executionOutput = executionOutput;
    }

    public void addMock(MockDefinition mock) {
        mocks.put(mock.getMethodName(), mock);
    }

    public Map<String, MockDefinition> getMocks() {
        return mocks;
    }

    public String buildSource() {
        // Logika za kompajliranje i izvođenje sada je u potpunosti delegirana
        // klasi JavaSandboxRunner, stoga ova metoda nije vise relevantna
        return "";
    }
}